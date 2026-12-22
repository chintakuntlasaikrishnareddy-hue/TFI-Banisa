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
        list.add(feature("Wing It!",2023,"cartoon animation comedy","Comedy","4m","wing.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/38/WING_IT%21_-_Blender_Open_Movie-full_movie.webm/WING_IT%21_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("Glass Half",2015,"cartoon animation comedy","Comedy","3m","glass.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/0/02/Glass_Half_-_Blender_Open_Movie-full_movie.webm/Glass_Half_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("The Daily Dweebs",2017,"cartoon animation comedy","Comedy","1m","the.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/b/b2/The_Daily_Dweebs_-_Blender_Open_Movie-full_movie.webm/The_Daily_Dweebs_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("Caminandes: Llama Drama",2013,"cartoon adventure comedy","Adventure","1m","caminandes-.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/d/d0/Caminandes-_Llama_Drama_-_Short_Movie.ogv/Caminandes-_Llama_Drama_-_Short_Movie.ogv.480p.vp9.webm"));
        list.add(feature("Caminandes: Gran Dillama",2013,"cartoon adventure comedy","Adventure","2m","caminandes.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/7/7c/Caminandes_-_Gran_Dillama_-_Blender_Foundation%27s_new_Open_Movie.webm/Caminandes_-_Gran_Dillama_-_Blender_Foundation%27s_new_Open_Movie.webm.480p.vp9.webm"));
        list.add(feature("Hero",2018,"animation action fantasy","Action","4m","hero.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/a/a9/HERO_-_Blender_Open_Movie-full_movie.webm/HERO_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("Cosmos Laundromat",2015,"fantasy drama","Fantasy","12m","cosmos.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/36/Cosmos_Laundromat_-_First_Cycle_-_Official_Blender_Foundation_release.webm/Cosmos_Laundromat_-_First_Cycle_-_Official_Blender_Foundation_release.webm.480p.vp9.webm"));
        list.add(feature("Elephants Dream",2006,"sci-fi drama animation","Sci-Fi","11m","elephants.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/2/28/Elephants_Dream_%282006%29_1080p24.webm/Elephants_Dream_%282006%29_1080p24.webm.480p.vp9.webm"));
        list.add(feature("Singularity",0,"sci-fi fantasy animation","Sci-Fi","6m","singularity.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/f/f2/SINGULARITY_-_Blender_Open_Movie-full_movie.webm/SINGULARITY_-_Blender_Open_Movie-full_movie.webm.480p.vp9.webm"));
        list.add(feature("His Girl Friday",1940,"classic comedy romance English","Comedy","88m","archive.jpg",
            "https://archive.org/download/HisGirlFriday/MoviePowderPresentsHisGirlFriday_512kb.mp4"));
        list.add(feature("The General",1926,"classic action comedy silent Buster Keaton","Adventure","79m","pd.jpg",
            "https://archive.org/download/TheGeneral1926/The_General_1926_720p_512kb.mp4"));
        list.add(feature("The Rink",1916,"classic comedy Charlie Chaplin silent","Comedy","19m","pd2.jpg",
            "https://archive.org/download/CC_1916_12_04_TheRink/CC_1916_12_04_TheRink_512kb.mp4"));
        list.add(feature("The Adventurer",1917,"classic comedy Charlie Chaplin silent","Comedy","19m","pd6.jpg",
            "https://archive.org/download/CC_1917_10_22_TheAdventurer/CC_1917_10_22_TheAdventurer_512kb.mp4"));
        list.add(feature("Steamboat Willie",1928,"classic cartoon animation","Cartoon","7m","pd3.jpg",
            "https://archive.org/download/SteamboatWillie/Steamboat%20Willie.mp4"));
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
