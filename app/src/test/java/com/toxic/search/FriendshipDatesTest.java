package com.toxic.search;

import org.json.JSONObject;
import org.json.JSONArray;
import org.junit.Test;
import java.util.ArrayList;
import static org.junit.Assert.*;

public class FriendshipDatesTest {
    private final FriendshipDates dates = new FriendshipDates(row -> row.optString("uniqueId"));

    private JSONObject user(String id, String name, boolean online) throws Exception {
        return new JSONObject().put("uniqueId",id).put("name",name).put("online",online);
    }

    @Test public void dateOnlyMergePreservesCurrentStatusAndOriginalSnapshot() throws Exception {
        JSONObject friend = user("hhbr-a","Current",true).put("profileVisible",false);
        PresenceRepository.FriendsSnapshot fresh = new PresenceRepository.FriendsSnapshot(
                new JSONArray().put(friend).put(user("hhbr-b","Offline",false)));
        ArrayList<JSONObject> dex = new ArrayList<>();
        dex.add(user("hhbr-a","OldNick",false).put("friendSince","123"));
        dex.add(user("hhbr-b","Offline",true).put("creationTime","456"));
        dates.include(dex);
        ArrayList<JSONObject> online = fresh.onlineMembers("curr");
        assertEquals(0,dates.apply(online,Long::valueOf));
        assertEquals(1,online.size());
        assertEquals("123",online.get(0).getString("creationTime"));
        assertEquals("Current",online.get(0).getString("name"));
        assertTrue(online.get(0).getBoolean("online"));
        assertFalse(friend.has("creationTime"));
    }

    @Test public void mergesPagesNewestFirstAndNeverTransfersDatesAcrossDifferentIds() throws Exception {
        ArrayList<JSONObject> online = new ArrayList<>(), first = new ArrayList<>(), extra = new ArrayList<>();
        online.add(user("hhbr-a","SameNick",true));
        first.add(user("hhbr-other","SameNick",false).put("creationTime","999"));
        for(int i=1;i<=12;i++){
            online.add(user("hhbr-"+i,"Friend"+i,true));
            (i<=10?first:extra).add(user("hhbr-"+i,"Friend"+i,false).put("addedAt",String.valueOf(i)));
        }
        dates.include(first);
        dates.include(extra);
        assertEquals(1,dates.apply(online,Long::valueOf));
        assertEquals("12",online.get(0).getString("creationTime"));
        assertEquals("2",online.get(10).getString("creationTime"));
        assertFalse(online.get(12).has("creationTime"));
    }

    @Test public void missingDatesDoNotHideOnlineFriends() throws Exception {
        ArrayList<JSONObject> online = new ArrayList<>();
        online.add(user("hhbr-example","Example",true));
        dates.include(null);
        assertEquals(1,dates.apply(online,Long::valueOf));
        assertTrue(online.get(0).getBoolean("online"));
    }
}
