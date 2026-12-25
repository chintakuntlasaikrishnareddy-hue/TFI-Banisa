package app.tfibanisa;
import java.util.*;
import java.nio.file.*;
public class CatalogTest {
    public static void main(String[] args)throws Exception{
        List<Film> films=Film.collection();
        assert Film.fullHdSample().url.endsWith("youtube.mp4");
        assert Film.fullHdSample().alternate.endsWith("youtube.ia.mp4");
        assert Film.fullHd(1920,1080)&&!Film.fullHd(1280,720)&&!Film.fullHd(854,480)&&!Film.fullHd(0,0);
        assert films.size()==61;
        assert films.stream().filter(Film::full).count()==42;
        Set<String> urls=new HashSet<>();
        String art=new String(Files.readAllBytes(Paths.get("artwork.lock")),"UTF-8");
        for(Film f:films){
            assert urls.add(f.url);
            assert (f.url.startsWith("https://upload.wikimedia.org/") && f.url.endsWith(".webm")) || (f.url.startsWith("https://archive.org/download/") && f.url.endsWith(".mp4"));
            if(!f.credit.isEmpty()){
                assert f.credit.contains("creativecommons.org/")&&f.credit.contains("archive.org/details/");
                assert f.alternate.isEmpty()||f.alternate.startsWith(f.url.substring(0,f.url.lastIndexOf('/')+1));
                continue;
            }
            assert !f.artwork.isEmpty() && art.contains(" "+f.artwork+" ");
        }
        int variants=0,adaptive=0;
        for(Film f:films){
            int[] sizes=Renditions.heights(f.url);
            if(sizes==null)continue;
            adaptive++;
            assert Arrays.binarySearch(sizes,480)>=0;
            assert Arrays.binarySearch(sizes,f.tags.startsWith("Telugu ")?240:1080)>=0;
            variants+=sizes.length-1;
        }
        assert adaptive==20 && variants==37;
        assert Renditions.target(500000)==360 && Renditions.target(1700000)==480;
        assert Renditions.target(3000000)==720 && Renditions.target(6000000)==1080;
        String src=new String(Files.readAllBytes(Paths.get("src/app/tfibanisa/Cinema.java")),"UTF-8");
        assert !src.contains("ACTION_VIEW");
        assert src.contains("new Intent(this,Screen.class)");
        System.out.println("Catalog, artwork mappings and internal player route checked");
    }
}
