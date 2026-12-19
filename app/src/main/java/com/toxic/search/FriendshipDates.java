package com.toxic.search;

import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.function.Function;

/** Enrich a current Habbo selection without changing the membership or its presence snapshot. */
final class FriendshipDates {
    private final HashMap<String,String> byId = new HashMap<>();
    private final HashMap<String,String> byNameWithoutId = new HashMap<>();
    private final Function<JSONObject,String> identifier;

    FriendshipDates(Function<JSONObject,String> identifier) {
        this.identifier = identifier;
    }

    private String id(JSONObject row) {
        return identifier.apply(row).trim().toLowerCase(Locale.ROOT);
    }

    private static String name(JSONObject row) {
        return PresenceRepository.identity(row, "name", "username", "habboName");
    }

    private static String date(JSONObject row) {
        for (String key : new String[]{"creationTime","friendSince","addedAt","friendshipSince",
                "friend_since","createdAt","created_at","date","since"}) {
            String value = row.optString(key, "").trim();
            if (!value.isEmpty() && !"null".equalsIgnoreCase(value)) return value;
        }
        return "";
    }

    void include(ArrayList<JSONObject> records) {
        if (records == null) return;
        for (JSONObject record : records) {
            if (record == null) continue;
            String value = date(record);
            if (value.isEmpty()) continue;
            String key = id(record);
            if (!key.isEmpty()) byId.put(key, value);
            else if (!name(record).isEmpty()) byNameWithoutId.put(name(record), value);
        }
    }

    int apply(ArrayList<JSONObject> online, Function<String,Long> millis) {
        IdentityHashMap<JSONObject,Long> times = new IdentityHashMap<>();
        int missing = 0;
        for (int i = 0; i < online.size(); i++) {
            JSONObject friend = online.get(i);
            String value = byId.get(id(friend));
            if (value == null) value = byNameWithoutId.get(name(friend));
            if (value == null) value = date(friend);
            if (value.isEmpty()) {
                missing++;
                continue;
            }
            try {
                JSONObject card = new JSONObject(friend.toString());
                card.put("creationTime", value);
                online.set(i, card);
                times.put(card, millis.apply(value));
            } catch (JSONException ignored) {
                missing++;
            }
        }
        online.sort((a,b) -> Long.compare(times.getOrDefault(b,0L), times.getOrDefault(a,0L)));
        return missing;
    }
}
