package com.toxic.search;

import org.json.*;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.*;

public class ClothingDetailsTest {
    private JSONObject data() throws Exception {
        return new JSONObject().put("code","clothing_r20_inuit")
            .put("localeNames",new JSONObject().put("br","Visual Inuit").put("us","Inuit Outfit"))
            .put("localeDescriptions",new JSONObject().put("br","clothing_r20_inuit desc").put("us","A warm outfit"))
            .put("line",new JSONObject().put("localeNames",new JSONObject().put("br","Natal 2020")))
            .put("badgeInfo",new JSONObject().put("hotelInfo",new JSONObject()
                .put("br",new JSONObject().put("ownerCount",1194).put("trackedOwnerCount",745))
                .put("us",new JSONObject().put("ownerCount",1385))))
            .put("prices",new JSONArray().put(new JSONObject().put("credits",35).put("diamonds",35)));
    }
    @Test public void iconAndFullImageAreDifferentAndUseTheCatalogueCode() throws Exception {
        JSONObject item=new JSONObject().put("_habboDexDetails",data());
        assertEquals("https://habbodex.com/images/furni/clothing_r20_inuit/clothing_r20_inuit_icon.png",ClothingDetails.image(item,true));
        assertEquals("https://habbodex.com/images/furni/clothing_r20_inuit/clothing_r20_inuit.png",ClothingDetails.image(item,false));
        assertEquals("",ClothingDetails.image(new JSONObject().put("rarityIconCode","7alj14m"),true));
    }
    @Test public void namesAndCollectionsFollowTheSelectedHotel() throws Exception {
        JSONObject item=data();
        assertEquals("Visual Inuit",ClothingDetails.name(item,"br"));
        assertEquals("Inuit Outfit",ClothingDetails.name(item,"com"));
        assertEquals("Natal 2020",ClothingDetails.collection(item,"br"));
    }
    @Test public void catalogueIconUsesTheItemCodeAndRevision() throws Exception {
        JSONObject item = data().put("code", "clothing_santaoutfit").put("revision", 61132);
        assertEquals("https://images.habbo.com/dcr/hof_furni/61132/clothing_santaoutfit_icon.png",
                ClothingDetails.catalogueIcon(item));
        item.remove("revision");
        assertEquals("", ClothingDetails.catalogueIcon(item));
    }

    @Test public void theCollectionIconUsesLineMetadataWhenPresent() throws Exception {
        JSONObject item = data().put("iconCode", 18);
        item.getJSONObject("line").put("icon", "277");
        assertEquals("https://images.habbo.com/c_images/catalogue/icon_277.png",
                ClothingDetails.collectionIcon(item));
        item.getJSONObject("line").remove("icon");
        assertEquals("https://images.habbo.com/c_images/catalogue/icon_18.png",
                ClothingDetails.collectionIcon(item));
        item.put("iconCode", "../277");
        assertEquals("", ClothingDetails.collectionIcon(item));
    }

    @Test public void theReleaseDateUsesTheItemsCalendarDate() throws Exception {
        JSONObject item = data().put("foundAt", "2022-07-02T21:12:07.467Z");
        item.getJSONObject("line").put("foundAt", "2015-12-05T11:12:07.356Z");
        assertEquals("2022-07-02", ClothingDetails.releaseDate(item));
        item.remove("foundAt");
        assertEquals("", ClothingDetails.releaseDate(item));
    }

    @Test public void countsUseTheSelectedHotelAndKeepTrackedCountsSeparate() throws Exception {
        JSONObject item=data();
        assertEquals(1194,ClothingDetails.ownerCount(item,"br",false));
        assertEquals(745,ClothingDetails.ownerCount(item,"br",true));
        assertEquals(1385,ClothingDetails.ownerCount(item,"com",false));
        assertEquals(-1,ClothingDetails.ownerCount(item,"fr",false));
        item.getJSONObject("badgeInfo").getJSONObject("hotelInfo").getJSONObject("br").put("ownerCount",0);
        assertEquals(0,ClothingDetails.ownerCount(item,"br",false));
    }
    @Test public void placeholderDescriptionsAreHiddenButRealDescriptionsAreKept() throws Exception {
        assertEquals("",ClothingDetails.description(data(),"br"));
        assertEquals("A warm outfit",ClothingDetails.description(data(),"us"));
    }
    @Test public void catalogueErrorsAndMismatchedItemsCannotBecomePrimary() throws Exception {
        JSONObject item=data();
        assertTrue(ClothingDetails.valid(item,"clothing_r20_inuit"));
        assertFalse(ClothingDetails.valid(item,"clothing_other"));
        item.put("ok",false); assertFalse(ClothingDetails.valid(item,"clothing_r20_inuit"));
        assertEquals("",ClothingDetails.code(new JSONObject().put("code","ch-6452")));
        assertEquals("",ClothingDetails.code(new JSONObject().put("code","../../photo")));
    }
    @Test public void eachCurrencyAndOfferIsRetained() throws Exception {
        JSONArray prices=ClothingDetails.prices(data(),"br");
        assertEquals(35,prices.getJSONObject(0).getInt("credits"));
        assertEquals(35,prices.getJSONObject(0).getInt("diamonds"));
    }

    @Test public void outfitResponseSuppliesNamesImagesAndPricesBeforeItemLookups() throws Exception {
        MainActivity app = new MainActivity();
        Method prepare = MainActivity.class.getDeclaredMethod("prepareFigureClothing", JSONObject.class, Map.class);
        prepare.setAccessible(true);
        JSONObject watch = new JSONObject().put("code", "clothing_r26_goldwatch")
                .put("lineCode", "mafia").put("tradeable", true)
                .put("localeNames", new JSONObject().put("br", "Relógio Ouro 24k"))
                .put("prices", new JSONArray().put(new JSONObject().put("credits", 35).put("diamonds", 35)));
        JSONObject result = new JSONObject().put("mc", watch).put("hr", data());
        Map<String, String> parts = new java.util.HashMap<>();
        parts.put("mc", "mc-6452");
        parts.put("hr", "hr-3860");

        List<?> clothes = (List<?>) prepare.invoke(app, result, parts);
        assertEquals(2, clothes.size());
        JSONObject item = (JSONObject) clothes.get(1);
        assertEquals("mc-6452", item.getString("_figureCode"));
        JSONObject primary = ClothingDetails.primary(item);
        assertSame(item, primary);
        assertEquals("Relógio Ouro 24k", ClothingDetails.name(primary, "br"));
        assertTrue(primary.getBoolean("tradeable"));
        assertEquals(35, ClothingDetails.prices(primary, "br").getJSONObject(0).getInt("diamonds"));
        assertTrue(ClothingDetails.image(item, true).endsWith("/clothing_r26_goldwatch_icon.png"));
    }

    @Test public void outfitCacheKeysUsePartTypesInsteadOfColorsAndOrder() throws Exception {
        MainActivity app = new MainActivity();
        Method parts = MainActivity.class.getDeclaredMethod("figureCodesBySlot", String.class);
        Method cacheKey = MainActivity.class.getDeclaredMethod("clothingFigureCacheKey", Map.class, String.class);
        parts.setAccessible(true);
        cacheKey.setAccessible(true);
        Object purple = parts.invoke(app, "hr-3860-40-40.mc-6452-1408");
        Object blue = parts.invoke(app, "mc-6452-110.hr-3860-92");
        Object other = parts.invoke(app, "hr-3860-40-40.mc-6453-1408");
        assertEquals(cacheKey.invoke(app, purple, "br"), cacheKey.invoke(app, blue, "br"));
        assertNotEquals(cacheKey.invoke(app, purple, "br"), cacheKey.invoke(app, other, "br"));
        assertNotEquals(cacheKey.invoke(app, purple, "br"), cacheKey.invoke(app, purple, "com"));
    }
}
