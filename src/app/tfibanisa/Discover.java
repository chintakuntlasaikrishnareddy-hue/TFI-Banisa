package app.tfibanisa;

import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import android.util.LruCache;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class Discover {
    final Cinema h;
    final Addons api;
    final ExecutorService images=Executors.newFixedThreadPool(3);
    final LruCache<String,Bitmap> posters=new LruCache<>(32);
    static final String C=LibraryFeed.CIN,K=LibraryFeed.KIT;
    static final String[] picks={
        "Telugu|RRR|Jersey|Mayabazar|Sita Ramam|Eega|Hi Nanna|Pushpa|Kalki 2898 AD|Mahanati|Athadu|Baahubali",
        "Hindi|Sholay|Lagaan|Dangal|3 Idiots|12th Fail|Piku",
        "Tamil|Vikram|Anbe Sivam|Kaithi|Jai Bhim|96|Roja",
        "Malayalam|Drishyam|Premam|Manjummel Boys|Kumbalangi Nights|Bangalore Days",
        "Kannada|Kantara|Kirik Party|777 Charlie|KGF Chapter 1|Gantumoote",
        "Bengali|Pather Panchali|Charulata|Aparajito","Marathi|Sairat|Court|Natsamrat",
        "Punjabi|Qismat|Chal Mera Putt|Angrej","Gujarati|Chhello Show|Hellaro|Bey Yaar",
        "English|Interstellar|The Godfather|Casablanca|Inception|The Matrix",
        "Japanese|Seven Samurai|Spirited Away|Your Name|Perfect Blue|Rashomon",
        "Korean|Parasite|Train to Busan|Memories of Murder|Burning",
        "Mandarin|Hero|Raise the Red Lantern|Crouching Tiger Hidden Dragon",
        "Cantonese|Chungking Express|In the Mood for Love|Infernal Affairs",
        "French|Amélie|The Intouchables|La Haine","German|The Lives of Others|Run Lola Run|Downfall",
        "Italian|Cinema Paradiso|Bicycle Thieves|Life Is Beautiful","Spanish|Roma|Pan's Labyrinth|The Secret in Their Eyes",
        "Portuguese|City of God|Central Station|Bacurau","Thai|Bad Genius|Ong Bak|Shutter",
        "Arabic|Capernaum|Theeb|Wadjda","Persian|A Separation|Children of Heaven|The Salesman",
        "Russian|Stalker|Solaris|Leviathan","Turkish|Winter Sleep|Once Upon a Time in Anatolia",
        "Indonesian|The Raid|The Raid 2|Marlina the Murderer in Four Acts"};
    Discover(Cinema host){h=host;api=h.addons;}
    interface Pick {void choose(int index);}
    void list(String title,String[] names,Pick action){
        new AlertDialog.Builder(h).setTitle(title).setItems(names,(d,i)->action.choose(i)).show();
    }
    void languages(){
        String[] labels=new String[picks.length];
        for(int i=0;i<picks.length;i++)labels[i]=picks[i].split("[|]")[0];
        list("Language picks",labels,i->{
            String[] line=picks[i].split("[|]");
            list(line[0]+" · search by title",Arrays.copyOfRange(line,1,line.length),j->search(line[j+1],0));
        });
    }
    void platform(int group){
        String[][] sets={
            {"Apple TV · films","F1 The Movie","CODA","The Gorge","Greyhound","Finch","Wolfwalkers","The Family Plan","Killers of the Flower Moon","Luck","Spirited","Fly Me to the Moon","Napoleon"},
            {"Apple TV · series","Severance","Ted Lasso","Silo","Foundation","Slow Horses","For All Mankind","Shrinking","Pachinko","Dark Matter","The Morning Show","Monarch: Legacy of Monsters","Pluribus"},
            {"Netflix · films","RRR","The Irishman","Extraction","Klaus","The Mitchells vs the Machines","The Gray Man"},
            {"Prime Video · series","The Family Man","Mirzapur","Panchayat","Reacher","Fallout","The Boys"},
            {"Anime · series","One Piece","Naruto","Attack on Titan","Demon Slayer","Jujutsu Kaisen","Death Note","Frieren","Spy x Family"},
            {"Anime · movies","Your Name","Spirited Away","Suzume","A Silent Voice","Princess Mononoke","Akira","The Boy and the Heron"}
        };
        List<String> names=new ArrayList<>();List<Integer> kinds=new ArrayList<>();
        for(int i=group==0?0:2;i<(group==0?2:sets.length);i++){
            int kind=i==4?2:i==1||i==3?1:0;
            for(int j=1;j<sets[i].length;j++){
                names.add(sets[i][j]+"  ·  "+sets[i][0]);kinds.add(kind);
            }
        }
        list(group==0?"Apple TV · Catalog":"OTT & anime · Catalog",names.toArray(new String[0]),i->
            search(names.get(i).split("  ·  ")[0],kinds.get(i)));
    }
    void choose(int i){
        switch(i){
            case 0:page(C,"movie","year","",0,0);break;
            case 1:page(C,"series","top","",0,1);break;
            case 2:page(K,"anime","kitsu-anime-popular","",0,2);break;
            case 3:page(C,"movie","top","genre=Anime",0,3);break;
            case 4:page(C,"series","top","genre=Animation",0,4);break;
            case 5:page(C,"movie","top","genre=Animation",0,5);break;
            case 6:
                int current=Calendar.getInstance().get(Calendar.YEAR);
                String[] years=new String[Math.max(1,current-1899)];
                for(int j=0;j<years.length;j++)years[j]=""+(current-j);
                list("Release year",years,j->page(C,"movie","year","genre="+years[j],0,6));break;
            case 7:languages();break;
            case 11:platform(0);break;
            case 12:platform(1);break;
            default:archive(i,1);
        }
    }
    void archive(int category,int page){
        try{
            String slug=new String[]{"feature_films","classic_cartoons","silent_films"}[category-8];
            api.request(LibraryFeed.archive(slug,page),data->{
                int count=data.getJSONObject("response").optInt("numFound");
                show(LibraryFeed.labels[category]+" · "+page,LibraryFeed.entries(data),LibraryFeed.IA,"movie",
                  page*40<count?()->archive(category,page+1):null);
            });
        }catch(Exception e){h.toast("Archive unavailable");}
    }
    void searchArchive(String term,int page)throws Exception{
        api.request(LibraryFeed.archive("all",page,term),data->{
            int count=data.getJSONObject("response").optInt("numFound");
            show("Archive · "+count+" results",LibraryFeed.entries(data),LibraryFeed.IA,"movie",
                page*40<count?()->{try{searchArchive(term,page+1);}catch(Exception e){h.toast("Archive unavailable");}}:null);
        });
    }
    void search(String term,int type){
        if(term.trim().replace(" ","").matches("(?i)appletv[+]?")){platform(0);return;}
        if(term.trim().isEmpty()){h.toast("Enter a title first");return;}
        try{if(type==3){searchArchive(term,1);return;}page(type==2?K:C,new String[]{"movie","series","anime"}[type],type==2?"kitsu-anime-list":"top",
            "search="+Protocol.part(term.trim()),0,-1);}
        catch(Exception e){h.toast("Enter a shorter search");}
    }
    void page(String base,String type,String catalog,String extra,int offset,int category){
        try{
            String address=LibraryFeed.url(base,type,catalog,extra,offset);
            api.request(address,data->{
                List<JSONObject> rows=Protocol.rows(data,"metas");
                String title=category<0?"Results":category==6?extra.substring(6):LibraryFeed.labels[category];
                show(title,rows,base,type,category>=0&&rows.size()>=50&&base.equals(C)?
                  ()->page(base,type,catalog,extra,offset+rows.size(),category):null);
            });
        }catch(Exception e){h.toast("Could not load catalog");}
    }
    void show(String label,List<JSONObject> data,String base,String type,Runnable next){
        if(data.isEmpty()){h.toast("No results in this catalog");return;}
        boolean archive=base.equals(LibraryFeed.IA);
        ListView list=new ListView(h);
        list.setAdapter(new BaseAdapter(){
            public int getCount(){return data.size();}
            public Object getItem(int n){return data.get(n);}
            public long getItemId(int n){return n;}
            public View getView(int n,View old,ViewGroup parent){
                LinearLayout row=(LinearLayout)old;
                if(row==null){
                    row=h.stack(true);row.setPadding(h.dp(8),h.dp(6),h.dp(8),h.dp(6));row.setGravity(Gravity.CENTER_VERTICAL);
                    ImageView pic=new ImageView(h);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
                    row.addView(pic,h.dp(54),h.dp(78));
                    LinearLayout copy=h.stack(false);copy.setPadding(h.dp(8),0,0,0);
                    TextView title=h.label("",16,Cinema.PAPER);title.setMaxLines(2);
                    copy.addView(title);copy.addView(h.label("",12,Cinema.GOLD));row.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
                }
                JSONObject o=data.get(n);
                LinearLayout copy=(LinearLayout)row.getChildAt(1);
                ((TextView)copy.getChildAt(0)).setText(o.optString("name"));
                ((TextView)copy.getChildAt(1)).setText(o.optString("releaseInfo",o.optString("year"))+(archive?"   Check MP4":"   Catalog only"));
                image((ImageView)row.getChildAt(0),o.optString("poster"));
                return row;
            }
        });
        AlertDialog.Builder builder=new AlertDialog.Builder(h).setTitle(label).setView(list).setNegativeButton("Close",null);
        if(next!=null)builder.setPositiveButton("More",(d,i)->next.run());
        AlertDialog dialog=builder.show();
        dialog.getWindow().setLayout(android.view.ViewGroup.LayoutParams.MATCH_PARENT,(int)(h.getResources().getDisplayMetrics().heightPixels*.86f));
        list.setOnItemClickListener((parent,v,n,id)->{
            JSONObject item=data.get(n);String key=item.optString("id"),title=item.optString("name");
            if(archive){
                api.request(LibraryFeed.IA+"/metadata/"+key,r->{
                    String link=LibraryFeed.file(r,key);
                    if(link.isEmpty()){h.toast("No compatible public-domain MP4 listed");return;}
                    dialog.dismiss();h.add(title,link);h.play(new Film(title,"",0,link,""));
                });
            }else{
                String media=type.equals("anime")?item.optString("type","series"):type;
                AlertDialog.Builder info=new AlertDialog.Builder(h).setTitle(title)
                    .setMessage(item.optString("description","")+"\n\nCatalog entry. Playback requires a compatible source.")
                    .setNegativeButton("Close",null);
                if("series".equals(media))info.setPositiveButton("Episodes",(a,b)->api.resource(base,"meta",type,key,r->
                    api.show(base,"series",Protocol.rows(r.getJSONObject("meta"),"videos"),title,true)));
                else info.setPositiveButton("Find stream",(a,b)->api.providers("movie",key,title));
                info.setNeutralButton("Save title",(a,b)->{
                    String pref=h.profile+":watch";
                    Set<String> set=new TreeSet<>(h.db.getStringSet(pref,Collections.emptySet()));
                    set.add(title);h.db.edit().putStringSet(pref,set).apply();h.toast("Saved to title list");
                });info.show();
            }
        });
    }
    void image(ImageView v,String src){
        v.setTag(src);v.setImageResource(h.icon("monogram"));
        Bitmap cached=posters.get(src);
        if(cached!=null){v.setImageBitmap(cached);return;}
        if(src.isEmpty()||images.isShutdown())return;
        images.submit(()->{
            try{
                URL u=new URL(Protocol.checked(src));
                if(!Arrays.asList("images.metahub.space","live.metahub.space","media.kitsu.app","archive.org").contains(u.getHost()))return;
                HttpURLConnection c=(HttpURLConnection)u.openConnection();
                c.setConnectTimeout(5000);c.setReadTimeout(6000);
                try(InputStream in=c.getInputStream()){
                    BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=2;
                    Bitmap b=BitmapFactory.decodeStream(in,null,opts);
                    if(b!=null){posters.put(src,b);h.runOnUiThread(()->{if(src.equals(v.getTag()))v.setImageBitmap(b);});}
                }finally{c.disconnect();}
            }catch(Exception ignored){}
        });
    }
}
