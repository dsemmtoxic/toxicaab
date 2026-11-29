package com.toxic.search;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OfficialHotelPhotosTest {
    @Test public void publicFeedCanBeRenderedWithItsOriginalMetadata() throws Exception {
        JSONObject photo = new JSONObject()
                .put("id", "photo-one").put("type", "PHOTO").put("room_id", 153021768)
                .put("creator_id", 11358169).put("creator_uniqueId", "hhbr-author")
                .put("creator_name", "Autora").put("time", 1795732195758L)
                .put("previewUrl", "//habbo-stories-content.s3.amazonaws.com/servercamera/purchased/hhbr/photo.png")
                .put("likes", new JSONArray().put("Outro usuário"));
        OfficialHotelPhotos feed = OfficialHotelPhotos.decode(new JSONArray().put(photo), item -> true);
        JSONObject card = feed.nextBatch(HabbodexProfilePage.HOTEL_PHOTOS_LIMIT).get(0);
        MainActivity app = new MainActivity();

        assertEquals("Autora", readCardField(app, "getPhotoAuthorName", card));
        assertEquals("hhbr-author", readCardField(app, "getPhotoAuthorId", card));
        assertEquals(1, readCardField(app, "getPhotoLikesCount", card));
        assertEquals("https:" + photo.getString("previewUrl"), readCardField(app, "getPhotoUrl", card));
        assertFalse(feed.hasMore());
    }

    @Test public void nextBatchContinuesThroughTheSameSnapshotWithoutDuplicates() throws Exception {
        int pageSize = HabbodexProfilePage.HOTEL_PHOTOS_LIMIT;
        JSONArray payload = new JSONArray();
        for (int i = 0; i < 24; i++) payload.put(new JSONObject().put("id", "photo-" + i));
        payload.put(new JSONObject().put("id", "photo-2"));
        payload.put(new JSONObject().put("id", "other").put("type", "VIDEO"));
        OfficialHotelPhotos feed = OfficialHotelPhotos.decode(payload, item -> !"photo-0".equals(item.optString("id")));

        List<JSONObject> first = feed.nextBatch(pageSize);
        assertEquals(pageSize, first.size());
        assertEquals("photo-1", first.get(0).getString("id"));
        assertTrue(feed.hasMore());

        List<JSONObject> second = feed.nextBatch(pageSize);
        assertEquals(pageSize, second.size());
        assertEquals("photo-11", second.get(0).getString("id"));
        assertTrue(feed.hasMore());

        List<JSONObject> last = feed.nextBatch(pageSize);
        assertEquals(3, last.size());
        assertEquals("photo-23", last.get(2).getString("id"));
        assertFalse(feed.hasMore());
    }

    @Test(expected = JSONException.class) public void invalidResponseIsARequestFailure() throws Exception {
        OfficialHotelPhotos.decode(new JSONObject().put("status", 503), item -> true);
    }

    private Object readCardField(MainActivity app, String methodName, JSONObject photo) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(methodName, JSONObject.class);
        method.setAccessible(true);
        return method.invoke(app, photo);
    }
}
