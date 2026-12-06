package com.toxic.search;

import java.util.function.BooleanSupplier;
import org.json.JSONObject;

final class HabbodexAvailability {
    private static final String FURNI_CODE = "clothing_nftyummy";
    private static final String FURNI_URL = ClothingDetails.API + FURNI_CODE;

    interface Transport {
        Object get(String url) throws Exception;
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
