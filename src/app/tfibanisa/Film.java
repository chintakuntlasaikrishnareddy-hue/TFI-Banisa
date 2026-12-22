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
    static List<Film> collection(){
        List<Film> list=new ArrayList<>();
        String[] rows={
            "RRR|2022|action drama friendship NTR Ram Charan Rajamouli ఆర్ఆర్ఆర్",
            "Jersey|2019|sports drama family Nani జెర్సీ",
            "Eega|2012|fantasy action revenge Nani Rajamouli ఈగ",
            "Pelli Choopulu|2016|romance comedy Vijay Deverakonda పెళ్లి చూపులు",
            "Agent Sai Srinivasa Athreya|2019|thriller comedy detective Naveen Polishetty ఏజెంట్",
            "Baahubali|2015|fantasy action epic Prabhas Rajamouli బాహుబలి",
            "Mahanati|2018|drama biography Keerthy Suresh మహానటి",
            "Sita Ramam|2022|romance drama Dulquer Mrunal సీతారామం",
            "HIT|2020|thriller crime Vishwak Sen హిట్",
            "Jathi Ratnalu|2021|comedy friendship Naveen Polishetty జాతి రత్నాలు",
            "Hanu-Man|2024|fantasy action superhero Teja హనుమాన్",
            "Hi Nanna|2023|family drama romance Nani Mrunal హాయ్ నాన్న",
            "Athadu|2005|action thriller Mahesh Babu Trivikram అతడు",
            "Mayabazar|1957|fantasy comedy classic NTR Savitri మాయాబజార్",
            "Godavari|2006|romance drama Sumanth Kamalinee గోదావరి",
            "Rangasthalam|2018|action drama Ram Charan Sukumar రంగస్థలం"};
        for(String row:rows){
            String[] f=row.split("[|]");
            list.add(new Film(f[0],"Telugu "+f[2],Integer.parseInt(f[1]),"",""));
        }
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
