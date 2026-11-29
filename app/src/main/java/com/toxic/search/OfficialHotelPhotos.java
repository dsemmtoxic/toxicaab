package com.toxic.search;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** The public hotel feed returns a snapshot, with no remote page cursor. */
final class OfficialHotelPhotos {
    static final String PATH = "/extradata/public/photos";

    private final ArrayList<JSONObject> items;
    private int offset;

    private OfficialHotelPhotos(ArrayList<JSONObject> items) {
        this.items = items;
    }

    static OfficialHotelPhotos decode(Object payload, Predicate<JSONObject> include) throws JSONException {
        if (!(payload instanceof JSONArray)) throw new JSONException("Expected public hotel photos");
        JSONArray records = (JSONArray) payload;
        Map<String, JSONObject> photos = new LinkedHashMap<>();
        for (int i = 0; i < records.length(); i++) {
            JSONObject photo = records.optJSONObject(i);
            if (photo == null || !"PHOTO".equalsIgnoreCase(photo.optString("type", "PHOTO"))) continue;
            String key = photo.optString("id", "").trim();
            if (!key.isEmpty() && include.test(photo)) photos.putIfAbsent(key, photo);
        }
        return new OfficialHotelPhotos(new ArrayList<>(photos.values()));
    }

    List<JSONObject> nextBatch(int limit) {
        int end = Math.min(offset + limit, items.size());
        List<JSONObject> batch = items.subList(offset, end);
        offset = end;
        return batch;
    }

    boolean hasMore() { return offset < items.size(); }
}
