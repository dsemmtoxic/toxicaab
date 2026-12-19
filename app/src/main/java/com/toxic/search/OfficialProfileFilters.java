package com.toxic.search;

import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Locale;

final class OfficialProfileFilters {
    static ArrayList<JSONObject> friends(ArrayList<JSONObject> records, String query, boolean onlineOnly) {
        return friends(records, query, onlineOnly, null);
    }

    static ArrayList<JSONObject> friends(ArrayList<JSONObject> records, String query, boolean onlineOnly,
                                         PresenceRepository.FriendsSnapshot freshPresence) {
        String term = query.toLowerCase(Locale.ROOT);
        ArrayList<JSONObject> matches = new ArrayList<>();
        for (JSONObject friend : records) {
            if (friend != null && PresenceRepository.identity(friend,"name","username","habboName").contains(term) && (!onlineOnly || isOnline(friend, freshPresence))) {
                matches.add(friend);
            }
        }
        return matches;
    }

    private static boolean isOnline(JSONObject record, PresenceRepository.FriendsSnapshot presence) {
        if (presence == null) return PresenceRepository.readState(record) == PresenceRepository.State.ONLINE;
        String id = PresenceRepository.identity(record, "uniqueId", "habboId", "id");
        String name = PresenceRepository.identity(record, "name", "username", "habboName");
        return presence.stateFor(id, name) == PresenceRepository.State.ONLINE;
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
