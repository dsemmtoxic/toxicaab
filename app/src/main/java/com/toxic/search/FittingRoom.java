package com.toxic.search;

import java.util.*;
import org.json.*;

final class FittingRoom {
    static String selectedParts(JSONObject item) {
        JSONArray ids=item.optJSONArray("clothingIds");
        Set<String> allowed=new HashSet<>();
        for(int i=0;ids!=null && i<ids.length();i++){
            String id=ids.optString(i,"");
            if(id.matches("[0-9]+"))allowed.add(id);
        }
        StringBuilder selection=new StringBuilder();
        for(String part:item.optString("parts","").split("[.]")){
            if(!part.matches("[a-z]{2}(-[0-9]+)+"))continue;
            if(!allowed.isEmpty() && !allowed.contains(part.split("-")[1]))continue;
            if(selection.length()>0)selection.append('.');
            selection.append(part);
        }
        return selection.toString();
    }

    static String replace(String figure,String slot,String part){
        StringBuilder out=new StringBuilder();
        boolean changed=false;
        for(String old:(figure==null?"":figure).split("[.]")){
            if(old.trim().isEmpty())continue;
            if(old.startsWith(slot+"-")){
                if(changed || part==null || part.isEmpty())continue;
                changed=true;
                old=part;
            }
            if(out.length()>0)out.append('.');
            out.append(old);
        }
        if(!changed && part!=null && !part.isEmpty()){
            if(out.length()>0)out.append('.');
            out.append(part);
        }
        return out.toString();
    }
}
