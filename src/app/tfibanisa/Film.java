package app.tfibanisa;

import org.json.*;
import java.util.*;

final class Film {
    final String title,tags,url,sub;
    final int year;
    Film(String name,String info,int date,String link,String subtitle){
        title=name; tags=info; year=date; url=link; sub=subtitle;
    }
    String id(){return title+"|"+year+"|"+url;}
    String artwork="", genre="", duration="";
    static Film feature(String title,int year,String tags,String genre,String duration,String art,String url){
        Film film=new Film(title,tags,year,url,"");
        film.artwork=art;film.genre=genre;film.duration=duration;
        return film;
    }
    static List<Film> collection(){
        List<Film> list=new ArrayList<>();
        list.add(feature("Spring",2019,"adventure fantasy magic","Fantasy","7m","spring.webp",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/a/a5/Spring_-_Blender_Open_Movie.webm/Spring_-_Blender_Open_Movie.webm.480p.vp9.webm"));
        list.add(feature("Charge",2022,"action sci-fi","Sci-Fi","4m","charge.webp",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/7/7a/Charge_-_Blender_Open_Movie-full_movie.webm/Charge_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("Sprite Fright",2021,"comedy horror thriller","Comedy","10m","sprite-fright.webp",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/7/76/Sprite_Fright_-_Blender_Open_Movie-full_movie.webm/Sprite_Fright_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("Coffee Run",2020,"romance drama","Romance","3m","coffee-run.webp",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/3f/Coffee_Run_-_Blender_Open_Movie-full_movie.webm/Coffee_Run_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("Tears of Steel",2012,"sci-fi drama action","Sci-Fi","12m","tears-of-steel.webp",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/1/10/Tears_of_Steel_in_4k_-_Official_Blender_Foundation_release.webm/Tears_of_Steel_in_4k_-_Official_Blender_Foundation_release.webm.480p.vp9.webm"));
        list.add(feature("Big Buck Bunny",2008,"comedy family","Comedy","10m","big-buck-bunny.webp",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/c/c0/Big_Buck_Bunny_4K.webm/Big_Buck_Bunny_4K.webm.480p.vp9.webm"));
        return list;
    }
    static List<Film> read(String json,boolean local)throws Exception{
        JSONArray a=new JSONArray(json);
        if(a.length()>500)throw new Exception("Limit 500 titles");
        List<Film> films=new ArrayList<>();
        for(int i=0;i<a.length();i++){
            JSONObject o=a.getJSONObject(i);
            String name=o.getString("title").trim(), url=o.getString("url").trim();
            String sub=o.optString("subtitle","");
            if(name.isEmpty()||name.length()>140||!(url.startsWith("https://")||
              (local&&url.startsWith("content://")))||(!sub.isEmpty()&&!sub.startsWith("https://")))
                throw new Exception("Check title and HTTPS links at row "+(i+1));
            films.add(new Film(name,o.optString("tags",""),o.optInt("year",0),url,sub));
        }
        return films;
    }
}
