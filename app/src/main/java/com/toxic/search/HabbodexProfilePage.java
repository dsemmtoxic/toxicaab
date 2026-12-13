package com.toxic.search;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.util.ArrayList;

final class HabbodexProfilePage {
    static final String BASE_URL = "https://habbodex.com/api/v1/habboinfo";
    static final String HOTEL_PHOTOS_BASE_URL = "https://habbodex.com/api/v1/photoinfo/";
    static final int HOTEL_PHOTOS_LIMIT = 10;
    static final int FRIEND_SEARCH_MIN_LENGTH = 3;

    enum Section {
        FRIENDS("friends", 30),
        REMOVED_FRIENDS("previous-friends", 30),
        DELETED_PHOTOS("deleted-photos", 8),
        PREVIOUS_ROOMS("previous-rooms", 9),
        BADGES("badges", 24);

        final String endpoint;
        final int limit;

        Section(String endpoint, int limit) {
            this.endpoint = endpoint;
            this.limit = limit;
        }

        boolean isFriends() {
            return this == FRIENDS || this == REMOVED_FRIENDS;
        }
    }

    enum Rarity {
        ANY("", R.string.profile_badge_rarity_any),
        UNIQUE("gold", R.string.profile_badge_rarity_unique),
        LEGENDARY("ruby", R.string.profile_badge_rarity_legendary),
        MYTHIC("purple", R.string.profile_badge_rarity_mythic),
        EPIC("blue", R.string.profile_badge_rarity_epic),
        RARE("green", R.string.profile_badge_rarity_rare),
        UNCOMMON("orange", R.string.profile_badge_rarity_uncommon),
        COMMON("common", R.string.profile_badge_rarity_common);

        final String value;
        final int label;

        Rarity(String value, int label) {
            this.value = value;
            this.label = label;
        }
    }

    enum Sort {
        LATEST("latest", R.string.profile_badge_sort_latest),
        RAREST("rarityDesc", R.string.profile_badge_sort_rarest),
        MOST_COMMON("rarityAsc", R.string.profile_badge_sort_common);

        final String value;
        final int label;

        Sort(String value, int label) {
            this.value = value;
            this.label = label;
        }
    }

    final ArrayList<JSONObject> items;
    final int number, total, nextPage;

    private HabbodexProfilePage(ArrayList<JSONObject> items, int number, int total, int nextPage) {
        this.items = items;
        this.number = number;
        this.total = total;
        this.nextPage = nextPage;
    }

    static String url(String id, Section section, int page, String term, boolean onlineOnly,
                      boolean hideAchievements, Rarity rarity, Sort sort) {
        if (id == null || id.trim().isEmpty() || page < 1) {
            throw new IllegalArgumentException("Invalid HabboDex profile page");
        }
        StringBuilder url = new StringBuilder(BASE_URL)
                .append('/').append(encode(id.trim())).append('/').append(section.endpoint)
                .append("?page=").append(page).append("&limit=").append(section.limit);
        String search = term == null ? "" : term.trim();
        if (section.isFriends() && !validFriendSearch(search)) {
            throw new IllegalArgumentException("Friend search term is too short");
        }
        if (section == Section.BADGES) {
            url.append("&hideAchievements=").append(hideAchievements);
            if (rarity != Rarity.ANY) url.append("&rarity=").append(rarity.value);
        }
        if (!search.isEmpty() && (section.isFriends() || section == Section.BADGES)) {
            url.append("&search=").append(encode(search));
        }
        if (section == Section.FRIENDS) url.append("&onlineOnly=").append(onlineOnly);
        if (section == Section.BADGES) url.append("&sort=").append(sort.value);
        return url.toString();
    }

    static boolean validFriendSearch(String term) {
        String value = term == null ? "" : term.trim();
        return value.isEmpty() || value.codePointCount(0, value.length()) >= FRIEND_SEARCH_MIN_LENGTH;
    }

    static String hotelPhotosUrl(String hotel, int page) {
        return hotelPhotosUrl(hotel, page, HOTEL_PHOTOS_LIMIT);
    }

    static String hotelPhotosUrl(String hotel, int page, int limit) {
        return HOTEL_PHOTOS_BASE_URL + encode(hotel) + "/photos?page=" + page + "&limit=" + limit;
    }

    static String suggestionsUrl(String name, String hotel) {
        return BASE_URL + "/habbos?name=" + encode(name) + "&includePreviousNames=true&hotel=" + encode(hotel);
    }

    static String userByNameUrl(String name, String hotel) {
        return BASE_URL + "/" + encode(hotel) + "/habbo?name=" + encode(name);
    }

    static boolean isSuggestionResponse(Object payload) {
        if (payload instanceof JSONArray) {
            JSONArray records = (JSONArray) payload;
            for (int i = 0; i < records.length(); i++) {
                JSONObject record = records.optJSONObject(i);
                if (record != null && !hasProviderError(record)
                        && (hasText(record, "name") || hasText(record, "username")
                        || hasText(record, "habboName"))) return true;
            }
            return records.length() == 0;
        }
        if (!(payload instanceof JSONObject)) return false;
        JSONObject response = (JSONObject) payload;
        if (hasProviderError(response)) return false;
        for (String key : new String[]{"habbos", "result", "results", "items", "data", "users", "profiles"}) {
            Object value = response.opt(key);
            if ((value instanceof JSONArray || value instanceof JSONObject) && isSuggestionResponse(value)) return true;
        }
        return response.optInt("total", -1) == 0
                || (hasText(response, "uniqueId") || hasText(response, "id")) && hasText(response, "name");
    }

    private static boolean hasText(JSONObject record, String key) {
        return record.opt(key) instanceof String && !record.optString(key).trim().isEmpty();
    }

    static boolean hasProviderError(JSONObject response) {
        String status = response.optString("status").trim();
        return !response.optBoolean("ok", true) || !response.isNull("error")
                || status.matches("[45][0-9]{2}(?:\\s.*)?");
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value, "UTF-8");
        } catch (UnsupportedEncodingException impossible) {
            throw new AssertionError(impossible);
        }
    }

    static boolean isResourceUrl(String url) {
        if (url != null && url.startsWith(HOTEL_PHOTOS_BASE_URL)) return true;
        if (url == null || !url.startsWith(BASE_URL + "/")) return false;
        int endpointStart = url.indexOf('/', BASE_URL.length() + 1);
        if (endpointStart <= BASE_URL.length() + 1) return false;
        int queryStart = url.indexOf('?', endpointStart);
        String endpoint = url.substring(endpointStart + 1, queryStart < 0 ? url.length() : queryStart);
        if ("previous-groups".equals(endpoint) || "owned-clothing".equals(endpoint) || "most-worn-clothing".equals(endpoint)) return true;
        for (Section section : Section.values()) if (endpoint.equals(section.endpoint)) return true;
        return false;
    }

    static boolean emptySuccess(String url, int status, String body) {
        return isResourceUrl(url) && status >= 200 && status < 300
                && (status == 204 || body.isEmpty() || "null".equals(body));
    }

    static JSONObject emptyBody() throws JSONException {
        return new JSONObject().put("result", new JSONArray()).put("total", 0);
    }

    static HabbodexProfilePage decode(Object response, int number, int limit) throws JSONException {
        JSONObject metadata = null;
        Object payload = response;
        for (int depth = 0; depth < 4 && payload instanceof JSONObject; depth++) {
            JSONObject object = (JSONObject) payload;
            if (hasProviderError(object)) {
                throw new JSONException("HabboDex returned an error");
            }
            if (object.has("total") || object.has("next") || metadata == null) metadata = object;
            Object result = object.opt("result");
            if (result instanceof JSONObject) {
                payload = result;
            } else if (!object.has("result") && !object.isNull("data")) {
                payload = object.opt("data");
            } else if (result instanceof JSONArray || (object.isNull("result")
                    && metadata.optInt("total", -1) == 0)) {
                return readItems((result instanceof JSONArray) ? (JSONArray) result : new JSONArray(),
                        metadata, number, limit);
            } else {
                break;
            }
        }
        if (payload instanceof JSONArray) return readItems((JSONArray) payload, metadata, number, limit);
        throw new JSONException("Expected a HabboDex collection");
    }

    private static HabbodexProfilePage readItems(JSONArray records, JSONObject metadata, int number, int limit)
            throws JSONException {
        ArrayList<JSONObject> items = new ArrayList<>();
        for (int i = 0; i < records.length(); i++) {
            JSONObject record = records.optJSONObject(i);
            if (record != null) items.add(record);
        }
        if (records.length() > 0 && items.isEmpty()) throw new JSONException("Invalid HabboDex records");

        int total = metadata == null ? -1 : metadata.optInt("total", -1);
        JSONObject next = metadata == null ? null : metadata.optJSONObject("next");
        int nextPage = next == null ? 0 : next.optInt("page");
        if (metadata != null && !metadata.has("next") && !items.isEmpty() && (long) number * limit < total) {
            nextPage = number + 1;
        }
        return new HabbodexProfilePage(items, number, total, total != 0 && nextPage > number ? nextPage : 0);
    }
}
