package com.toxic.search;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ProfileMottoHistoryTest {
    @Test public void blankPagesAdvanceTheCursorWithoutAddingSlides() throws Exception {
        MainActivity activity = new MainActivity();
        ProfileResult profile = new ProfileResult();
        JSONObject first = new JSONObject().put("result", new JSONArray()
                .put(new JSONObject().put("motto", "Missão real"))
                .put(new JSONObject().put("motto", "  "))).put("total", 5)
                .put("next", new JSONObject().put("page", 2));
        apply(activity, profile, first, 1);
        assertEquals(1, profile.previousMottos.size());
        assertEquals(2, profile.mottosNextPage);

        JSONObject blankOnly = new JSONObject().put("result", new JSONArray()
                .put(new JSONObject().put("text", "\u00a0\u200b"))
                .put(new JSONObject().put("text", JSONObject.NULL))).put("total", 5)
                .put("next", new JSONObject().put("page", 3));
        apply(activity, profile, blankOnly, 2);
        assertEquals(1, profile.previousMottos.size());
        assertTrue(profile.mottosHasMore);
        assertEquals(3, profile.mottosNextPage);

        JSONObject last = new JSONObject().put("result", new JSONArray()
                .put(new JSONObject().put("mission", "Outra missão"))).put("total", 5);
        apply(activity, profile, last, 3);
        assertEquals(2, profile.previousMottos.size());
        assertEquals(0, profile.mottosNextPage);
        assertFalse(profile.mottosHasMore);
    }

    private void apply(MainActivity activity, ProfileResult profile, JSONObject response, int pageNumber) throws Exception {
        Method decode = MainActivity.class.getDeclaredMethod("decodePageResult", JSONObject.class, String.class, int.class, int.class);
        decode.setAccessible(true);
        Object page = decode.invoke(activity, response, "previousMottos", pageNumber, 2);
        Method apply = MainActivity.class.getDeclaredMethod("applyMottoPage", ProfileResult.class, page.getClass());
        apply.setAccessible(true);
        apply.invoke(activity, profile, page);
    }
}
