package com.toxic.search;

import org.json.JSONException;
import org.json.JSONObject;

/** Compare only known public fields for the same account. Never store presence. */
final class FavoriteChanges {
    private static final String[] FIELDS={"name","motto","figureString"};
    static JSONObject merge(JSONObject previous, JSONObject user) throws JSONException {
        String id=user.optString("uniqueId","");
        if(user.isNull("uniqueId") || id.isEmpty() || !user.optBoolean("profileVisible",true))return null;
        JSONObject next=id.equals(previous.optString("uniqueId"))?new JSONObject(previous.toString()):
                new JSONObject().put("uniqueId",id);
        int mask=next.optInt("changes");
        for(int i=0;i<FIELDS.length;i++){
            String field=FIELDS[i];
            if(user.isNull(field) || (i!=1 && user.optString(field).isEmpty()))continue;
            String value=user.optString(field);
            if(next.has(field)&&!next.optString(field).equals(value))mask|=1<<i;
            next.put(field,value);
        }
        return next.put("changes",mask);
    }
}
