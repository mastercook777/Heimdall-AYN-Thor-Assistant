package com.mastercook777.heimdall;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class TranslationSettingsStore {
    private static final String PREFS = "heimdall_translation_settings";
    private static final String KEY_ALIAS = "heimdall_translation_api_key_v1";
    private static final String ANDROID_KEY_STORE = "AndroidKeyStore";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final String LEGACY_API_KEY = "api_key_ciphertext";
    private static final String SILICONFLOW_API_KEY = "siliconflow_api_key_ciphertext";
    private static final String CUSTOM_API_KEY = "custom_api_key_ciphertext";

    private static final String GUIDE_KEY = "guide_api_key_ciphertext";
    private static final String GUIDE_TEXT = "guide_verified_text_ciphertext";
    private static final String GUIDE_IMAGE = "guide_verified_image_ciphertext";
    private static final String GUIDE_SCREEN_CHOICE = "guide_screen_choice";
    private static final String GUIDE_SCREEN_SCOPE = "guide_screen_scope_ciphertext";

    private TranslationSettingsStore() {}

    static TranslationProviderConfig load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        TranslationProviderConfig config = new TranslationProviderConfig();
        config.provider = prefs.getString("provider", TranslationProviderConfig.PROVIDER_SILICONFLOW);
        config.region = prefs.getString("region", TranslationProviderConfig.REGION_CHINA);
        config.customBaseUrl = prefs.getString("custom_base", "");
        config.customModel = prefs.getString("custom_model", "");
        migrateLegacyCiphertext(prefs, config.provider);
        config.siliconFlowApiKey = decrypt(prefs.getString(SILICONFLOW_API_KEY, ""));
        config.customApiKey = decrypt(prefs.getString(CUSTOM_API_KEY, ""));
        config.sanitize();
        return config;
    }

    static GuideAiSettings loadGuide(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        GuideAiSettings guide = new GuideAiSettings();
        guide.mode = prefs.getString("guide_mode",
                BuildConfig.DEBUG ? GuideAiSettings.LEGACY : GuideAiSettings.LOCAL);
        guide.sharedModel = prefs.getString("guide_shared_model", "");
        guide.baseUrl = prefs.getString("guide_base", "");
        guide.model = prefs.getString("guide_model", "");
        guide.apiKey = decrypt(prefs.getString(GUIDE_KEY, ""));
        guide.verifiedText = decrypt(prefs.getString(GUIDE_TEXT, ""));
        guide.verifiedImage = decrypt(prefs.getString(GUIDE_IMAGE, ""));
        if (prefs.contains(GUIDE_SCREEN_CHOICE)) {
            String choice = prefs.getString(GUIDE_SCREEN_CHOICE, "");
            if ("IMAGE".equals(choice) || "OCR".equals(choice)) {
                guide.screenChoice = GuideAiSettings.ScreenInput.valueOf(choice);
                guide.screenScope = decrypt(prefs.getString(GUIDE_SCREEN_SCOPE, ""));
            }
        } else if (!guide.verifiedImage.isEmpty()) {
            // The previous version enabled sharing when the player saved a passed image test.
            guide.screenChoice = GuideAiSettings.ScreenInput.IMAGE;
            guide.screenScope = guide.verifiedImage;
        }
        return guide;
    }

    static boolean saveGuideScreenInput(Context context, GuideAiSettings.Service service,
            GuideAiSettings.ScreenInput choice) {
        if (choice == GuideAiSettings.ScreenInput.ASK) return false;
        GuideAiSettings.Service saved = loadGuide(context).service(load(context));
        if (saved == null || !saved.signature().equals(service.signature())) return false;
        String scope = encrypt(service.signature());
        return !scope.isEmpty() && context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit().putString(GUIDE_SCREEN_CHOICE, choice.name())
                .putString(GUIDE_SCREEN_SCOPE, scope).commit();
    }

    static boolean save(Context context, TranslationProviderConfig value) {
        return save(context, value, null);
    }

    static boolean save(Context context, TranslationProviderConfig value, GuideAiSettings guide) {
        TranslationProviderConfig config = value == null
                ? new TranslationProviderConfig() : value.copy();
        String siliconFlowEncrypted = encrypt(config.siliconFlowApiKey);
        if (config.siliconFlowApiKey.length() > 0 && siliconFlowEncrypted.length() == 0) {
            return false;
        }
        String customEncrypted = encrypt(config.customApiKey);
        if (config.customApiKey.length() > 0 && customEncrypted.length() == 0) return false;
        SharedPreferences.Editor editor = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .edit()
                .putString("provider", config.provider)
                .putString("region", config.region)
                .putString("custom_base", config.customBaseUrl)
                .putString("custom_model", config.customModel)
                .putString(SILICONFLOW_API_KEY, siliconFlowEncrypted)
                .putString(CUSTOM_API_KEY, customEncrypted)
                .remove(LEGACY_API_KEY);
        if (guide != null) {
            String key = encrypt(guide.apiKey);
            GuideAiSettings.Service chosen = guide.service(config);
            String text = guide.textVerified(chosen) ? encrypt(guide.verifiedText) : "";
            boolean imageVerified = chosen != null && guide.verifiedImage.equals(chosen.signature());
            String image = imageVerified ? encrypt(guide.verifiedImage) : "";
            GuideAiSettings.ScreenInput choice = chosen == null ? GuideAiSettings.ScreenInput.ASK
                    : guide.screenInput(chosen);
            String scope = choice == GuideAiSettings.ScreenInput.ASK ? "" : encrypt(chosen.signature());
            if ((!guide.apiKey.isEmpty() && key.isEmpty())
                    || (guide.textVerified(chosen) && text.isEmpty())
                    || (imageVerified && image.isEmpty())
                    || (choice != GuideAiSettings.ScreenInput.ASK && scope.isEmpty())) return false;
            editor.putString("guide_mode", guide.mode)
                    .putString("guide_shared_model", guide.sharedModel)
                    .putString("guide_base", guide.baseUrl)
                    .putString("guide_model", guide.model)
                    .putString(GUIDE_KEY, key)
                    .putString(GUIDE_TEXT, text)
                    .putString(GUIDE_IMAGE, image)
                    .putString(GUIDE_SCREEN_CHOICE, choice.name())
                    .putString(GUIDE_SCREEN_SCOPE, scope);
        }
        return editor.commit();
    }

    static void migrateLegacyCiphertext(SharedPreferences prefs, String selectedProvider) {
        if (prefs == null || !prefs.contains(LEGACY_API_KEY)) return;
        String legacy = prefs.getString(LEGACY_API_KEY, "");
        String destination = TranslationProviderConfig.PROVIDER_CUSTOM.equals(selectedProvider)
                ? CUSTOM_API_KEY : SILICONFLOW_API_KEY;
        SharedPreferences.Editor editor = prefs.edit();
        if (!prefs.contains(destination)) editor.putString(destination, legacy);
        editor.remove(LEGACY_API_KEY).apply();
    }

    private static String encrypt(String plaintext) {
        if (plaintext == null || plaintext.length() == 0) return "";
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey());
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            return Base64.encodeToString(cipher.getIV(), Base64.NO_WRAP) + "."
                    + Base64.encodeToString(ciphertext, Base64.NO_WRAP);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static String decrypt(String saved) {
        if (saved == null || saved.length() == 0) return "";
        try {
            String[] parts = saved.split("\\.", 2);
            if (parts.length != 2) return "";
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), new GCMParameterSpec(128,
                    Base64.decode(parts[0], Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(parts[1], Base64.NO_WRAP)),
                    StandardCharsets.UTF_8);
        } catch (Exception ignored) {
            return "";
        }
    }

    private static SecretKey getOrCreateKey() throws Exception {
        KeyStore keyStore = KeyStore.getInstance(ANDROID_KEY_STORE);
        keyStore.load(null);
        java.security.Key saved = keyStore.getKey(KEY_ALIAS, null);
        if (saved instanceof SecretKey) return (SecretKey) saved;
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,
                ANDROID_KEY_STORE);
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }
}
