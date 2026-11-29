package com.toxic.search;

import org.json.JSONObject;
import java.util.Locale;

final class BadgeDetails {
    static final String API = "https://habbodex.com/api/v1/badgeinfo/badge/";

    static JSONObject forHotel(Object payload, String code, String hotel) {
        if (!(payload instanceof JSONObject)) return null;
        JSONObject response = (JSONObject) payload;
        for (int depth = 0; response != null && depth < 4; depth++) {
            if (!response.optBoolean("ok", true) || response.optInt("status", 200) >= 400
                    || !response.isNull("error")) return null;
            JSONObject hotels = response.optJSONObject("hotelInfo");
            if (hotels != null) {
                if (!code.equalsIgnoreCase(response.optString("code", ""))) return null;
                return hotels.optJSONObject(hotel);
            }
            JSONObject nested = response.optJSONObject("data");
            response = nested != null ? nested : response.optJSONObject("result");
        }
        return null;
    }

    static long count(JSONObject source, String... keys) {
        if (source == null) return -1;
        for (String key : keys) {
            long value = source.optLong(key, -1);
            if (value >= 0) return value;
        }
        return -1;
    }

    static double trackedShare(long owners, long tracked) {
        return owners > 0 && tracked >= 0 && tracked <= owners ? tracked / (double) owners : Double.NaN;
    }

    static HabbodexProfilePage.Rarity rarity(JSONObject source) {
        if (source != null) {
            for (String key : new String[]{"rarity", "rarityColor"}) {
                String value = source.optString(key, "").trim().toLowerCase(Locale.ROOT);
                for (HabbodexProfilePage.Rarity rarity : HabbodexProfilePage.Rarity.values()) {
                    if (!value.isEmpty() && (rarity.value.equals(value) || rarity.name().equalsIgnoreCase(value))) {
                        return rarity;
                    }
                }
            }
        }
        return HabbodexProfilePage.Rarity.ANY;
    }
}
