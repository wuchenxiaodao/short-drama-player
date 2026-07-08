package com.drama.player;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.WindowManager;
import android.webkit.*;
import android.widget.ProgressBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private ProgressBar loading;
    private WebServer server;
    private static final int PORT = 8234;
    private boolean serverStarted = false;

    // ===== 云端部署配置 =====
    // 部署Render后填入后端URL，如 "https://short-drama-player.onrender.com"
    // 留空则走本地WebServer
    private static final String CLOUD_API_BASE = "";
    // 部署R2后填入资源URL，如 "https://drama-assets.r2.dev"
    // 留空则走本地WebServer
    private static final String CLOUD_RESOURCE_BASE = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        if (controller != null) {
            controller.hide(WindowInsetsCompat.Type.systemBars());
            controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
        }
        setContentView(R.layout.activity_main);

        webView = findViewById(R.id.webview);
        loading = findViewById(R.id.loading);

        requestStoragePermission();
        setupWebView();
        startServer();
    }

    private void requestStoragePermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (!Environment.isExternalStorageManager()) {
                try {
                    android.content.Intent intent = new android.content.Intent(android.provider.Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION);
                    startActivity(intent);
                } catch (Exception e) { e.printStackTrace(); }
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.READ_EXTERNAL_STORAGE}, 100);
            }
        }
    }

    private void setupWebView() {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setMediaPlaybackRequiresUserGesture(false);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setUserAgentString(settings.getUserAgentString() + " DramaPlayer/1.0");

        webView.setOnLongClickListener(v -> true);

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                loading.setVisibility(View.GONE);
                if (!CLOUD_API_BASE.isEmpty()) {
                    view.evaluateJavascript(
                        "window.__API_BASE__='" + CLOUD_API_BASE + "';" +
                        "window.__RESOURCE_BASE__='" + CLOUD_RESOURCE_BASE + "';" +
                        "var _l=document.createElement('link');_l.rel='preconnect';_l.href='" + CLOUD_API_BASE + "';document.head.appendChild(_l);", null);
                }
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return false;
            }
        });

        webView.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView view, int newProgress) {
                if (newProgress < 100) loading.setVisibility(View.VISIBLE);
                else loading.setVisibility(View.GONE);
            }
        });
    }

    private void startServer() {
        if (!CLOUD_API_BASE.isEmpty()) {
            webView.loadUrl("file:///android_asset/www/index.html");
            return;
        }
        new Thread(() -> {
            try {
                server = new WebServer(this, PORT);
                server.start(10000);
                serverStarted = true;
                runOnUiThread(() -> webView.loadUrl("http://127.0.0.1:" + PORT));
            } catch (Exception e) {
                e.printStackTrace();
                runOnUiThread(() -> webView.loadUrl("file:///android_asset/www/index.html"));
            }
        }).start();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (webView != null) {
            webView.onPause();
            webView.evaluateJavascript("(function() { document.querySelectorAll('video').forEach(function(v){v.pause()}); })();", null);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.loadUrl("about:blank");
            webView.clearHistory();
            webView.clearCache(true);
            webView.removeAllViews();
            webView.destroy();
        }
        if (server != null && serverStarted) {
            server.stop();
        }
        super.onDestroy();
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (level >= TRIM_MEMORY_MODERATE && webView != null) {
            webView.clearCache(true);
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) {
            webView.goBack();
        } else {
            super.onBackPressed();
        }
    }
}
