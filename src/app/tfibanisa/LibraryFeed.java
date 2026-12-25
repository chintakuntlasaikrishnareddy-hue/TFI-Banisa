package app.tfibanisa;

import java.net.*;
import java.util.*;
import org.json.*;

/** Metadata sources do not imply that a playable file exists. */
final class LibraryFeed {
    static final String CIN="https://v3-cinemeta.strem.io/manifest.json";
    static final String KIT="https://anime-kitsu.strem.fun/manifest.json";
    static final String IA="https://archive.org";
    static final String[] labels={"Latest movies","Series","Anime","Anime films","Cartoons","Animated movies","Year","Languages","Archive films","Classic cartoons","Silent cinema","Apple TV","More OTT picks"};
    static String query(String s)throws Exception{return URLEncoder.encode(s,"UTF-8");}
    static String archive(String collection,int page)throws Exception{
        return archive(collection,page,"");
    }
    static String archive(String collection,int page,String term)throws Exception{
        if(!Arrays.asList("feature_films","classic_cartoons","silent_films","all").contains(collection))throw new IllegalArgumentException();
        if(collection.equals("all"))collection="(feature_films OR classic_cartoons OR silent_films)";
        String q="mediatype:movies AND collection:"+collection+" AND licenseurl:(*publicdomain*) AND format:\"MPEG4\"";
        if(!term.isEmpty()){
            String title=Scout.clean(term);
            if(title.isEmpty()||title.length()>150)throw new IllegalArgumentException();
            q+=" AND title:\""+title+"\"";
        }
        return IA+"/advancedsearch.php?q="+query(q)+"&fl%5B%5D=identifier%2Ctitle%2Cyear&rows=40&page="+page+"&output=json";
    }
    static List<JSONObject> entries(JSONObject data)throws Exception{
        JSONArray docs=data.getJSONObject("response").getJSONArray("docs");
        List<JSONObject> rows=new ArrayList<>();
        for(int i=0;i<docs.length();i++){
            JSONObject x=docs.getJSONObject(i);String id=x.optString("identifier");
            if(!id.matches("[A-Za-z0-9_.-]{1,150}")||id.equals(".")||id.equals(".."))continue;
            rows.add(new JSONObject().put("id",id).put("name",x.optString("title",id))
                .put("releaseInfo",x.optString("year")).put("poster",IA+"/services/img/"+id));
        }
        return rows;
    }
    static boolean sameMovie(JSONObject entry,String title,int year){
        String clean=Scout.clean(title);
        String candidate=Scout.clean(entry.optString("name"));
        return year>0&&!clean.isEmpty()&&(clean.equals(candidate)||(clean+" "+year).equals(candidate))
            &&Integer.toString(year).equals(entry.optString("releaseInfo"));
    }
    static List<JSONObject> lookup(String title,int year)throws Exception{
        List<JSONObject> results=new ArrayList<>();
        int requests=0,errors=0;
        for(JSONObject entry:entries(Protocol.fetch(archive("all",1,title)))){
            if(!sameMovie(entry,title,year))continue;
            if(requests>=3||Thread.currentThread().isInterrupted())break;
            requests++;
            String id=entry.getString("id");
            try{
                String url=file(Protocol.fetch(IA+"/metadata/"+id),id);
                if(!url.isEmpty())results.add(new JSONObject().put("url",url).put("name","Public domain · MP4"));
            }catch(Exception e){errors++;}
        }
        if(errors>0&&results.isEmpty())throw new java.io.IOException("Archive metadata unavailable");
        return results;
    }
    static String file(JSONObject result,String id)throws Exception{
        JSONObject meta=result.getJSONObject("metadata");
        String license=meta.optString("licenseurl","");
        if(!meta.getString("identifier").equals(id)||!license.matches("https?://(www[.])?creativecommons[.]org/(licenses/publicdomain|publicdomain/(mark|zero)/1[.]0)/?"))return "";
        JSONArray files=result.getJSONArray("files");String best="";double seconds=0;
        for(int i=0;i<files.length();i++){
            JSONObject obj=files.getJSONObject(i);
            String name=obj.optString("name");
            if(!name.toLowerCase(Locale.ROOT).endsWith(".mp4")||name.contains("/")||name.contains("\\")||obj.optBoolean("private"))continue;
            double length=obj.optDouble("length",0);
            if(best.isEmpty()||length>seconds){best=name;seconds=length;}
        }
        return best.isEmpty()?"":IA+"/download/"+Protocol.part(id)+"/"+Protocol.part(best);
    }
    static String url(String provider,String type,String catalog,String extra,int offset)throws Exception{
        String tail=extra+(offset==0?"":(extra.isEmpty()?"":"&")+"skip="+offset);
        return Protocol.base(provider)+"/catalog/"+Protocol.part(type)+"/"+Protocol.part(catalog)+(tail.isEmpty()?"":"/"+tail)+".json";
    }
}
