package com.itheima.reggie.common;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * 极简 JWT 工具（HS256），只用 JDK 自带加密库，不引入额外依赖
 * <p>
 * 令牌结构：base64url(header).base64url(payload).base64url(签名)
 * payload 形如 {"sub":"1","role":"ADMIN","exp":1765...}，因此令牌总是以 eyJ 开头。
 * <p>
 * 管理端与用户端使用两套不同的密钥：用户端令牌拿到管理端校验必然验签失败，
 * 这就是作业里说的「双密钥隔离」。
 */
public final class JwtUtil {

    private static final String HEADER = base64UrlEncode("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

    /** 管理端密钥 */
    private static final String ADMIN_SECRET = "reggie-admin-secret-key-2026-0123456789";
    /** 用户端密钥 */
    private static final String USER_SECRET = "reggie-user-secret-key-2026-9876543210";

    public static final String ROLE_ADMIN = "ADMIN";
    public static final String ROLE_USER = "USER";

    /** 令牌有效期：2 小时 */
    private static final long TTL_MILLIS = 2 * 60 * 60 * 1000L;

    private JwtUtil() {
    }

    /**
     * 签发令牌
     *
     * @param id   账号 id
     * @param role ADMIN 或 USER
     */
    public static String create(Long id, String role) {
        long exp = System.currentTimeMillis() + TTL_MILLIS;
        String payload = "{\"sub\":" + id + ",\"role\":\"" + role + "\",\"exp\":" + exp + "}";
        String body = HEADER + "." + base64UrlEncode(payload.getBytes(StandardCharsets.UTF_8));
        return body + "." + sign(body, secretOf(role));
    }

    /**
     * 校验令牌并取出账号 id
     *
     * @param token        请求头里的令牌
     * @param expectedRole 该接口期望的角色
     * @return 校验通过返回账号 id，否则返回 null
     */
    public static Long parse(String token, String expectedRole) {
        if (token == null || token.trim().isEmpty()) {
            return null;
        }
        String[] parts = token.trim().split("\\.");
        if (parts.length != 3) {
            return null;
        }
        String body = parts[0] + "." + parts[1];
        if (!sign(body, secretOf(expectedRole)).equals(parts[2])) {
            return null;
        }
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);
        Long id = readLong(payload, "sub");
        Long exp = readLong(payload, "exp");
        if (id == null || exp == null || exp < System.currentTimeMillis()) {
            return null;
        }
        return id;
    }

    private static String secretOf(String role) {
        return ROLE_USER.equals(role) ? USER_SECRET : ADMIN_SECRET;
    }

    private static String sign(String body, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return base64UrlEncode(mac.doFinal(body.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException("令牌签名失败", e);
        }
    }

    private static String base64UrlEncode(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    /** 从手写的 JSON 里取一个数字字段，取不到返回 null */
    private static Long readLong(String json, String key) {
        String flag = "\"" + key + "\":";
        int i = json.indexOf(flag);
        if (i < 0) {
            return null;
        }
        int start = i + flag.length();
        int end = start;
        while (end < json.length() && (Character.isDigit(json.charAt(end)) || json.charAt(end) == '-')) {
            end++;
        }
        try {
            return Long.parseLong(json.substring(start, end));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}