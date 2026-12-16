package com.mastercook777.heimdall;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

/** Guide selects a saved translation service or its own HTTPS chat service. */
final class GuideAiSettings {
    static final String LEGACY = "legacy";
    static final String LOCAL = "local";
    static final String SHARED = "shared";
    static final String SEPARATE = "separate";
    static final String DEEPSEEK = "https://api.deepseek.com";
    static final String DEEPSEEK_MODEL = "deepseek-flash";

    enum ScreenInput { ASK, IMAGE, OCR }

    String mode = LEGACY;
    String sharedModel = "";
    String baseUrl = "";
    String model = "";
    String apiKey = "";
    String verifiedText = "";
    String verifiedImage = "";
    ScreenInput screenChoice = ScreenInput.ASK;
    String screenScope = "";

    String effectiveMode(TranslationProviderConfig translation) {
        if (!LEGACY.equals(mode)) return mode;
        return translation.isOfficialDeepSeekEndpoint() && !translation.activeApiKey().isEmpty()
                ? SHARED : LOCAL;
    }

    Service service(TranslationProviderConfig translation) {
        if (SEPARATE.equals(mode)) return Service.create(baseUrl, model, apiKey);
        if (SHARED.equals(mode)) {
            return Service.create(translation.resolvedBaseUrl(),
                    sharedModel.isEmpty() ? translation.resolvedModel() : sharedModel,
                    translation.activeApiKey());
        }
        if (SHARED.equals(effectiveMode(translation))) {
            return Service.create(DEEPSEEK, DEEPSEEK_MODEL, translation.activeApiKey());
        }
        return null;
    }

    boolean textVerified(Service service) {
        return service != null && verifiedText.equals(service.signature());
    }

    ScreenInput screenInput(Service service) {
        if (service == null) return ScreenInput.OCR;
        if (screenScope.equals(service.signature())) return screenChoice;
        return LEGACY.equals(mode) && service.officialDeepSeek ? ScreenInput.IMAGE : ScreenInput.ASK;
    }

    void setScreenInput(Service service, ScreenInput choice) {
        screenChoice = choice;
        screenScope = service.signature();
    }

    static final class Service {
        final String endpoint;
        final String model;
        final String apiKey;
        final boolean officialDeepSeek;
        final boolean bigModelReasoningFlash;

        private Service(String endpoint, String model, String apiKey, boolean officialDeepSeek,
                boolean bigModelReasoningFlash) {
            this.endpoint = endpoint;
            this.model = model;
            this.apiKey = apiKey;
            this.officialDeepSeek = officialDeepSeek;
            this.bigModelReasoningFlash = bigModelReasoningFlash;
        }

        static Service create(String url, String model, String apiKey) {
            if (model.isEmpty() || apiKey.isEmpty()) return null;
            try {
                URI uri = new URI(url);
                if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null
                        || uri.getRawUserInfo() != null || uri.getRawQuery() != null
                        || uri.getRawFragment() != null) return null;
                boolean deepSeek = "api.deepseek.com".equalsIgnoreCase(uri.getHost())
                        && (uri.getPort() == -1 || uri.getPort() == 443);
                boolean bigModelFlash = "open.bigmodel.cn".equalsIgnoreCase(uri.getHost())
                        && (uri.getPort() == -1 || uri.getPort() == 443)
                        && ("glm-5.3-flash".equalsIgnoreCase(model)
                            || "glm-5.3-flashx".equalsIgnoreCase(model));
                String endpoint = deepSeek ? DEEPSEEK : url.replaceFirst("/+$", "");
                return new Service(endpoint, model, apiKey, deepSeek, bigModelFlash);
            } catch (Exception invalid) {
                return null;
            }
        }

        String signature() {
            try {
                byte[] input = (endpoint + '\n' + model + '\n' + apiKey)
                        .getBytes(StandardCharsets.UTF_8);
                return Base64.getEncoder().encodeToString(
                        MessageDigest.getInstance("SHA-256").digest(input));
            } catch (NoSuchAlgorithmException unavailable) {
                throw new IllegalStateException(unavailable);
            }
        }
    }
}
