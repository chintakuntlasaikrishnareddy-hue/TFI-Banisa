package app.tfibanisa;

import java.util.*;
import org.json.*;

final class Channels {
    static final String[] names={"Netflix","Prime Video","Apple TV","ETV Win","Sony LIV","Crunchyroll","aha","ZEE5","JioHotstar","Amazon MX Player"};
    static String channel(String term){
        String k=Scout.clean(term).replace(" ","");
        if(k.isEmpty())return "";
        if(k.equals("amazonprime")||k.equals("prime")||k.equals("amazonprimevideo"))return "Prime Video";
        if(k.equals("hotstar")||k.equals("disneyhotstar"))return "JioHotstar";
        if(k.equals("mxplayer"))return "Amazon MX Player";
        for(String name:names)if(Scout.clean(name).replace(" ","").equals(k))return name;
        return "";
    }
    static List<JSONObject> schedule(JSONArray episodes)throws Exception{
        List<JSONObject> result=new ArrayList<>();
        Set<String> seen=new HashSet<>();
        for(int i=0;i<episodes.length();i++){
            JSONObject ep=episodes.optJSONObject(i);
            JSONObject embedded=ep==null?null:ep.optJSONObject("_embedded");
            JSONObject show=embedded==null?null:embedded.optJSONObject("show");
            if(show==null)continue;
            JSONObject station=show.optJSONObject("webChannel");
            if(station==null)continue;
            String source=station.optString("name","");
            String title=show.optString("name","");
            if(source.isEmpty()||title.isEmpty()||!seen.add(source+"|"+title))continue;
            JSONObject ids=show.optJSONObject("externals");
            String id=ids==null?"":ids.optString("imdb","");
            if(!id.matches("tt[0-9]+"))id="";
            result.add(new JSONObject().put("name",title).put("id",id).put("type","series")
                .put("service",source).put("releaseInfo",ep.optString("airdate","")));
        }
        result.sort(Comparator.comparing(a->a.optString("service")));
        return result;
    }
    static boolean supports(JSONObject manifest,String type,String id){
        JSONArray resources=manifest.optJSONArray("resources");
        if(resources==null)return false;
        for(int i=0;i<resources.length();i++){
            JSONObject resource=resources.optJSONObject(i);
            if(!"stream".equals(resource==null?resources.optString(i):resource.optString("name")))continue;
            JSONArray types=resource==null?null:resource.optJSONArray("types");
            JSONArray prefixes=resource==null?null:resource.optJSONArray("idPrefixes");
            if(types==null)types=manifest.optJSONArray("types");
            if(prefixes==null)prefixes=manifest.optJSONArray("idPrefixes");
            boolean ok=types==null||types.length()==0;
            if(!ok)for(int n=0;n<types.length();n++)if(type.equals(types.optString(n)))ok=true;
            if(!ok)continue;
            if(prefixes==null||prefixes.length()==0)return true;
            for(int n=0;n<prefixes.length();n++)if(id.startsWith(prefixes.optString(n)))return true;
        }
        return false;
    }
}
