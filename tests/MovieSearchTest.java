package app.tfibanisa;
import java.util.*;
import org.json.*;
public class MovieSearchTest {
 public static void main(String[] args)throws Exception{
    for(String s:new String[]{"ene repeat","ENE Repeat","E.N.E. Repeat","Ee Nagaraniki Emaindhi Repeat","ENE 2","ENE Repeat (2026)"}){
        assert MovieSearch.merge(s,Collections.emptyList()).get(0).getString("id").equals("tt37501891");
    }
    assert MovieSearch.offline("Ee Nagaraniki Emaindi")==null;
    JSONObject row=new JSONObject().put("id","tt37501891").put("name","ENE Repeat");
    assert MovieSearch.merge("ene repeat",Arrays.asList(row,row)).size()==1;
    assert MovieSearch.status(0,true).contains("connect");
    assert MovieSearch.status(0,false).contains("No matching");
    assert MovieSearch.status(1,true).contains("Offline");
    assert SourceMatch.name("Ee Nagaraniki Emaindi Repeat.mkv").equals("ene repeat");
    System.out.println("ENE aliases, year, deduplication, offline and no-results checks passed");
 }
}
