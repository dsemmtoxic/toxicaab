package com.toxic.search;

import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class ProfileClothingTest {
    @Test public void formerGroupsReadPaginationAndDate() throws Exception {
        String url=HabbodexProfilePage.BASE_URL+"/hhbr-1/previous-groups?page=1&limit=6";
        assertTrue(HabbodexProfilePage.isResourceUrl(url));
        JSONObject sample=new JSONObject().put("total",325).put("next",new JSONObject().put("page",2))
            .put("result",new JSONArray().put(new JSONObject().put("name","Grupo").put("leftAt","2026-08-26T04:27:15.83745Z")));
        HabbodexProfilePage page=HabbodexProfilePage.decode(sample,1,6);
        assertEquals(325,page.total);
        assertEquals(2,page.nextPage);
        assertTrue(page.items.get(0).has("leftAt"));
    }
    private JSONObject piece(String code) throws Exception {
        return new JSONObject().put("code",code).put("localeNames",new JSONObject().put("br","Peça"));
    }
    @Test public void actualRoutes(){
        String prefix=HabbodexProfilePage.BASE_URL+"/hhbr-1/";
        assertEquals(prefix+"most-worn-clothing",ProfileClothing.url("hhbr-1",true,1));
        assertEquals(prefix+"owned-clothing?page=2&limit=12&category=all&groupByCategory=false",ProfileClothing.url("hhbr-1",false,2));
    }
    @Test public void repeatedWornItemIsNotAddedTwice() throws Exception {
        String code="clothing_r20_inuit";
        JSONObject group=piece(code).put("wornCount",22)
            .put("items",new JSONArray().put(piece(code).put("wornCount",22)));
        ProfileClothing list=new ProfileClothing(new JSONArray().put(group).put(piece("clothing_nftledhorns").put("wornCount",10)),true,1,new JSONObject());
        assertEquals(2,list.items.size());
        assertEquals(22,list.items.get(0).getInt("wornCount"));
        assertEquals(10,list.items.get(1).getInt("wornCount"));
        assertEquals(0,list.next);
    }
    @Test public void ownedItemsUseServerNamesAndLocalRevision() throws Exception {
        String code="clothing_r26_goldwatch";
        JSONArray nested=new JSONArray().put(piece(code)).put(piece("clothing_tattoobody2"));
        JSONObject data=new JSONObject().put("total",63).put("next",new JSONObject().put("page",2))
            .put("result",new JSONArray().put(new JSONObject().put("items",nested)));
        JSONObject catalog=new JSONObject().put(code,new JSONObject().put("revision",75362).put("parts","mc-6452-1408"));
        ProfileClothing list=new ProfileClothing(data,false,1,catalog);
        assertEquals(2,list.items.size());
        assertEquals(2,list.next);
        assertEquals(63,list.total);
        assertEquals("Peça",ClothingDetails.name(list.items.get(0),"br"));
        assertTrue(ClothingDetails.catalogueIcon(list.items.get(0)).contains("/75362/"));
        assertEquals("mc-6452-1408",list.items.get(0).getString("parts"));
    }
    @Test public void lastPageStops() throws Exception {
        JSONArray rows=new JSONArray();
        for(int i=0;i<3;i++)rows.put(new JSONObject().put("items",new JSONArray().put(piece("piece_"+i))));
        ProfileClothing page=new ProfileClothing(new JSONObject().put("total",63).put("result",rows),false,6,new JSONObject());
        assertEquals(3,page.items.size());
        assertEquals(0,page.next);
    }
    @Test(expected=JSONException.class) public void malformedPageIsNotAnEmptyWardrobe() throws Exception {
        new ProfileClothing(new JSONObject().put("result",new JSONArray().put(new JSONObject())),false,1,new JSONObject());
    }
}
