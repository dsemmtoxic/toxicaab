package com.toxic.search;

import java.util.List;
import org.json.JSONObject;

/** Use the same page boundaries as the unfiltered friends list. */
final class OnlineFriendPage {
    final int page, pages, start, end;

    OnlineFriendPage(int total, int selected, int limit) {
        pages = Math.max(1, (total + limit - 1) / limit);
        page = Math.min(pages, Math.max(1, selected));
        start = (page - 1) * limit;
        end = Math.min(total, start + limit);
    }

    // Only fields used by visible cards matter. Ignore timestamps of the HTTP requests.
    String signature(List<JSONObject> friends, String search) {
        StringBuilder key = new StringBuilder().append(page).append('/').append(friends.size())
                .append(':').append(search.length()).append(':').append(search);
        for (int i = start; i < end; i++) {
            JSONObject friend = friends.get(i);
            for (String field : FIELDS) {
                String value = friend.optString(field, "");
                key.append('|').append(value.length()).append(':').append(value);
            }
        }
        return key.toString();
    }

    private static final String[] FIELDS = {"uniqueId","id","habboId","name","username","habboName",
            "figureString","figure","look","habboFigure","avatarFigureString","motto","profileVisible",
            "creationTime","friendSince","addedAt","createdAt","date"};
}
