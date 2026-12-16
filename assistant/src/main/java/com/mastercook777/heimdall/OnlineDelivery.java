package com.mastercook777.heimdall;

import android.os.Handler;
import android.os.Looper;

import org.json.JSONException;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class OnlineDelivery {
    static final String CNB_REPOSITORY =
            "https://cnb.cool/heimdall-assistant/heimdall-community-profiles";
    static final String GITHUB_REPOSITORY =
            "https://github.com/mastercook777/Heimdall-AYN-Thor-Assistant";
    private static final String[] ROOTS = {
            CNB_REPOSITORY + "/-/git/raw/main/distribution/v1/",
            "https://raw.githubusercontent.com/mastercook777/Heimdall-AYN-Thor-Assistant/main/distribution/v1/"
    };

    private static final ExecutorService WORKER = Executors.newFixedThreadPool(2, work -> {
        Thread thread = new Thread(work, "heimdall-online-delivery");
        thread.setDaemon(true);
        return thread;
    });
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    interface Decoder<T> {
        T decode(byte[] bytes) throws JSONException, IOException;
    }

    private OnlineDelivery() {}

    static void execute(Runnable work) {
        WORKER.execute(work);
    }

    static void post(Runnable work) {
        MAIN.post(work);
    }

    static <T> T read(String path, int maxBytes, Decoder<T> decoder) throws IOException {
        IOException failure = new IOException("No delivery source available");
        for (String root : ROOTS) {
            try {
                return decoder.decode(download(new URL(root + path), maxBytes));
            } catch (IOException e) {
                failure = e;
            } catch (JSONException e) {
                failure = new IOException("Invalid delivery document", e);
            }
        }
        throw failure;
    }

    private static byte[] download(URL source, int maxBytes) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) source.openConnection();
        connection.setInstanceFollowRedirects(false);
        connection.setConnectTimeout(4000);
        connection.setReadTimeout(6000);
        connection.setUseCaches(false);
        connection.setRequestProperty("Accept-Encoding", "identity");
        try {
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("Delivery source unavailable");
            }
            if (connection.getContentLengthLong() > maxBytes) {
                throw new IOException("Delivery response too large");
            }
            try (InputStream input = connection.getInputStream();
                    ByteArrayOutputStream output = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[8192];
                for (int read; (read = input.read(buffer)) != -1; ) {
                    if (output.size() + read > maxBytes) {
                        throw new IOException("Delivery response too large");
                    }
                    output.write(buffer, 0, read);
                }
                return output.toByteArray();
            }
        } finally {
            connection.disconnect();
        }
    }

    static String utf8(byte[] bytes) {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    static String sha256(byte[] bytes) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(bytes);
            char[] hex = "0123456789abcdef".toCharArray();
            StringBuilder result = new StringBuilder(64);
            for (byte value : hash) {
                result.append(hex[(value & 0xff) >>> 4]).append(hex[value & 0xf]);
            }
            return result.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }
}
