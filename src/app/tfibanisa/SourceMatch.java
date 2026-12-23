package app.tfibanisa;

import java.util.*;

final class SourceMatch {
    static final String MOLE="tt34515768";
    static String name(String raw){
        String text=Scout.clean(raw.replaceFirst("(?i)[.](mp4|mkv|m4v|webm|mov|avi)$",""));
        text=text.replaceFirst(" (?:19|20)[0-9]{2}(?: (?:2160p|1080p|720p|480p))?$","")
            .replaceFirst(" (?:2160p|1080p|720p|480p)$","");
        if(MovieSearch.repeat(text))return "ene repeat";
        if(text.equals("o m operation mole")||text.equals("om operation mole"))return "operation mole";
        return text;
    }
    static List<Film> find(List<Film> films,String title,String id,int year){
        List<Film> result=new ArrayList<>();
        String target=name(title);
        Set<String> seen=new HashSet<>();
        for(Film f:films){
            if(!f.catalogId.isEmpty()){
                if(!f.catalogId.equals(id))continue;
            }else{
                if(target.isEmpty()||!name(f.title).equals(target))continue;
                if(year>0&&f.year>0&&f.year!=year)continue;
            }
            if(seen.add(f.url))result.add(f);
        }
        return result;
    }
}
