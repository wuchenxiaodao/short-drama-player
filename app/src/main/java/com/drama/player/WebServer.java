package com.drama.player;

import android.content.Context;
import android.content.res.AssetManager;
import android.os.Environment;
import android.util.Log;
import android.webkit.MimeTypeMap;
import fi.iki.elonen.NanoHTTPD;
import java.io.*;
import java.util.*;
import java.io.ByteArrayInputStream;

public class WebServer extends NanoHTTPD {
    private final Context context;
    private final ApiRouter apiRouter;
    private final AssetManager assets;
    private static byte[] cachedPlaceholderMp4 = null;

    // 硬编码已知视频目录名，避免 File.listFiles() 遍历中文目录导致 JNI 崩溃
    private static final String[] KNOWN_VIDEO_DIRS = {
        "北派寻宝笔记",
        "天下第一纨绔",
        "十八岁太奶奶驾到，重整家族荣耀第三部",
        "幸得相遇离婚时",
        "荒年全村啃树皮，我有系统满仓肉",
        "家里家外"
    };

    public WebServer(Context ctx, int port) {
        super(port);
        this.context = ctx;
        this.apiRouter = new ApiRouter(ctx);
        this.assets = ctx.getAssets();
    }

    private static final String TAG = "WebServer";

    @Override
    public Response serve(IHTTPSession session) {
        String uri = session.getUri();
        Method method = session.getMethod();
        Map<String, String> params = session.getParms();
        Log.d(TAG, method + " " + uri + " params=" + params);

        try {
            // Serve HLS files (.m3u8, .ts) from /hls/ directory
            if (uri.startsWith("/hls/")) {
                return serveHlsFile(uri, session);
            }

            // Serve video files from /sdcard/videos/ with Range support
            if (uri.startsWith("/videos/")) {
                return serveVideoFile(uri, session);
            }

            // Placeholder video endpoint
            if (uri.startsWith("/api/video/placeholder/")) {
                return servePlaceholderVideo(uri, session);
            }

            if (uri.startsWith("/api/")) {
                String body = "";
                if (method == Method.POST) {
                    Map<String, String> bodyMap = new HashMap<>();
                    session.parseBody(bodyMap);
                    body = bodyMap.getOrDefault("postData", bodyMap.getOrDefault("json", ""));
                }
                String json = apiRouter.handle(method.name(), uri, body, params);
                Log.d(TAG, "API response: " + json.substring(0, Math.min(200, json.length())));
                Response resp = newFixedLengthResponse(Response.Status.OK, "application/json; charset=utf-8", json);
                resp.addHeader("Access-Control-Allow-Origin", "*");
                resp.addHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
                resp.addHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
                return resp;
            }

            if (uri.equals("/")) uri = "/index.html";

            String assetPath = "www" + uri;
            if (assetExists(assetPath)) {
                return serveAsset(assetPath);
            }

            if (assetExists(assetPath + "/index.html")) {
                return serveAsset(assetPath + "/index.html");
            }

            for (String ext : new String[]{".html", ".js", ".css", ".json"}) {
                if (assetExists(assetPath + ext)) {
                    return serveAsset(assetPath + ext);
                }
            }

            if (assetExists("www/index.html")) {
                return serveAsset("www/index.html");
            }

            return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not Found");
        } catch (Throwable t) {
            Log.e(TAG, "Serve error: " + t.getMessage(), t);
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Internal error");
        }
    }

    private boolean assetExists(String path) {
        try {
            InputStream is = assets.open(path);
            is.close();
            return true;
        } catch (IOException e) {
            return false;
        }
    }

    private Response serveAsset(String path) throws IOException {
        InputStream is = assets.open(path);
        String mime = getMimeType(path);
        boolean isText = path.endsWith(".html") || path.endsWith(".css") || path.endsWith(".js") || path.endsWith(".json") || path.endsWith(".svg");
        if (isText) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] tmp = new byte[8192];
            int len;
            while ((len = is.read(tmp)) > 0) buf.write(tmp, 0, len);
            is.close();
            Response resp = newFixedLengthResponse(Response.Status.OK, mime, new String(buf.toByteArray(), "UTF-8"));
            resp.addHeader("Cache-Control", "public, max-age=3600");
            return resp;
        }
        int size = is.available();
        Response resp = newFixedLengthResponse(Response.Status.OK, mime, is, size > 0 ? size : -1);
        resp.addHeader("Cache-Control", "public, max-age=3600");
        return resp;
    }

    private String getMimeType(String path) {
        String ext = MimeTypeMap.getFileExtensionFromUrl(path);
        if (ext != null) {
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext);
            if (mime != null) return mime;
        }
        if (path.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".json")) return "application/json; charset=utf-8";
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".webp")) return "image/webp";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".m3u8")) return "application/vnd.apple.mpegurl";
        if (path.endsWith(".ts")) return "video/mp2t";
        return "application/octet-stream";
    }

    private Response serveVideoFile(String uri, IHTTPSession session) {
        FileInputStream fis = null;
        try {
            String decoded = java.net.URLDecoder.decode(uri.substring("/videos/".length()), "UTF-8");

            // 1. 先尝试从 assets 复制到内部存储（assets 中的视频需要复制才能 RandomAccess）
            File internalVideo = new File(context.getFilesDir(), "videos/" + decoded);
            if (!internalVideo.exists()) {
                String assetPath = "www/videos/" + decoded;
                try {
                    InputStream is = assets.open(assetPath);
                    internalVideo.getParentFile().mkdirs();
                    FileOutputStream fos = new FileOutputStream(internalVideo);
                    byte[] buf = new byte[65536];
                    int len;
                    while ((len = is.read(buf)) > 0) fos.write(buf, 0, len);
                    fos.close();
                    is.close();
                    Log.d(TAG, "Copied from assets: " + assetPath);
                } catch (IOException e) {
                    // assets 中没有，继续尝试 sdcard
                }
            }

            File videoFile = null;
            if (internalVideo.exists() && internalVideo.isFile()) {
                videoFile = internalVideo;
            }

            // 2. 回退到 sdcard
            if (videoFile == null) {
                File videoDir = Environment.getExternalStorageDirectory();
                File videosRoot = new File(videoDir, "videos");
                if (videosRoot.exists() && videosRoot.isDirectory()) {
                    File sdFile = new File(videosRoot, decoded);
                    if (sdFile.exists() && sdFile.isFile()) {
                        videoFile = sdFile;
                    } else {
                        String[] parts = decoded.split("/", 2);
                        if (parts.length == 2) {
                            String targetDir = parts[0];
                            String prefix = targetDir.length() >= 2 ? targetDir.substring(0, 2) : targetDir;
                            for (String knownDir : KNOWN_VIDEO_DIRS) {
                                String knownPrefix = knownDir.length() >= 2 ? knownDir.substring(0, 2) : knownDir;
                                if (knownDir.startsWith(prefix) || prefix.startsWith(knownPrefix)) {
                                    File candidate = new File(videosRoot, knownDir + "/" + parts[1]);
                                    if (candidate.exists() && candidate.isFile()) {
                                        videoFile = candidate;
                                        break;
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (videoFile == null || !videoFile.exists() || !videoFile.isFile()) {
                return servePlaceholderVideo(uri, session);
            }

            long fileLength = videoFile.length();
            String rangeHeader = session.getHeaders().get("range");

            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                String[] ranges = rangeHeader.substring(6).split("-");
                long start = Long.parseLong(ranges[0]);
                long end = ranges.length > 1 && !ranges[1].isEmpty() ? Long.parseLong(ranges[1]) : fileLength - 1;
                if (end >= fileLength) end = fileLength - 1;
                long contentLength = end - start + 1;

                fis = new FileInputStream(videoFile);
                fis.skip(start);

                Response resp = newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, "video/mp4", fis, contentLength);
                resp.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileLength);
                resp.addHeader("Content-Length", String.valueOf(contentLength));
                resp.addHeader("Accept-Ranges", "bytes");
                resp.addHeader("Cache-Control", "public, max-age=3600");
                fis = null; // 交给 NanoHTTPD 管理
                return resp;
            }

            fis = new FileInputStream(videoFile);
            Response resp = newFixedLengthResponse(Response.Status.OK, "video/mp4", fis, fileLength);
            resp.addHeader("Content-Length", String.valueOf(fileLength));
            resp.addHeader("Accept-Ranges", "bytes");
            resp.addHeader("Cache-Control", "public, max-age=3600");
            fis = null; // 交给 NanoHTTPD 管理
            return resp;
        } catch (Exception e) {
            Log.e(TAG, "Error serving video: " + e.getMessage());
            if (fis != null) { try { fis.close(); } catch (IOException ignored) {} }
            return servePlaceholderVideo(uri, session);
        }
    }

    private Response serveFileWithRange(File file, String mime, IHTTPSession session) throws IOException {
        long fileLength = file.length();
        String rangeHeader = session.getHeaders().get("range");

        if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
            String[] ranges = rangeHeader.substring(6).split("-");
            long start = Long.parseLong(ranges[0]);
            long end = ranges.length > 1 && !ranges[1].isEmpty() ? Long.parseLong(ranges[1]) : fileLength - 1;
            if (end >= fileLength) end = fileLength - 1;
            long contentLength = end - start + 1;

            FileInputStream fis = new FileInputStream(file);
            fis.skip(start);
            Response resp = newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, mime, fis, contentLength);
            resp.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileLength);
            resp.addHeader("Content-Length", String.valueOf(contentLength));
            resp.addHeader("Accept-Ranges", "bytes");
            resp.addHeader("Cache-Control", "public, max-age=3600");
            return resp;
        }

        FileInputStream fis = new FileInputStream(file);
        Response resp = newFixedLengthResponse(Response.Status.OK, mime, fis, fileLength);
        resp.addHeader("Content-Length", String.valueOf(fileLength));
        resp.addHeader("Accept-Ranges", "bytes");
        resp.addHeader("Cache-Control", "public, max-age=3600");
        return resp;
    }

    private Response serveHlsFile(String uri, IHTTPSession session) {
        FileInputStream fis = null;
        try {
            String decoded = java.net.URLDecoder.decode(uri.substring("/hls/".length()), "UTF-8");

            // 1. 尝试从内部存储读取
            File internalFile = new File(context.getFilesDir(), "hls/" + decoded);
            if (!internalFile.exists()) {
                // 2. 尝试从 assets 复制
                String assetPath = "www/hls/" + decoded;
                try {
                    InputStream is = assets.open(assetPath);
                    internalFile.getParentFile().mkdirs();
                    FileOutputStream fos = new FileOutputStream(internalFile);
                    byte[] buf = new byte[65536];
                    int len;
                    while ((len = is.read(buf)) > 0) fos.write(buf, 0, len);
                    fos.close();
                    is.close();
                } catch (IOException e) {
                    // assets 中没有，继续尝试 sdcard
                }
            }

            File hlsFile = null;
            if (internalFile.exists() && internalFile.isFile()) {
                hlsFile = internalFile;
            }

            // 3. 回退到 sdcard/hls/
            if (hlsFile == null) {
                File sdHls = new File(Environment.getExternalStorageDirectory(), "hls/" + decoded);
                if (sdHls.exists() && sdHls.isFile()) {
                    hlsFile = sdHls;
                }
            }

            if (hlsFile == null || !hlsFile.exists() || !hlsFile.isFile()) {
                return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "HLS file not found");
            }

            String mime = getMimeType(decoded);
            long fileLength = hlsFile.length();

            // .m3u8 和小文件直接全量返回，.ts 支持 Range
            if (decoded.endsWith(".ts") && fileLength > 65536) {
                String rangeHeader = session.getHeaders().get("range");
                if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                    String[] ranges = rangeHeader.substring(6).split("-");
                    long start = Long.parseLong(ranges[0]);
                    long end = ranges.length > 1 && !ranges[1].isEmpty() ? Long.parseLong(ranges[1]) : fileLength - 1;
                    if (end >= fileLength) end = fileLength - 1;
                    long contentLength = end - start + 1;

                    fis = new FileInputStream(hlsFile);
                    fis.skip(start);
                    Response resp = newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, mime, fis, contentLength);
                    resp.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileLength);
                    resp.addHeader("Content-Length", String.valueOf(contentLength));
                    resp.addHeader("Accept-Ranges", "bytes");
                    resp.addHeader("Cache-Control", "public, max-age=3600");
                    fis = null;
                    return resp;
                }
            }

            // 全量返回（m3u8 或小 ts 文件）
            fis = new FileInputStream(hlsFile);
            Response resp = newFixedLengthResponse(Response.Status.OK, mime, fis, fileLength);
            resp.addHeader("Content-Length", String.valueOf(fileLength));
            resp.addHeader("Accept-Ranges", "bytes");
            resp.addHeader("Cache-Control", "public, max-age=3600");
            fis = null;
            return resp;
        } catch (Exception e) {
            Log.e(TAG, "Error serving HLS: " + e.getMessage());
            if (fis != null) { try { fis.close(); } catch (IOException ignored) {} }
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "HLS error");
        }
    }

    private Response servePlaceholderVideo(String uri, IHTTPSession session) {
        try {
            byte[] mp4 = generatePlaceholderMp4();
            long fileLength = mp4.length;
            String rangeHeader = session.getHeaders().get("range");

            if (rangeHeader != null && rangeHeader.startsWith("bytes=")) {
                String[] ranges = rangeHeader.substring(6).split("-");
                long start = Long.parseLong(ranges[0]);
                long end = ranges.length > 1 && !ranges[1].isEmpty() ? Long.parseLong(ranges[1]) : fileLength - 1;
                if (end >= fileLength) end = fileLength - 1;
                long contentLength = end - start + 1;

                byte[] rangeData = new byte[(int) contentLength];
                System.arraycopy(mp4, (int) start, rangeData, 0, (int) contentLength);

                Response resp = newFixedLengthResponse(Response.Status.PARTIAL_CONTENT, "video/mp4", new ByteArrayInputStream(rangeData), contentLength);
                resp.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileLength);
                resp.addHeader("Content-Length", String.valueOf(contentLength));
                resp.addHeader("Accept-Ranges", "bytes");
                resp.addHeader("Cache-Control", "public, max-age=3600");
                return resp;
            }

            Response resp = newFixedLengthResponse(Response.Status.OK, "video/mp4", new ByteArrayInputStream(mp4), mp4.length);
            resp.addHeader("Accept-Ranges", "bytes");
            resp.addHeader("Content-Length", String.valueOf(mp4.length));
            resp.addHeader("Cache-Control", "public, max-age=3600");
            return resp;
        } catch (Exception e) {
            return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Video error");
        }
    }

    private static byte[] generatePlaceholderMp4() {
        if (cachedPlaceholderMp4 != null) return cachedPlaceholderMp4;
        try {
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            byte[] sps = hexToBytes("67640014acc805015c5808080a000007d200017703");
            byte[] pps = hexToBytes("68ebcb22c8");
            byte[] idr = hexToBytes("658880401ffe2428ac0980");

            java.io.ByteArrayOutputStream mdatContent = new java.io.ByteArrayOutputStream();
            writeNalu(mdatContent, sps);
            writeNalu(mdatContent, pps);
            for (int f = 0; f < 90; f++) {
                writeNalu(mdatContent, idr);
            }
            byte[] mdatPayload = mdatContent.toByteArray();

            writeBox(baos, "ftyp", hexToBytes("69736f6d0000000069736f6d61766331"));

            java.io.ByteArrayOutputStream moos = new java.io.ByteArrayOutputStream();
            byte[] mvhd = new byte[108];
            mvhd[0] = 0;
            writeInt32BE(mvhd, 12, 1000);
            writeInt32BE(mvhd, 16, 90000);
            writeInt32BE(mvhd, 20, 0x00010000);
            mvhd[24] = 0x01;
            writeInt32BE(mvhd, 36, 0x00010000);
            writeInt32BE(mvhd, 52, 0x00010000);
            writeInt32BE(mvhd, 68, 0x40000000);
            writeInt32BE(mvhd, 104, 2);
            writeBox(moos, "mvhd", mvhd);

            java.io.ByteArrayOutputStream trakOs = new java.io.ByteArrayOutputStream();
            byte[] tkhd = new byte[84];
            tkhd[0] = 0;
            tkhd[3] = 0x01;
            writeInt32BE(tkhd, 20, 90000);
            writeInt32BE(tkhd, 76, 320 << 16);
            writeInt32BE(tkhd, 80, 240 << 16);
            writeInt32BE(tkhd, 40, 0x00010000);
            writeInt32BE(tkhd, 56, 0x00010000);
            writeInt32BE(tkhd, 72, 0x40000000);
            writeBox(trakOs, "tkhd", tkhd);

            java.io.ByteArrayOutputStream mdiaOs = new java.io.ByteArrayOutputStream();
            byte[] mdhd = new byte[24];
            mdhd[0] = 0;
            writeInt32BE(mdhd, 12, 30);
            writeInt32BE(mdhd, 16, 90);
            mdhd[20] = 0x55;
            mdhd[21] = (byte) 0xc4;
            writeBox(mdiaOs, "mdhd", mdhd);

            byte[] hdlr = new byte[25];
            hdlr[0] = 0;
            hdlr[4] = 'v'; hdlr[5] = 'i'; hdlr[6] = 'd'; hdlr[7] = 'e';
            hdlr[20] = 'V'; hdlr[21] = 'i'; hdlr[22] = 'd'; hdlr[23] = 'e'; hdlr[24] = 'o';
            writeBox(mdiaOs, "hdlr", hdlr);

            java.io.ByteArrayOutputStream minfOs = new java.io.ByteArrayOutputStream();
            byte[] vmhd = new byte[12];
            vmhd[0] = 0;
            vmhd[3] = 0x01;
            writeBox(minfOs, "vmhd", vmhd);

            java.io.ByteArrayOutputStream drefOs = new java.io.ByteArrayOutputStream();
            byte[] drefEntry = new byte[12];
            drefEntry[3] = 0x01;
            drefEntry[4] = 'u'; drefEntry[5] = 'r'; drefEntry[6] = 'l'; drefEntry[7] = ' ';
            writeBox(drefOs, "url ", drefEntry);
            byte[] drefData = drefOs.toByteArray();
            java.io.ByteArrayOutputStream dinfOs = new java.io.ByteArrayOutputStream();
            java.io.ByteArrayOutputStream drefInner = new java.io.ByteArrayOutputStream();
            byte[] drefHeader = new byte[8];
            drefHeader[3] = 0;
            writeInt32BE(drefHeader, 4, 1);
            drefInner.write(drefHeader);
            drefInner.write(drefData);
            writeBox(dinfOs, "dref", drefInner.toByteArray());
            writeBox(minfOs, "dinf", dinfOs.toByteArray());

            java.io.ByteArrayOutputStream stblOs = new java.io.ByteArrayOutputStream();
            java.io.ByteArrayOutputStream stsdInner = new java.io.ByteArrayOutputStream();
            byte[] stsdHeader = new byte[8];
            stsdHeader[3] = 0;
            writeInt32BE(stsdHeader, 4, 1);
            stsdInner.write(stsdHeader);

            java.io.ByteArrayOutputStream avc1Os = new java.io.ByteArrayOutputStream();
            byte[] avc1Prefix = new byte[78];
            avc1Prefix[3] = 0x01;
            writeInt16BE(avc1Prefix, 24, 320);
            writeInt16BE(avc1Prefix, 26, 240);
            writeInt32BE(avc1Prefix, 28, 0x00480000);
            writeInt32BE(avc1Prefix, 32, 0x00480000);
            avc1Prefix[40] = 0x01;
            avc1Prefix[42] = (byte) 0x18;
            avc1Prefix[44] = (byte) 0xff;
            avc1Os.write(avc1Prefix);

            java.io.ByteArrayOutputStream avcCOs = new java.io.ByteArrayOutputStream();
            byte[] avcCData = new byte[15 + sps.length + pps.length];
            avcCData[0] = 1;
            avcCData[1] = 0x64;
            avcCData[2] = 0x00;
            avcCData[3] = 0x14;
            avcCData[4] = (byte) 0xff;
            avcCData[5] = (byte) 0xe1;
            avcCData[6] = (byte) sps.length;
            System.arraycopy(sps, 0, avcCData, 7, sps.length);
            int ppsOffset = 7 + sps.length;
            avcCData[ppsOffset] = 1;
            avcCData[ppsOffset + 1] = (byte) pps.length;
            System.arraycopy(pps, 0, avcCData, ppsOffset + 2, pps.length);
            writeBox(avc1Os, "avcC", avcCData);

            writeBox(stsdInner, "avc1", avc1Os.toByteArray());
            writeBox(stblOs, "stsd", stsdInner.toByteArray());

            byte[] stts = new byte[24];
            writeInt32BE(stts, 4, 1);
            writeInt32BE(stts, 8, 90);
            writeInt32BE(stts, 12, 1);
            writeBox(stblOs, "stts", stts);

            byte[] stsc = new byte[20];
            writeInt32BE(stsc, 4, 1);
            writeInt32BE(stsc, 8, 1);
            writeInt32BE(stsc, 12, 1);
            writeInt32BE(stsc, 16, 1);
            writeBox(stblOs, "stsc", stsc);

            byte[] stsz = new byte[12 + 90 * 4];
            writeInt32BE(stsz, 4, 0);
            writeInt32BE(stsz, 8, 90);
            int frameSize = 4 + idr.length;
            int firstFrameSize = (4 + sps.length) + (4 + pps.length) + (4 + idr.length);
            writeInt32BE(stsz, 12, firstFrameSize);
            for (int i = 1; i < 90; i++) {
                writeInt32BE(stsz, 12 + i * 4, frameSize);
            }
            writeBox(stblOs, "stsz", stsz);

            byte[] stco = new byte[8 + 4];
            stco[3] = 0;
            writeInt32BE(stco, 4, 1);
            writeBox(stblOs, "stco", stco);

            writeBox(minfOs, "stbl", stblOs.toByteArray());
            writeBox(mdiaOs, "minf", minfOs.toByteArray());
            writeBox(trakOs, "mdia", mdiaOs.toByteArray());
            writeBox(moos, "trak", trakOs.toByteArray());

            byte[] moovData = moos.toByteArray();
            int ftypSize = 8 + hexToBytes("69736f6d0000000069736f6d61766331").length;
            int mdatOffset = ftypSize + 8 + moovData.length + 8;
            patchStcoOffset(moovData, mdatOffset);
            writeBox(baos, "moov", moovData);
            writeBox(baos, "mdat", mdatPayload);

            cachedPlaceholderMp4 = baos.toByteArray();
            return cachedPlaceholderMp4;
        } catch (Exception e) {
            String hex = "0000001c6674797069736f6d0000000069736f6d69736f32"
                       + "6d7034310000000866726565000000546d6f6f760000004c"
                       + "6d76686400000000000000000000000000000000000003e8"
                       + "000000010000000000000000000000000001000000000000"
                       + "000000000000000000010000000000000000000000000000"
                       + "00010000000000000000000000";
            cachedPlaceholderMp4 = hexToBytes(hex);
            return cachedPlaceholderMp4;
        }
    }

    private static byte[] hexToBytes(String hex) {
        byte[] data = new byte[hex.length() / 2];
        for (int i = 0; i < data.length; i++) {
            data[i] = (byte) Integer.parseInt(hex.substring(i * 2, i * 2 + 2), 16);
        }
        return data;
    }

    private static void writeNalu(java.io.ByteArrayOutputStream os, byte[] nalu) {
        os.write((nalu.length >> 24) & 0xff);
        os.write((nalu.length >> 16) & 0xff);
        os.write((nalu.length >> 8) & 0xff);
        os.write(nalu.length & 0xff);
        try { os.write(nalu); } catch (java.io.IOException e) { }
    }

    private static void writeBox(java.io.ByteArrayOutputStream os, String type, byte[] data) {
        int size = 8 + data.length;
        os.write((size >> 24) & 0xff);
        os.write((size >> 16) & 0xff);
        os.write((size >> 8) & 0xff);
        os.write(size & 0xff);
        os.write(type.charAt(0));
        os.write(type.charAt(1));
        os.write(type.charAt(2));
        os.write(type.charAt(3));
        try { os.write(data); } catch (java.io.IOException e) { }
    }

    private static void writeInt32BE(byte[] buf, int offset, int val) {
        buf[offset] = (byte) ((val >> 24) & 0xff);
        buf[offset + 1] = (byte) ((val >> 16) & 0xff);
        buf[offset + 2] = (byte) ((val >> 8) & 0xff);
        buf[offset + 3] = (byte) (val & 0xff);
    }

    private static void writeInt16BE(byte[] buf, int offset, int val) {
        buf[offset] = (byte) ((val >> 8) & 0xff);
        buf[offset + 1] = (byte) (val & 0xff);
    }

    private static void patchStcoOffset(byte[] moovData, int offset) {
        String stcoSig = "stco";
        for (int i = 0; i < moovData.length - 8; i++) {
            if (moovData[i] == 's' && moovData[i+1] == 't' && moovData[i+2] == 'c' && moovData[i+3] == 'o') {
                writeInt32BE(moovData, i + 8, offset);
                return;
            }
        }
    }
}
