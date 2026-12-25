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
    String catalogId="";
    String artwork="", genre="", duration="";
    static Film feature(String title,int year,String tags,String genre,String duration,String art,String url){
        Film film=new Film(title,tags,year,url,"");
        film.artwork=art;film.genre=genre;film.duration=duration;
        return film;
    }
    String credit="",alternate="";
    static Film independent(String title,int year,String genre,String duration,String url,String author,String license,String alternate){
        Film film=feature(title,year,"independent "+genre+" "+author,genre,duration,"generated",url);
        film.credit=author+"\n"+license+"\n"+url.substring(0,url.lastIndexOf('/')).replace("/download/","/details/");
        film.alternate=alternate;
        return film;
    }
    boolean full(){return duration.matches("[0-9]+m")&&Integer.parseInt(duration.substring(0,duration.length()-1))>=60;}
    static Film fullHdSample(){
        for(Film f:collection())if(f.url.startsWith("https://archive.org/download/two-distant-figures/"))return f;
        throw new IllegalStateException("Missing Full HD sample");
    }
    static boolean fullHd(int width,int height){return width==1920&&height==1080;}
    static List<Film> collection(){
        List<Film> list=new ArrayList<>();
        list.add(feature("Sita Sings the Blues",2008,"classic animation feature","Animation","82m","feature7.jpg",
            "https://archive.org/download/Sita_Sings_the_Blues/SSTB_1080_FINAL_2009_02.mp4"));
        list.add(feature("Jungle Book",1942,"classic adventure feature","Adventure","105m","feature5.jpg",
            "https://archive.org/download/JungleBook/Jungle_Book.mp4"));
        list.add(feature("Gulliver's Travels",1939,"classic animation feature","Animation","73m","feature21.jpg",
            "https://archive.org/download/gullivers_travels1939/gullivers_travels1939.mp4"));
        list.add(feature("Scarlet Street",1945,"classic thriller feature","Thriller","101m","feature28.jpg",
            "https://archive.org/download/ScarletStreet/Scarlet_Street.mp4"));
        list.add(feature("My Favorite Brunette",1947,"classic comedy feature","Comedy","87m","feature19.jpg",
            "https://archive.org/download/my_favorite_brunette/my_favorite_brunette.mp4"));
        list.add(feature("Royal Wedding",1951,"classic musical feature","Musical","92m","feature31.jpg",
            "https://archive.org/download/royal_wedding/royal_wedding.mp4"));
        list.add(feature("The Stranger",1946,"classic thriller feature","Thriller","91m","feature16.jpg",
            "https://archive.org/download/TheStranger_0/The_Stranger.mp4"));
        list.add(feature("The Phantom of the Opera",1925,"classic horror feature","Horror","106m","feature20.jpg",
            "https://archive.org/download/ThePhantomoftheOpera/Phantom_of_the_Opera_512kb.mp4"));
        list.add(feature("Dressed To Kill",1946,"classic mystery feature","Mystery","72m","feature11.jpg",
            "https://archive.org/download/dressed_to_kill/dressed_to_kill.mp4"));
        list.add(feature("The Lost World",1925,"classic adventure feature","Adventure","68m","feature23.jpg",
            "https://archive.org/download/lost_world/lost_world.mp4"));
        list.add(feature("Killers From Space",1954,"classic sci-fi feature","Sci-Fi","71m","feature26.jpg",
            "https://archive.org/download/Killers_from_space/Killers_from_space.mp4"));
        list.add(feature("Impact",1949,"classic drama feature","Drama","110m","feature37.jpg",
            "https://archive.org/download/impact/impact.mp4"));
        list.add(feature("As You Like It",1936,"classic romance feature","Romance","96m","feature32.jpg",
            "https://archive.org/download/AsYouLikeIt1936/AsYouLikeIt.mp4"));
        list.add(feature("Abraham Lincoln",1930,"classic drama feature","Drama","85m","feature10.jpg",
            "https://archive.org/download/abraham_lincoln/abraham_lincoln.mp4"));
        list.add(feature("Voyage to the Planet of Prehistoric Women",1967,"classic sci-fi feature","Sci-Fi","80m","feature3.jpg",
            "https://archive.org/download/VoyagetothePlanetofPrehistoricWomen/VoyagetothePlanetofPrehistoricWomen.mp4"));
        list.add(feature("McLintock!",1963,"classic western feature","Western","127m","feature17.jpg",
            "https://archive.org/download/mclintok_widescreen/McLintock.mp4"));
        list.add(feature("Tarzan's Revenge",1938,"classic adventure feature","Adventure","70m","feature18.jpg",
            "https://archive.org/download/tarzans_revenge/tarzans_revenge.mp4"));
        list.add(feature("20,000 Leagues Under the Sea",1916,"classic sci-fi feature","Sci-Fi","99m","feature22.jpg",
            "https://archive.org/download/20000LeaguesUndertheSea/20000_Leagues_Under_the_Sea_512kb.mp4"));
        list.add(feature("House on Haunted Hill",1959,"classic horror feature","Horror","75m","feature4.jpg",
            "https://archive.org/download/house_on_haunted_hill_ipod/house_on_haunted_hill.mp4"));
        list.add(feature("The Pied Piper of Hamelin",1957,"classic musical feature","Musical","87m","feature8.jpg",
            "https://archive.org/download/The_Pied_Piper_of_Hamelin/pied.mp4"));
        list.add(feature("Suddenly",1954,"classic thriller feature","Thriller","76m","feature14.jpg",
            "https://archive.org/download/suddenly/suddenly.mp4"));
        list.add(feature("The Flying Deuces",1939,"classic comedy feature","Comedy","68m","feature33.jpg",
            "https://archive.org/download/TheFlyingDeuces/The_Flying_Deuces.mp4"));
        list.add(feature("Meet John Doe",1941,"classic drama feature","Drama","123m","feature34.jpg",
            "https://archive.org/download/meet_john_doe/meet_john_doe.mp4"));
        list.add(feature("The Little Princess",1939,"classic drama feature","Drama","93m","feature36.jpg",
            "https://archive.org/download/little_princess/little_princess.mp4"));
        list.add(feature("Horror Express",1973,"classic horror feature","Horror","88m","feature38.jpg",
            "https://archive.org/download/Horror_Express/Horror_Express.mp4"));
        list.add(feature("Cosmos: War of the Planets",1977,"classic sci-fi feature","Sci-Fi","89m","feature39.jpg",
            "https://archive.org/download/Cosmos_War_of_the_Planets/Cosmos_War_of_the_Planets.mp4"));
        list.add(feature("Cyrano De Bergerac",1950,"classic romance feature","Romance","113m","feature40.jpg",
            "https://archive.org/download/Cyrano_DeBergerac/Cyrano_De_Bergerac.mp4"));
        list.add(feature("Carnival of Souls",1962,"classic horror feature","Horror","83m","feature41.jpg",
            "https://archive.org/download/CarnivalofSouls/CarnivalOfSouls.mp4"));
        list.add(feature("Battleship Potemkin",1925,"classic drama feature","Drama","73m","feature47.jpg",
            "https://archive.org/download/BattleshipPotemkin/Battleship_Potemkin_512kb.mp4"));
        list.add(feature("Sherlock Holmes and the Secret Weapon",1943,"classic mystery feature","Mystery","69m","feature48.jpg",
            "https://archive.org/download/secret_weapon/secret_weapon_ipod.mp4"));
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
        list.add(feature("Missamma",1955,"Telugu classic మిస్సమ్మ NTR ANR Savitri","Comedy","166m","teMiss.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/3/3c/Missamma_Full_Length_Telugu_Movie_--_N._T._Rama_Rao%2C_A._Nageswara_Rao%2C_Jamuna%2C_Savitri.webm/Missamma_Full_Length_Telugu_Movie_--_N._T._Rama_Rao%2C_A._Nageswara_Rao%2C_Jamuna%2C_Savitri.webm.480p.vp9.webm"));
        list.add(feature("Jayasimha",1955,"Telugu classic జయసింహ NTR","Adventure","165m","teJaya.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/a/a4/Jayasimha_%281955%29.webm/Jayasimha_%281955%29.webm.480p.vp9.webm"));
        list.add(feature("Kanyasulkam",1955,"Telugu classic కన్యాశుల్కం NTR Savitri","Drama","168m","teKany.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/5/51/Kanyasulkam_%281955%29.webm/Kanyasulkam_%281955%29.webm.480p.vp9.webm"));
        list.add(feature("Bhoo Kailas",1940,"Telugu classic భూకైలాస్ Bhookailas","Mythology","148m","teBhoo.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/1/1f/Bhoo_Kailas_%281940%29.webm/Bhoo_Kailas_%281940%29.webm.480p.vp9.webm"));
        list.add(feature("Swarga Seema",1945,"Telugu classic స్వర్గసీమ Swargaseema","Drama","117m","teSwar.jpg",
            "https://upload.wikimedia.org/wikipedia/commons/transcoded/f/fb/Swarga_Seema_%281945%29.webm/Swarga_Seema_%281945%29.webm.480p.vp9.webm"));
        list.add(independent("Untitled",2025,"Experimental","70m",
            "https://archive.org/download/untitled_ftheodoreelliott/untitle_ftheodoreelliott.mp4",
            "f. theodore elliott","https://creativecommons.org/licenses/by/4.0/",""));
        list.add(independent("Two Distant Figures, Walking, In A High Wind",2023,"Independent","66m",
            "https://archive.org/download/two-distant-figures/HighWind%2814Jun%29_youtube.mp4",
            "f. theodore elliott","https://creativecommons.org/licenses/by-sa/4.0/","https://archive.org/download/two-distant-figures/HighWind%2814Jun%29_youtube.ia.mp4"));
        list.add(independent("The Tower (1st August 1966)",2023,"Documentary","68m",
            "https://archive.org/download/the-tower-1st-august-1966/TheTower_27thJul_youtube.ia.mp4",
            "f. theodore elliott","https://creativecommons.org/licenses/by-sa/4.0/","https://archive.org/download/the-tower-1st-august-1966/TheTower_27thJul_youtube.mp4"));
        list.add(independent("Sky in 2165",2020,"Sci-Fi","92m",
            "https://archive.org/download/sky-in-2165-2020/SKY%20IN%202165%20%282020%29.ia.mp4",
            "Celestial Film Productions","https://creativecommons.org/publicdomain/mark/1.0/",""));
        list.add(independent("The Animals",2016,"Drama","82m",
            "https://archive.org/download/the-animals-hd-720-hd/THE%20ANIMALS-HD720-HD.mp4",
            "Kerstin Cmelka & Mario Mentrup","https://creativecommons.org/licenses/by-nd/4.0/",""));
        list.add(independent("The Limestone Surveyors",2024,"Experimental","50m",
            "https://archive.org/download/the-limestone-surveyors/Surveyors_HB_1080_10MBit.mp4",
            "f. theodore elliott","https://creativecommons.org/licenses/by-sa/4.0/",""));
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
            Film film=new Film(name,o.optString("tags",""),o.optInt("year",0),url,sub);
            film.catalogId=o.optString("imdbId","").trim();
            films.add(film);
        }
        return films;
    }
}
