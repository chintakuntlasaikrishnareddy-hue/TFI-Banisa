package app.tfibanisa;

import android.widget.*;
import android.view.*;
import java.io.*;
import java.util.*;
import java.time.LocalDate;
import org.json.*;

final class Hub {
    final Cinema h;
    final List<JSONObject> entries=new ArrayList<>();
    Hub(Cinema host){
        h=host;
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(h.getAssets().open("platforms.txt"),"UTF-8"))){
            String line;
            while((line=reader.readLine())!=null){
                String[] fields=line.split("[|]",-1);if(fields.length!=5)continue;
                String id=fields[2];
                JSONObject o=new JSONObject().put("service",fields[0]).put("type",fields[1]).put("id",id)
                    .put("name",fields[3]).put("releaseInfo",fields[4]);
                if(!id.isEmpty())o.put("poster","https://images.metahub.space/poster/small/"+id+"/img");
                entries.add(o);
            }
        }catch(Exception e){h.toast("Platform picks unavailable");}
    }
    void strip(){
        HorizontalScrollView bar=new HorizontalScrollView(h);bar.setHorizontalScrollBarEnabled(false);
        LinearLayout row=h.stack(true);row.setPadding(h.dp(12),h.dp(5),h.dp(12),h.dp(3));
        row.addView(h.button("▶   Watch free",this::free));
        row.addView(h.button("New episodes",()->day(LocalDate.now())));
        for(String name:Channels.names){
            TextView v=h.button(name,()->open(name));v.setTextColor(Cinema.GOLD);row.addView(v);
        }
        bar.addView(row);h.panel.addView(bar,-1,-2);
    }
    void free(){
        Browse.Sheet sheet=h.browser.new Sheet("Watch free","DIRECT VIDEO SOURCES");
        sheet.content.addView(h.label("Full films and shorts · Internet required",14,Cinema.MUTED));
        for(Film f:h.films)if(!f.artwork.isEmpty()){
            TextView v=sheet.row("▶   "+f.title,h.info(f),()->h.play(f));
            if(f.tags.startsWith("Telugu "))v.setTextColor(Cinema.GOLD);
        }
        sheet.row("More public-domain films","Browse Internet Archive",()->h.discover.choose(8));
    }
    void directory(){
        Browse.Sheet sheet=h.browser.new Sheet("Platforms","EXPLORE");
        sheet.row("▶   Watch free","Direct video sources",this::free);
        sheet.row("New episodes","Global schedule · TVmaze",()->day(LocalDate.now()));
        for(String name:Channels.names)sheet.row(name,"Browse catalog",()->open(name));
    }
    void select(JSONObject o){
        String name=o.optString("name"),kind=o.optString("type");
        if(o.optString("id").isEmpty())h.discover.search(name,kind.equals("series")?1:0);
        else h.browser.title(Discover.C,kind,o);
    }
    void open(String service){open(service,false);}
    void open(String service,boolean directOnly){
        Browse.Sheet sheet=h.browser.new Sheet(service,"CATALOG PICKS");
        sheet.row(directOnly?"Show all listings":"Only linked movies","",()->{sheet.dialog.dismiss();open(service,!directOnly);});
        int displayed=0;
        for(String kind:new String[]{"movie","series"}){
            boolean first=true;
            for(JSONObject o:entries){
                if(!service.equals(o.optString("service"))||!kind.equals(o.optString("type")))continue;
                boolean linked=kind.equals("movie")&&h.browser.direct(o.optString("id"),o.optString("name"),o.optInt("releaseInfo",0));
                if(directOnly&&!linked)continue;
                displayed++;
                if(first){sheet.content.addView(h.label(kind.equals("movie")?"Films":"Series",18,Cinema.GOLD));first=false;}
                LinearLayout row=h.stack(true);row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(h.dp(6),h.dp(6),h.dp(6),h.dp(6));
                ImageView art=new ImageView(h);art.setScaleType(ImageView.ScaleType.CENTER_CROP);
                row.addView(art,h.dp(51),h.dp(74));
                LinearLayout copy=h.stack(false);copy.setPadding(h.dp(10),0,0,0);
                copy.addView(h.label(o.optString("name"),16,Cinema.PAPER));
                String year=o.optString("releaseInfo");
                copy.addView(h.label((year.isEmpty()?"":year+"   ·   ")+(kind.equals("series")?"Episode listings":linked?"▶  Linked video":"Catalog · Check availability"),12,Cinema.GOLD));
                row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
                h.focus(row,0xff202027);row.setOnClickListener(v->select(o));
                row.setOnLongClickListener(v->{h.browser.info(Discover.C,kind,o);return true;});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=h.dp(6);
                sheet.content.addView(row,lp);
                if(o.has("poster"))h.discover.image(art,o.optString("poster"));
            }
        }
        if(directOnly){
            if(displayed==0)sheet.content.addView(h.label("No linked films here yet. This catalog does not include subscription video.",15,Cinema.PAPER));
            sheet.row("Watch free","All direct video links",this::free);
            return;
        }
        if(service.equals("Crunchyroll"))sheet.row("Browse more anime","Kitsu",()->h.discover.choose(2));
        sheet.row("Global release schedule","All tracked platforms",()->{sheet.dialog.dismiss();day(LocalDate.now());});
    }
    void day(LocalDate date){
        Browse.Sheet s=h.browser.new Sheet(date.toString(),"GLOBAL EPISODES");
        LinearLayout nav=h.stack(true);
        nav.addView(h.button("‹  Previous",()->{s.dialog.dismiss();day(date.minusDays(1));}));
        nav.addView(h.button("Next  ›",()->{s.dialog.dismiss();day(date.plusDays(1));}));
        s.content.addView(nav);
        s.content.addView(h.label("TVmaze · www.tvmaze.com · CC BY-SA\nGlobal listings, availability varies by region.",12,Cinema.MUTED));
        s.empty=()->s.row("Retry schedule",s.errors>0?"Could not reach TVmaze":"No episodes listed",()->{s.dialog.dismiss();day(date);});
        s.run(()->Channels.schedule(Protocol.tvmaze(date.toString())),rows->{
            for(JSONObject o:rows){
                s.row(o.optString("name"),o.optString("service"),()->select(o));s.found++;
            }
        });
    }
}
