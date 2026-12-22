package app.tfibanisa;
import java.util.*;
import java.nio.file.*;
public class CatalogTest {
    public static void main(String[] args)throws Exception{
        List<Film> films=Film.collection();
        assert films.size()==50;
        assert films.stream().filter(Film::full).count()==32;
        Set<String> urls=new HashSet<>();
        String art=new String(Files.readAllBytes(Paths.get("artwork.lock")),"UTF-8");
        for(Film f:films){
            assert urls.add(f.url);
            assert (f.url.startsWith("https://upload.wikimedia.org/") && f.url.endsWith(".webm")) || (f.url.startsWith("https://archive.org/download/") && f.url.endsWith(".mp4"));
            assert !f.artwork.isEmpty() && art.contains(" "+f.artwork+" ");
        }
        String src=new String(Files.readAllBytes(Paths.get("src/app/tfibanisa/Cinema.java")),"UTF-8");
        assert !src.contains("ACTION_VIEW");
        assert src.contains("new Intent(this,Screen.class)");
        System.out.println("Catalog, artwork mappings and internal player route checked");
    }
}
