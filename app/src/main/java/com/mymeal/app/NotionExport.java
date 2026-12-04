package com.mymeal.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.net.ssl.HttpsURLConnection;

final class NotionExport {
    private static final String KEY_ALIAS = "mymeal-notion";
    private static final String API = "https://api.notion.com/v1/";
    private final SharedPreferences settings;

    NotionExport(Context context) {
        settings = context.getSharedPreferences("notion", Context.MODE_PRIVATE);
    }

    String source() {
        return settings.getString("source", "");
    }

    void configure(String source, String token) throws Exception {
        String id = source.replace("-", "");
        if (!id.matches("[0-9a-fA-F]{32}")) {
            throw new IllegalArgumentException("데이터 소스 ID를 확인하세요.");
        }
        if (token.isEmpty() && !source().equalsIgnoreCase(id)) {
            throw new IllegalArgumentException("새 데이터 소스의 토큰을 입력하세요.");
        }
        SharedPreferences.Editor edit = settings.edit().putString("source", id);
        if (!token.isEmpty()) {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key());
            edit.putString("iv", encode(cipher.getIV()));
            edit.putString("token", encode(cipher.doFinal(token.getBytes(StandardCharsets.UTF_8))));
        }
        if (!edit.commit()) {
            throw new IOException("Notion 설정을 저장하지 못했습니다.");
        }
    }

    void disconnect() {
        settings.edit().clear().apply();
    }

    private SecretKey key() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        SecretKey key = (SecretKey) store.getKey(KEY_ALIAS, null);
        if (key != null) {
            return key;
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .build());
        return generator.generateKey();
    }

    private static String encode(byte[] bytes) {
        return Base64.encodeToString(bytes, Base64.NO_WRAP);
    }

    private String token() throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key(),
                new GCMParameterSpec(128, Base64.decode(settings.getString("iv", ""), Base64.NO_WRAP)));
        return new String(cipher.doFinal(Base64.decode(settings.getString("token", ""),
                Base64.NO_WRAP)), StandardCharsets.UTF_8);
    }

    void send(String date, String summary) throws Exception {
        String source = source();
        String token = token();
        if (summary.length() > 19000) {
            throw new IOException("하루 기록이 너무 깁니다.");
        }
        JSONArray richText = new JSONArray();
        for (int start = 0; start < summary.length();) {
            int end = Math.min(start + 1900, summary.length());
            if (end < summary.length() && Character.isHighSurrogate(summary.charAt(end - 1))) {
                end--;
            }
            richText.put(text(summary.substring(start, end)));
            start = end;
        }
        String title = "myMEAL " + date;
        JSONObject properties = new JSONObject()
                .put("이름", new JSONObject().put("title", new JSONArray().put(text(title))))
                .put("식단", new JSONObject().put("rich_text", richText));
        JSONObject filter = new JSONObject().put("property", "이름")
                .put("title", new JSONObject().put("equals", title));
        JSONObject result = request("POST", "data_sources/" + source + "/query", token,
                new JSONObject().put("filter", filter).put("page_size", 2));
        JSONArray matches = result.getJSONArray("results");
        if (matches.length() > 1) {
            throw new IOException("같은 날짜가 Notion에 여러 개 있습니다.");
        }
        JSONObject body = new JSONObject().put("properties", properties);
        if (matches.length() == 0) {
            body.put("parent", new JSONObject().put("type", "data_source_id")
                    .put("data_source_id", source));
            request("POST", "pages", token, body);
        } else {
            request("PATCH", "pages/" + matches.getJSONObject(0).getString("id"), token, body);
        }
    }

    private static JSONObject text(String value) throws Exception {
        return new JSONObject().put("type", "text")
                .put("text", new JSONObject().put("content", value));
    }

    private static JSONObject request(String method, String path, String token, JSONObject body)
            throws Exception {
        HttpsURLConnection connection = (HttpsURLConnection) new URL(API + path).openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(15000);
            connection.setReadTimeout(15000);
            connection.setRequestMethod(method);
            connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setRequestProperty("Notion-Version", "2025-09-03");
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            connection.setDoOutput(true);
            try (OutputStream stream = connection.getOutputStream()) {
                stream.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                throw new IOException("Notion 요청 실패 (" + status + "). 접근 권한과 데이터베이스 설정을 확인하세요.");
            }
            try (InputStream stream = connection.getInputStream();
                 ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                int size;
                while ((size = stream.read(buffer)) != -1) {
                    bytes.write(buffer, 0, size);
                }
                return new JSONObject(bytes.toString("UTF-8"));
            }
        } finally {
            connection.disconnect();
        }
    }
}
