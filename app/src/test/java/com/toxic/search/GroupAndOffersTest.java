package com.toxic.search;
import java.util.*;
import org.json.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class GroupAndOffersTest {
    @Test public void ownerWinsOverAdminAndAccountDatesDoNotSort() throws Exception {
        JSONObject owner=new JSONObject().put("uniqueId","owner").put("isAdmin",true);
        JSONObject a=new JSONObject().put("memberSince","2020");
        JSONObject b=new JSONObject().put("memberSince","2008").put("isAdmin",true);
        List<JSONObject> members=Arrays.asList(a,b,owner);
        GroupMetadata.orderMembers(members,new JSONObject().put(GroupMetadata.OWNER_MARKER,true),"owner",
            s->{throw new AssertionError("Account date used");});
        assertEquals(Arrays.asList(owner,b,a),members);
        assertEquals(GroupMetadata.OWNER,GroupMetadata.role(owner));
        assertEquals(GroupMetadata.ADMIN,GroupMetadata.role(b));
    }
    @Test public void chronologicalWithExplicitOwner() throws Exception {
        JSONObject a=new JSONObject().put("joinedAt","300");
        JSONObject b=new JSONObject().put("joinedAt","200");
        JSONObject c=new JSONObject().put("name","Creator");
        List<JSONObject> members=Arrays.asList(a,b,c);
        GroupMetadata.orderMembers(members,new JSONObject().put("ownerName","creator"),"other",s->new Date(Long.parseLong(s)));
        assertEquals(Arrays.asList(c,b,a),members);
    }
    @Test public void currencyAlternatives() throws Exception {
        JSONObject empty=new JSONObject().put("silver",0).put("nftTokens",0);
        JSONObject silver=new JSONObject().put("silver",525).put("credits",0);
        JSONObject gem=new JSONObject().put("nftTokens",400);
        assertNull(ClothingDetails.firstOffer(new JSONArray().put(empty)));
        assertSame(silver,ClothingDetails.firstOffer(new JSONArray().put(empty).put(silver).put(gem)));
        assertSame(gem,ClothingDetails.firstOffer(new JSONArray().put(gem).put(silver)));
        assertFalse(ClothingDetails.positive(silver,"credits"));
        assertTrue(ClothingDetails.legacyEmerald(new JSONObject().put("foundAt","2023-08-14T18:21:19.544Z")));
        assertFalse(ClothingDetails.legacyEmerald(new JSONObject().put("foundAt","2026-06-17T11:28:00Z")));
        assertFalse(ClothingDetails.legacyEmerald(new JSONObject()));
    }
    @Test public void bootRequiresCorrectItem() throws Exception {
        String url=HabbodexAvailability.FURNI_URL;
        String body=new JSONObject().put("code","clothing_nftyummy").put("localeNames",new JSONObject()).toString();
        assertTrue(HabbodexAvailability.isBootItem(url,body));
        assertFalse(HabbodexAvailability.isBootItem(url,"<title>Just a moment</title>"));
        assertFalse(HabbodexAvailability.isBootItem(url,"{"));
        assertFalse(HabbodexAvailability.isBootItem(url,body.replace("yummy","other")));
        assertFalse(HabbodexAvailability.isBootItem(url+"x",body));
    }
}
