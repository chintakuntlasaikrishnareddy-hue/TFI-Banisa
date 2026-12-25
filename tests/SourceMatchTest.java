package app.tfibanisa;
import java.util.*;

public final class SourceMatchTest {
    public static void main(String[] args)throws Exception{
        List<Film> library=Film.read("[{\"title\":\"My copy\",\"imdbId\":\"tt34515768\",\"url\":\"https://example.org/one.mp4\"}]",false);
        Film match=library.get(0);
        assert SourceMatch.find(library,"O.M. Operation Mole",SourceMatch.MOLE,2026).contains(match);
        assert SourceMatch.find(library,"My copy","tt9999",2026).isEmpty();
        Film file=new Film("Operation.Mole.2026.1080p.mkv","",0,"content://movies/2","");
        library.add(file);library.add(file);
        library.add(new Film("Operation Mole","",1990,"content://movies/3",""));
        library.add(new Film("Operation Mole trailer","",2026,"content://movies/4",""));
        List<Film> hits=SourceMatch.find(library,"O.M. Operation Mole",SourceMatch.MOLE,2026);
        assert hits.size()==2 && hits.contains(file);
        assert SourceMatch.find(library,"Mole","tt0000",0).isEmpty();
        assert SourceMatch.find(Collections.emptyList(),"Operation Mole",SourceMatch.MOLE,2026).isEmpty();
        List<Film> old=Collections.singletonList(new Film("Road House","",1948,"https://example.org/old.mp4",""));
        assert SourceMatch.find(old,"Road House","tt3359350",2024).isEmpty();
        for(String line:java.nio.file.Files.readAllLines(java.nio.file.Paths.get("platforms.txt"))){
            if(!line.startsWith("Prime Video|movie|"))continue;
            String[] f=line.split("[|]");
            Film linked=new Film("My movie","",0,"content://movies/5","");
            linked.catalogId=f[2];
            assert SourceMatch.find(Collections.singletonList(linked),f[3],f[2],Integer.parseInt(f[4])).size()==1;
        }
        System.out.println("Source matching, duplicate filtering, ID precedence and missing sources passed");
    }
}
