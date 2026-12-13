package com.toxic.search;

import org.json.JSONObject;
import org.junit.Test;
import static org.junit.Assert.*;

public class FavoriteChangesTest {
    private JSONObject base() throws Exception {
        return FavoriteChanges.merge(new JSONObject(),new JSONObject().put("uniqueId","a")
                .put("name","A").put("figureString","old").put("motto","hello").put("online",true));
    }
    @Test public void firstReadExcludesPresence() throws Exception {
        assertFalse(base().has("online"));
        assertEquals(0,base().getInt("changes"));
    }
    @Test public void newIdentityResetsBaseline() throws Exception {
        assertEquals(0,FavoriteChanges.merge(base(),new JSONObject().put("uniqueId","b").put("name","B")).getInt("changes"));
    }
    @Test public void partialDataPreservesFieldsAndUnreadChanges() throws Exception {
        JSONObject next=FavoriteChanges.merge(base(),new JSONObject().put("uniqueId","a").put("name","B"));
        assertEquals(1,next.getInt("changes"));
        assertEquals("hello",next.getString("motto"));
        assertEquals(7,FavoriteChanges.merge(next,new JSONObject().put("uniqueId","a")
                .put("figureString","new").put("motto","")).getInt("changes"));
    }
    @Test public void privateAndUnknownProfilesIgnored() throws Exception {
        assertNull(FavoriteChanges.merge(base(),base().put("profileVisible",false)));
        assertNull(FavoriteChanges.merge(base(),new JSONObject()));
    }
}
