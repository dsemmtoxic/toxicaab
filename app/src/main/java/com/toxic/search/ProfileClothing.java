package com.toxic.search;

import org.json.*;
import java.util.*;

/** The provider supplies both ownership and usage. Local metadata only helps display a piece. */
final class ProfileClothing {
    static final int LIMIT = 12;
    final List<JSONObject> items = new ArrayList<>();
    final int total, next;

    static String url(String encodedId, boolean worn, int page) {
        if (encodedId.isEmpty() || page < 1) throw new IllegalArgumentException();
        String base = HabbodexProfilePage.BASE_URL + "/" + encodedId;
        return base + (worn ? "/most-worn-clothing" : "/owned-clothing?page=" + page
                + "&limit=" + LIMIT + "&category=all&groupByCategory=false");
    }

    static boolean retryable(Exception error) {
        if(error instanceof JsonHttpClient.HttpFailure){
            int status=((JsonHttpClient.HttpFailure)error).status;
            return status==0 || status==408 || status>=500;
        }
        return error instanceof java.util.concurrent.TimeoutException
                || error instanceof java.net.SocketTimeoutException
                || error instanceof java.net.SocketException || error instanceof JSONException;
    }

    ProfileClothing(Object raw, boolean worn, int page, JSONObject catalog) throws JSONException {
        HabbodexProfilePage data = HabbodexProfilePage.decode(raw, page, LIMIT);
        Set<String> seen = new HashSet<>();
        for (JSONObject group : data.items) {
            JSONArray nested = group.optJSONArray("items");
            // Most-worn responses repeat the representative item inside the group.
            if (worn && !ClothingDetails.code(group).isEmpty()) {
                JSONObject representative = group;
                for (int i=0; nested!=null && i<nested.length(); i++) {
                    JSONObject candidate = nested.optJSONObject(i);
                    if (ClothingDetails.code(group).equals(ClothingDetails.code(candidate))) {
                        representative = candidate;
                        break;
                    }
                }
                add(representative,group,catalog,seen);
            } else if (nested!=null && nested.length()>0) {
                for(int i=0;i<nested.length();i++) add(nested.optJSONObject(i),group,catalog,seen);
            } else add(group,group,catalog,seen);
        }
        if (items.isEmpty() && (!data.items.isEmpty() || (page==1 && data.total>0)))
            throw new JSONException("Missing clothing records");
        total = worn ? items.size() : data.total;
        next = worn ? 0 : data.nextPage;
    }

    private void add(JSONObject piece, JSONObject group, JSONObject catalog, Set<String> seen) {
        if(piece==null)return;
        try { addItem(piece,group,catalog,seen); }
        catch(JSONException | RuntimeException malformed){ AppDiagnostics.failure("clothing_item",malformed); }
    }

    private void addItem(JSONObject piece, JSONObject group, JSONObject catalog, Set<String> seen) throws JSONException {
        String code = ClothingDetails.code(piece);
        if(code.isEmpty() || seen.contains(code)) return;
        JSONObject entry = new JSONObject(piece.toString());
        JSONObject local = catalog==null?null:catalog.optJSONObject(code);
        if (local!=null) {
            for (String key : new String[]{"revision","parts"})
                if(entry.isNull(key) && local.has(key)) entry.put(key,local.get(key));
        }
        if(entry.optJSONObject("localeNames")==null) {
            JSONObject names=group.optJSONObject("localeNames");
            if(names==null && local!=null) names=local.optJSONObject("localeNames");
            entry.put("localeNames",names==null?new JSONObject():names);
        }
        if(group.optLong("wornCount",-1)>=0) entry.put("wornCount",group.optLong("wornCount"));
        seen.add(code);
        items.add(entry);
    }
}
