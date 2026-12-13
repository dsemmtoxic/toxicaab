package com.toxic.search;

import com.google.gson.*;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.*;
import java.util.*;
import org.json.JSONArray;
import org.json.JSONObject;

/** Only one item and the compact current category need to be decoded at once. */
final class WardrobeIndex {
    interface Sink { void save(String type, JSONObject category) throws Exception; }

    static void split(Reader source, Sink sink) throws Exception {
        JsonReader reader=new JsonReader(source);
        reader.beginObject();
        int saved=0;
        while(reader.hasNext()){
            if(!"categories".equals(reader.nextName())) { reader.skipValue(); continue; }
            reader.beginObject();
            while(reader.hasNext()){
                String type=reader.nextName();
                if(!type.matches("[a-z]{2}") || reader.peek()!=JsonToken.BEGIN_OBJECT){reader.skipValue(); continue;}
                reader.beginObject();
                JSONArray items=new JSONArray(), palettes=new JSONArray();
                Map<JsonElement,Integer> colors=new HashMap<>();
                while(reader.hasNext()){
                    if(!"items".equals(reader.nextName()) || reader.peek()!=JsonToken.BEGIN_ARRAY){reader.skipValue(); continue;}
                    reader.beginArray();
                    while(reader.hasNext()){
                        if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();
                        JsonElement entry=JsonParser.parseReader(reader);
                        if(!entry.isJsonObject())continue;
                        JsonObject item=entry.getAsJsonObject();
                        if(!item.has("id") || !item.get("id").isJsonPrimitive())continue;
                        JsonElement palette=item.remove("colors");
                        if(palette!=null && palette.isJsonArray()){
                            Integer index=colors.get(palette);
                            if(index==null){
                                index=palettes.length();
                                if(index>=64)throw new IOException("Excessive palettes");
                                colors.put(palette,index);
                                palettes.put(new JSONArray(palette.toString()));
                            }
                            item.addProperty("_palette",index);
                        }
                        item.remove("parts");
                        item.remove("partTypes");
                        items.put(new JSONObject(item.toString()));
                    }
                    reader.endArray();
                }
                reader.endObject();
                if(items.length()>0){
                    sink.save(type,new JSONObject().put("type",type).put("items",items).put("_palettes",palettes));
                    saved++;
                }
            }
            reader.endObject();
        }
        reader.endObject();
        if(saved==0)throw new IOException("No categories");
    }

    static JSONObject expand(JSONObject data) throws Exception {
        if(data==null)return null;
        JSONArray palettes=data.optJSONArray("_palettes"), items=data.getJSONArray("items");
        if(palettes!=null) for(int i=0;i<items.length();i++){
            JSONObject item=items.getJSONObject(i);
            int key=item.optInt("_palette",-1);
            if(key>=0)item.put("colors",palettes.getJSONArray(key));
        }
        return data;
    }
}
