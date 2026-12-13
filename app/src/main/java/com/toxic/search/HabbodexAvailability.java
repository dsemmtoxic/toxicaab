package com.toxic.search;

import java.io.IOException;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import org.json.JSONObject;

final class HabbodexAvailability {
    private static final String FURNI_CODE = "clothing_nftyummy";
    static final String FURNI_URL = ClothingDetails.API + FURNI_CODE;

    static boolean isBootItem(String url,String body) {
        if(!FURNI_URL.equals(url) || body==null || !body.trim().startsWith("{")) return false;
        try { return ClothingDetails.valid(new JSONObject(body),FURNI_CODE); }
        catch(org.json.JSONException invalid){ return false; }
    }

    static boolean isChallenge(String mitigated, String page) {
        if (mitigated != null && "challenge".equalsIgnoreCase(mitigated.trim())) return true;
        String text = page == null ? "" : page.trim().toLowerCase(Locale.ROOT);
        if (text.startsWith("{") || text.startsWith("[")) return false;
        return text.contains("cf-chl-") || text.contains("/cdn-cgi/challenge-platform/")
                || text.matches("(just a moment|um momento)(…|\\.{3})?")
                || text.contains("<title>just a moment") || text.contains("<title>um momento")
                || text.contains("checking your browser") || text.contains("verify you are human")
                || text.contains("verifying you are human")
                || text.contains("performing security verification")
                || text.contains("executando verificação de segurança")
                || text.contains("enable javascript and cookies to continue");
    }

    interface Transport {
        Object get(String url) throws Exception;
    }

    static final class VerificationRequired extends IOException {
        VerificationRequired() {
            super("HabboDex verification required");
        }
    }

    static long responseTimeoutMs(String url) {
        return FURNI_URL.equals(url) ? 3_500L : 10_000L;
    }

    static boolean check(String nicknameUrl, Transport transport, BooleanSupplier canTryNickname)
            throws InterruptedException {
        try {
            Object item = transport.get(FURNI_URL);
            if (item instanceof JSONObject && ClothingDetails.valid((JSONObject) item, FURNI_CODE)) return true;
        } catch (InterruptedException cancelled) {
            throw cancelled;
        } catch (VerificationRequired challenge) {
            return false;
        } catch (Exception unavailable) {
            AppDiagnostics.failure("availability_furni", unavailable);
        }

        if (!canTryNickname.getAsBoolean()) return false;
        try {
            return HabbodexProfilePage.isSuggestionResponse(transport.get(nicknameUrl));
        } catch (InterruptedException cancelled) {
            throw cancelled;
        } catch (Exception unavailable) {
            AppDiagnostics.failure("availability_suggestions", unavailable);
            return false;
        }
    }
}
