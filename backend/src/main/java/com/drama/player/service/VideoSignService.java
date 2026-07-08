package com.drama.player.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Service
public class VideoSignService {
    @Value("${app.video.sign-secret:drama-sign-secret-2024}")
    private String signSecret;

    @Value("${app.video.sign-expire-seconds:3600}")
    private int expireSeconds;

    public String signUrl(String url, Long userId) {
        if (url == null || url.isEmpty()) return url;
        long expire = System.currentTimeMillis() / 1000 + expireSeconds;
        String payload = url + "|" + (userId != null ? userId : 0) + "|" + expire;
        String sign = hmacMd5(signSecret, payload);
        String sep = url.contains("?") ? "&" : "?";
        return url + sep + "sign=" + sign + "&uid=" + (userId != null ? userId : 0) + "&expire=" + expire;
    }

    public boolean verify(String url, String sign, Long uid, long expire) {
        if (System.currentTimeMillis() / 1000 > expire) return false;
        String payload = url + "|" + uid + "|" + expire;
        String expected = hmacMd5(signSecret, payload);
        return expected.equals(sign);
    }

    private String hmacMd5(String key, String data) {
        try {
            Mac mac = Mac.getInstance("HmacMD5");
            mac.init(new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacMD5"));
            byte[] bytes = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("HMAC MD5 failed", e);
        }
    }
}
