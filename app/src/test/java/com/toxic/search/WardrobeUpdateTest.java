package com.toxic.search;

import org.junit.Test;
import org.json.*;
import java.io.*;
import java.util.*;
import static org.junit.Assert.*;

public class WardrobeUpdateTest {
    @Test public void successiveTrialsKeepOtherSlots() throws Exception {
        JSONObject piece=new JSONObject().put("clothingIds",new JSONArray().put(123))
                .put("parts","hd-180-1.ch-123-20.lg-4-1");
        String part=FittingRoom.selectedParts(piece);
        assertEquals("ch-123-20",part);
        String look=FittingRoom.replace("hd-55-7.lg-1-6.ch-21-8","ch",part);
        assertEquals("hd-55-7.lg-1-6.ch-123-20.ha-6",FittingRoom.replace(look,"ha","ha-6"));
        assertEquals("hd-55-7.lg-1-6",FittingRoom.replace(look,"ch",""));
    }
    @Test public void shareOnlyEqualPalettes() throws Exception {
        String json="{\"categories\":{\"hd\":{\"items\":[{\"id\":1,\"colors\":[{\"id\":5}]},{\"id\":2,\"colors\":[{\"id\":5}]},{\"id\":3,\"colors\":[]}]}}}";
        List<JSONObject> pages=new ArrayList<>();
        WardrobeIndex.split(new StringReader(json),(type,data)->pages.add(data));
        assertEquals(1,pages.size());
        assertEquals(2,pages.get(0).getJSONArray("_palettes").length());
        JSONArray items=WardrobeIndex.expand(pages.get(0)).getJSONArray("items");
        assertSame(items.getJSONObject(0).getJSONArray("colors"),items.getJSONObject(1).getJSONArray("colors"));
        assertEquals(0,items.getJSONObject(2).getJSONArray("colors").length());
    }
    @Test public void retryTransientOnly(){
        assertTrue(ProfileClothing.retryable(new JsonHttpClient.HttpFailure(503)));
        assertTrue(ProfileClothing.retryable(new java.util.concurrent.TimeoutException()));
        assertFalse(ProfileClothing.retryable(new JsonHttpClient.HttpFailure(429)));
        assertFalse(ProfileClothing.retryable(new HabbodexAvailability.VerificationRequired()));
    }
    @Test public void malformedItemDoesNotBreakPage() throws Exception {
        JSONArray pieces=new JSONArray().put(JSONObject.NULL).put("bad").put(new JSONObject().put("code","clothing_cathead"));
        JSONObject json=new JSONObject().put("total",320).put("next",new JSONObject().put("page",12))
            .put("result",new JSONArray().put(new JSONObject().put("items",pieces)));
        ProfileClothing page=new ProfileClothing(json,false,11,null);
        assertEquals(1,page.items.size());
        assertEquals(12,page.next);
    }
}
