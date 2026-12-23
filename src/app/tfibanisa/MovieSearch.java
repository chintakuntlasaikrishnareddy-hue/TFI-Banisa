package app.tfibanisa;

import org.json.JSONObject;
import java.util.*;

final class MovieSearch {
    static final String ENE="tt37501891";
    static boolean repeat(String text){
        String k=Scout.clean(text).replace(" ","").replace("emaindhi","emaindi");
        return k.matches("(ene|eenagaranikiemaindi)(repeat|2)(2026)?")||k.equals("ఈనగరానికిఏమైందిరిపీట్");
    }
    static String canonical(String term){return repeat(term)?"ENE Repeat":term.trim();}
    static JSONObject offline(String query){
        if(!repeat(query))return null;
        try{return new JSONObject().put("name","ENE Repeat").put("id",ENE)
            .put("type","movie").put("releaseInfo","2026").put("year",2026)
            .put("description","Ee Nagaraniki Emaindi Repeat · Telugu comedy drama. Catalog listing only. Check sources for a matching file or compatible stream.");}
        catch(Exception e){return null;}
    }
    static List<JSONObject> merge(String term,List<JSONObject> remote){
        Map<String,JSONObject> items=new LinkedHashMap<>();
        JSONObject known=offline(term);
        if(known!=null)items.put(ENE,known);
        for(JSONObject item:remote){
            String id=item.optString("id");
            if(!id.isEmpty()&&!item.optString("name").trim().isEmpty()&&!items.containsKey(id))items.put(id,item);
        }
        return new ArrayList<>(items.values());
    }
    static String status(int count,boolean failed){
        if(failed)return count>0?"Offline catalog · Online search unavailable":"Could not connect to the movie catalog. Retry or use your library.";
        return count==0?"No matching movies. Check spelling or use Search all.":"Movies · "+count+" found";
    }
}
