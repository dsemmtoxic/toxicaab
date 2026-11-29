package com.toxic.search;

import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;

final class OfficialProfileFilters {
    static ArrayList<JSONObject> friends(ArrayList<JSONObject> records, String query, boolean onlineOnly) {
        String term = query.toLowerCase(Locale.ROOT);
        ArrayList<JSONObject> matches = new ArrayList<>();
        for (JSONObject friend : records) {
            if (contains(friend, "name", term)
                    && (!onlineOnly || PresenceRepository.readState(friend) == PresenceRepository.State.ONLINE)) {
                matches.add(friend);
            }
        }
        return matches;
    }

    static ArrayList<JSONObject> badges(ArrayList<JSONObject> records, String query) {
        String term = query.toLowerCase(Locale.ROOT);
        ArrayList<JSONObject> matches = new ArrayList<>();
        for (JSONObject badge : records) {
            if (contains(badge, "name", term) || contains(badge, "code", term)) matches.add(badge);
        }
        return matches;
    }

    private static boolean contains(JSONObject item, String key, String term) {
        return item != null && item.optString(key, "").toLowerCase(Locale.ROOT).contains(term);
    }
}
