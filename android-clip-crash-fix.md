---
AIGC:
    Label: "1"
    ContentProducer: 001191110102MACQD9K64018705
    ProduceID: 3893789529999548_0/project_7646276768982335753-files/docs/android-clip-crash-fix.md
    ReservedCode1: ""
    ContentPropagator: 001191110102MACQD9K64028705
    PropagateID: 3893789529999548#1781417608751
    ReservedCode2: ""
---
# 安卓版刷视频闪退修复方案

## 根因
Clips页(精选片段)同时创建多个`<video>`元素，切换时旧的video不释放，2-3个视频后WebView内存溢出(OOM)被系统杀死。

## 修复清单

### 1. clip卡片video改为懒加载（最关键）
**文件**: `app/src/main/assets/www/app.js`
**位置**: `createClipCardFull` 函数（约line 449）

把:
```html
<video class="clip-card-video" preload="metadata" playsinline webkit-playsinline></video>
```
改为:
```html
<video class="clip-card-video" preload="none" playsinline webkit-playsinline></video>
```

`preload="none"`阻止所有卡片同时预加载视频数据。

### 2. 激活新clip时释放旧clip的video
**文件**: `app/src/main/assets/www/app.js`
**位置**: `activateClipCard` 函数（约line 480）

在函数开头添加旧视频清理:
```javascript
function activateClipCard(card, index) {
  // 释放所有非当前卡片的视频资源
  document.querySelectorAll('.clip-card-full').forEach(c => {
    if (c === card) return;
    const v = c.querySelector('.clip-card-video');
    if (v) {
      v.pause();
      v.removeAttribute('src');
      v.load(); // 触发释放
    }
    c.classList.remove('active');
  });
  card.classList.add('active');

  const video = card.querySelector('.clip-card-video');
  const videoUrl = card.dataset.video;
  const start = parseFloat(card.dataset.start) || 0;

  if (video && videoUrl) {
    video.src = videoUrl;
    video.currentTime = start;
    video.play().then(() => {
      card.querySelector('.clip-card-overlay').style.display = 'none';
      setupClipVideoEvents(card, video);
    }).catch(() => {});
  }
}
```

### 3. cleanupTimers增加clip视频清理
**文件**: `app/src/main/assets/www/app.js`
**位置**: `cleanupTimers` 函数（约line 121）

在函数内添加:
```javascript
function cleanupTimers() {
  if (danmakuTimer) { clearInterval(danmakuTimer); danmakuTimer = null; }
  if (interactionTimer) { clearInterval(interactionTimer); interactionTimer = null; }
  if (progressTimer) { clearInterval(progressTimer); progressTimer = null; }
  if (onlineTimer) { clearInterval(onlineTimer); onlineTimer = null; }
  if (hideControlsTimer) { clearTimeout(hideControlsTimer); hideControlsTimer = null; }
  if (bannerTimer) { clearInterval(bannerTimer); bannerTimer = null; }
  triggeredInteractions.clear();
  isLocked = false;
  controlsVisible = true;
  if (currentVideo) { currentVideo.pause(); currentVideo = null; }
  
  // 清理所有clip视频
  document.querySelectorAll('.clip-card-video').forEach(v => {
    v.pause();
    v.removeAttribute('src');
    v.load();
  });
}
```

### 4. Play页视频切换时释放旧视频
**文件**: `app/src/main/assets/www/app.js`
**位置**: `renderPlay` 函数（约line 802）

在函数开头（el.innerHTML赋值之前）添加:
```javascript
async function renderPlay(el, id, ep) {
  // 释放上一个播放页的视频
  if (currentVideo) {
    currentVideo.pause();
    currentVideo.removeAttribute('src');
    currentVideo.load();
    currentVideo = null;
  }
  el.innerHTML = '<div class="page"><div class="loading">加载中...</div></div>';
  // ... 后续代码不变
}
```

### 5. WebView内存优化（Android原生侧）
**文件**: `app/src/main/java/com/drama/player/MainActivity.java`
**位置**: `setupWebView` 方法内添加

```java
// 在 settings.setCacheMode 之后添加:
settings.setDatabaseEnabled(true);
settings.setAppCacheEnabled(true);
settings.setAppCachePath(getApplicationContext().getCacheDir().getAbsolutePath());
```

**位置**: `onDestroy` 方法增强清理:
```java
@Override
protected void onDestroy() {
  if (webView != null) {
    webView.loadUrl("about:blank");
    webView.clearHistory();
    webView.clearCache(true);
    webView.clearFormData();
    // 清理WebView存储
    WebStorage.getInstance().deleteAllData();
    webView.removeAllViews();
    webView.destroy();
  }
  if (server != null && serverStarted) {
    server.stop();
  }
  super.onDestroy();
}
```

### 6. AndroidManifest添加硬件加速（如果缺失）
**文件**: `app/src/main/AndroidManifest.xml`

在 `<application>` 标签上确保有:
```xml
android:hardwareAccelerated="true"
android:largeHeap="true"
```

## 执行顺序
1. 先改app.js（1-4步），这是主要修复
2. 再改MainActivity.java和AndroidManifest（5-6步），这是兜底
3. 改完后 `./gradlew assembleDebug` 编译测试
4. 安装后进入精选片段页，连续刷5个视频不闪退即修复成功

## 验证方法
1. 进入精选片段页，连续上下滑动5+个视频
2. 返回首页，再进播放页看完整剧
3. 反复进出clips页3次以上
4. 以上操作均不闪退=修复成功

---

> 本内容由 Coze AI 生成，请遵循相关法律法规及《人工智能生成合成内容标识办法》使用与传播。
