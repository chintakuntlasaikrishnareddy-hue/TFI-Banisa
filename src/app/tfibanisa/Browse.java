package app.tfibanisa;

import android.app.Dialog;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

/** Shared navigation for phone and D-pad. All network work is scoped to a visible sheet. */
final class Browse {
    final Cinema h;
    final ExecutorService pool=Executors.newFixedThreadPool(4);
    Browse(Cinema host){h=host;}
    class Sheet {
        final Dialog dialog=new Dialog(h);
        final LinearLayout content=h.stack(false);
        final List<Future<?>> requests=new ArrayList<>();
        final TextView status;
        int pending,errors,found;
        Runnable empty;
        boolean opening;
        final Set<String> seen=new HashSet<>();
        Sheet(String heading,String type){
            dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
            LinearLayout root=h.stack(false);root.setBackground(h.shape(0xff16161d,0));
            root.setPadding(h.dp(16),h.dp(14),h.dp(16),h.dp(12));
            LinearLayout top=h.stack(true);top.setGravity(Gravity.CENTER_VERTICAL);
            TextView mark=h.label(type,11,Cinema.GOLD);mark.setLetterSpacing(.12f);
            top.addView(mark,new LinearLayout.LayoutParams(0,-2,1));
            top.addView(h.button("Close",dialog::dismiss));root.addView(top);
            TextView name=h.label(heading,h.tv?27:24,Cinema.PAPER);
            name.setTypeface(Typeface.create("serif",Typeface.BOLD));name.setMaxLines(2);
            root.addView(name);
            status=h.label("",13,Cinema.MUTED);status.setVisibility(View.GONE);root.addView(status);
            ScrollView scroll=new ScrollView(h);scroll.addView(content);
            root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
            dialog.setContentView(root);
            dialog.setOnDismissListener(d->{for(Future<?> f:requests)f.cancel(true);});
            dialog.show();
            Window w=dialog.getWindow();w.setBackgroundDrawable(new ColorDrawable(0));
            android.util.DisplayMetrics m=h.getResources().getDisplayMetrics();
            w.setGravity(h.tv?Gravity.END|Gravity.CENTER_VERTICAL:Gravity.BOTTOM);
            w.setLayout(h.tv?Math.min(h.dp(550),(int)(m.widthPixels*.64)):Math.min(h.dp(650),m.widthPixels),(int)(m.heightPixels*(h.tv?.94:.88)));
        }
        TextView row(String title,String meta,Runnable open){
            TextView b=h.button(title+(meta.isEmpty()?"":"\n"+meta),open);
            b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setMaxLines(4);
            b.setPadding(h.dp(16),h.dp(12),h.dp(14),h.dp(12));
            b.getLayoutParams().width=-1;content.addView(b);
            if(content.getChildCount()==1&&h.tv)b.requestFocus();
            return b;
        }
        void status(){
            status.setVisibility(View.VISIBLE);
            if(opening){status.setText("Finding video…");return;}
            status.setText((pending>0?"Checking "+pending+" more…   ·   ":"")+found+" results"+
                (errors>0?"   ·   "+errors+" unavailable":""));
        }
        void run(Callable<List<JSONObject>> task,java.util.function.Consumer<List<JSONObject>> receive){
            pending++;status();
            requests.add(pool.submit(()->{
                List<JSONObject> raw=null;
                try{raw=task.call();}catch(Exception ignored){}
                final List<JSONObject> results=raw;
                h.runOnUiThread(()->{
                    if(!dialog.isShowing()||h.isDestroyed()||h.isFinishing())return;
                    pending--;
                    if(results==null)errors++;else receive.accept(results);
                    status();
                    if(pending==0&&found==0){
                        if(empty!=null){empty.run();return;}
                        content.addView(h.label("Nothing playable or matching was returned. Check the title, your connection and enabled providers.",15,Cinema.MUTED));
                        row("Manage add-ons","",()->{dialog.dismiss();h.addons.menu();});
                    }
                });
            }));
        }
    }
    void detail(Film f){
        Sheet s=new Sheet(f.title,"MY LIBRARY");
        FrameLayout cover=new FrameLayout(h);cover.setBackground(h.shape(0xff202127,0));cover.setClipToOutline(true);
        cover.addView(h.art(f),-1,-1);s.content.addView(cover,-1,h.dp(h.tv?128:178));
        s.content.addView(h.label(h.info(f),14,Cinema.GOLD));
        if(!f.credit.isEmpty())s.content.addView(h.label(f.credit,12,Cinema.MUTED));
        int pos=h.position(f);
        if(f.artwork.equals("big-buck-bunny.webp"))s.content.addView(h.label("Original sound  ·  Telugu, Hindi and English narration",14,Cinema.MUTED));
        TextView start=s.row(pos>0?"▶   Resume at "+android.text.format.DateUtils.formatElapsedTime(pos/1000):"▶   Play now","",()->{s.dialog.dismiss();h.play(f);});
        start.setTextColor(Cinema.GOLD);if(h.tv)start.requestFocus();
        s.row(h.saved(f)?"Remove from saved":"+   Save to library","",()->{
            h.db.edit().putBoolean(h.key("save",f),!h.saved(f)).apply();s.dialog.dismiss();h.render();
        });
        if(pos>0)s.row("Clear progress","",()->{h.db.edit().remove(h.key("pos",f)).apply();s.dialog.dismiss();h.render();});
        List<Film> others=new ArrayList<>(h.films);others.remove(f);
        others.sort((a,b)->Double.compare(Scout.similarity(f.tags,b.tags),Scout.similarity(f.tags,a.tags)));
        if(!others.isEmpty())s.content.addView(h.label("More like this",17,Cinema.PAPER));
        for(Film next:others.subList(0,Math.min(5,others.size())))s.row(next.title,h.info(next),()->{s.dialog.dismiss();h.play(next);});
    }
    void title(String base,String type,JSONObject item){
        String id=item.optString("id"),name=item.optString("name",id);
        if("movie".equals(type)){
            sources(type,id,name,item.optInt("year",item.optInt("releaseInfo",0)));return;
        }
        info(base,type,item);
    }
    void info(String base,String type,JSONObject item){
        String id=item.optString("id"),name=item.optString("name",id);
        boolean series="series".equals(type);
        Sheet s=new Sheet(name,series?"SERIES":"MOVIE");
        LinearLayout info=h.stack(true);
        if(!item.optString("poster").isEmpty()){
            ImageView img=new ImageView(h);img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            h.discover.image(img,item.optString("poster"));info.addView(img,h.dp(98),h.dp(148));
        }
        LinearLayout copy=h.stack(false);copy.setPadding(h.dp(8),0,0,0);
        String meta=item.optString("releaseInfo",item.optString("year",""));
        if(!item.optString("imdbRating").isEmpty())meta+="   ★ "+item.optString("imdbRating");
        copy.addView(h.label(meta,14,Cinema.GOLD));
        TextView desc=h.label(item.optString("description","Select a source to check playback availability."),14,Cinema.PAPER);
        desc.setMaxLines(8);copy.addView(desc);info.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        s.content.addView(info);
        int year=item.optInt("year",item.optInt("releaseInfo",0));
        TextView go=s.row(series?"Seasons & episodes":"Check sources","",()->{
            if(series)h.addons.resource(base,"meta",type,id,r->episodes(name,Protocol.rows(r.getJSONObject("meta"),"videos")));
            else resolve(type,id,name,year,false);
        });
        go.setTextColor(Cinema.GOLD);if(h.tv)go.requestFocus();
        String key=h.profile+":watch";
        boolean saved=h.db.getStringSet(key,Collections.emptySet()).contains(name);
        s.row(saved?"Remove from saved":"+   Save title","",()->{
            Set<String> values=new TreeSet<>(h.db.getStringSet(key,Collections.emptySet()));
            if(saved)values.remove(name);else values.add(name);
            h.db.edit().putStringSet(key,values).apply();s.dialog.dismiss();h.render();
        });
    }
    void episodes(String name,List<JSONObject> items){
        if(items.isEmpty()){h.toast("No episodes returned");return;}
        TreeMap<Integer,List<JSONObject>> seasons=new TreeMap<>();
        for(JSONObject o:items)seasons.computeIfAbsent(o.optInt("season",1),x->new ArrayList<>()).add(o);
        Sheet s=new Sheet(name,"SEASONS");
        for(Map.Entry<Integer,List<JSONObject>> entry:seasons.entrySet()){
            int n=entry.getKey();List<JSONObject> videos=entry.getValue();
            videos.sort(Comparator.comparingInt(a->a.optInt("episode")));
            s.row(n==0?"Specials":"Season "+n,videos.size()+" episodes",()->{
                Sheet eps=new Sheet(name,n==0?"SPECIALS":"SEASON "+n);
                for(JSONObject o:videos){
                    String label="E"+o.optInt("episode")+"   "+o.optString("title",o.optString("name","Episode"));
                    eps.row(label,o.optString("released","").split("T")[0],()->sources("series",o.optString("id"),name+" · S"+n+" "+label));
                }
            });
        }
    }
    void sources(String type,String id,String title){
        sources(type,id,title,0);
    }
    void sources(String type,String id,String title,int year){
        resolve(type,id,title,year,true);
    }
    String linkKey(String type,String id){
        return SourceMatch.MOLE.equals(id)?h.profile+":omFile":h.profile+":linked:"+type+":"+id;
    }
    boolean direct(String id,String name,int year){
        return !h.db.getString(linkKey("movie",id),"").isEmpty()||
            !SourceMatch.find(h.films,name,id,year).isEmpty();
    }
    void resolve(String type,String id,String title,int year,boolean auto){
        String key=linkKey(type,id);
        List<Film> matches=SourceMatch.find(h.films,title,id,year);
        String file=h.db.getString(key,"");
        if(!file.isEmpty())matches.add(0,new Film(title,"",year,file,""));
        if(auto&&!matches.isEmpty()){h.play(matches.get(0));return;}
        Sheet s=new Sheet(title,auto?"OPENING VIDEO":"PLAYBACK SOURCES");
        if(auto){
            s.opening=true;
            s.dialog.getWindow().setLayout(Math.min(h.dp(400),h.getResources().getDisplayMetrics().widthPixels),-2);
        }
        for(Film film:matches){
            if(!s.seen.add(film.url))continue;
            String origin=film.url.startsWith("content://")?"Device file":android.net.Uri.parse(film.url).getHost();
            TextView button=s.row(h.position(film)>0?"▶   Resume "+film.title:"▶   "+film.title,origin,()->{
                s.dialog.dismiss();h.play(film);
            });
            button.setTextColor(Cinema.GOLD);s.found++;
        }
        s.empty=()->{
            if(auto){
                s.opening=false;
                s.status.setVisibility(View.GONE);
                s.dialog.getWindow().setLayout(Math.min(h.dp(440),h.getResources().getDisplayMetrics().widthPixels),Math.min(h.dp(450),(int)(h.getResources().getDisplayMetrics().heightPixels*.9)));
                String why=s.errors>0?"Some video sources did not respond.":s.requests.isEmpty()?
                    "This listing has no linked video or compatible source.":
                    "Catalog only. No matching video was returned by the sources checked ("+s.requests.size()+").";
                s.content.addView(h.label(why,15,Cinema.PAPER));
                if(s.errors>0)s.row("Retry","",()->{s.dialog.dismiss();resolve(type,id,title,year,true);});
                s.row("Watch free","Other movies with direct links",()->{s.dialog.dismiss();h.hub.free();});
                s.row("Use my video","Link a file for this title",()->{s.dialog.dismiss();h.chooseFile(title,key,year);});
                return;
            }
            String reason=s.errors>0?"A provider could not be reached. No other source returned a playable video.":
                "No enabled source returned a direct video for this title.";
            if(s.pending==0&&s.requests.isEmpty()){
                reason=h.addons.restricted()?"Built-in only is on. This title has no built-in video.":"No compatible stream add-on is installed for this title.";
            }
            if(SourceMatch.MOLE.equals(id))reason+=" The Netflix listing does not include a video file.";
            s.content.addView(h.label(reason,15,Cinema.PAPER),0);
            s.row("Manage providers","Install or refresh a trusted add-on",()->{s.dialog.dismiss();h.addons.manageInstalled();});
            if(h.addons.restricted())s.row("Source filter","Built-in only",()->{s.dialog.dismiss();h.addons.filter();});
        };
        List<JSONObject> subset=new ArrayList<>();
        List<String> labels=new ArrayList<>();
        java.util.function.BiConsumer<String,List<JSONObject>> merge=(provider,items)->{
            int added=0;
            for(JSONObject item:items){
                if(subset.size()>=20||added>=6)break;
                String link=item.optString("url");
                if(!s.seen.add(link))continue;
                int index=subset.size();subset.add(item);added++;
                String label=Protocol.streamLabel(item);
                labels.add(provider.substring(0,Math.min(48,provider.length()))+" · "+label);
                if(auto){s.found++;continue;}
                TextView row=s.row("▶   "+label,provider+"   ·   "+android.net.Uri.parse(link).getHost(),()->{
                    s.dialog.dismiss();h.addons.play(title,subset,labels,index);
                });
                s.content.removeView(row);s.content.addView(row,s.found);
                if(h.tv&&s.found==0)row.requestFocus();
                row.setOnLongClickListener(v->{h.add(title,link);h.toast("Saved to My media");return true;});
                s.found++;
            }
            if(auto&&!subset.isEmpty()&&s.found==added){
                // Briefly collect backup streams without waiting for slower providers.
                s.status.postDelayed(()->{
                    if(!s.dialog.isShowing()||h.isFinishing()||h.isDestroyed())return;
                    s.dialog.dismiss();
                    h.addons.play(title,subset,labels,0);
                },s.pending==0?0:300);
            }
        };
        if(type.equals("movie")&&year>0&&id.matches("tt[0-9]+")){
            s.run(()->LibraryFeed.lookup(title,year),items->merge.accept("Internet Archive",items));
        }
        for(String url:h.addons.installed()){
            if(!h.addons.enabled(url)||!h.addons.supports(url,type,id))continue;
            if(url.equals(Addons.demo)&&!id.equals("tfisintel"))continue;
            String provider=h.addons.name(url);
            s.run(()->Protocol.rows(Protocol.fetch(Protocol.endpoint(url,"stream",type,id)),"streams"),
                items->merge.accept(provider,items));
        }
        if(s.pending==0&&s.found==0)s.empty.run();
        if(auto){
            s.status.postDelayed(()->{
                if(s.opening&&s.dialog.isShowing()&&s.found==0){
                    s.dialog.dismiss();h.toast("Video lookup timed out. Try again.");
                }
            },15000);
            return;
        }
        s.row(file.isEmpty()?"Link a video file":"Replace linked video","Choose a file you can play on this device",()->{
            s.dialog.dismiss();h.chooseFile(title,key,year);
        });
        if(!file.isEmpty())s.row("Unlink file","Keeps the original video on your device",()->{
            h.db.edit().remove(key).apply();s.dialog.dismiss();h.render();
        });
        if(s.pending>0)s.status();
    }
    void search(String text){
        String q=text.trim();if(q.isEmpty()){h.toast("Enter a title");return;}
        Sheet s=new Sheet(q,"SEARCH ALL");
        for(Film f:h.films)if(Scout.clean(f.title).contains(Scout.clean(q))&&s.found<16){
            s.row(f.title,"My library   ·   "+h.info(f),()->h.play(f));s.found++;
        }
        String service=Channels.channel(q);
        for(JSONObject entry:h.hub.entries){
            if(!entry.optString("service").equals(service)&&!Scout.clean(entry.optString("name")).contains(Scout.clean(q)))continue;
            String id=entry.optString("id");
            if(!id.isEmpty()&&!s.seen.add(Discover.C+"|"+entry.optString("type")+"|"+id))continue;
            s.row(entry.optString("name"),entry.optString("service")+" · "+entry.optString("type"),()->h.hub.select(entry));s.found++;
        }
        JSONObject known=MovieSearch.offline(q);
        if(known!=null&&!s.seen.contains(Discover.C+"|movie|"+MovieSearch.ENE)){
            s.seen.add(Discover.C+"|movie|"+MovieSearch.ENE);
            s.row("ENE Repeat","Movie · 2026",()->title(Discover.C,"movie",known));s.found++;
        }
        catalog(s,Discover.C,"movie","top",MovieSearch.canonical(q),"Movies");
        catalog(s,Discover.C,"series","top",q,"Series");
        catalog(s,Discover.K,"anime","kitsu-anime-list",q,"Anime");
        if(!h.addons.restricted())for(String u:h.addons.installed()){
            if(u.equals(Addons.demo)||!h.addons.enabled(u))continue;
            s.run(()->Protocol.catalogs(Protocol.fetch(u)),cats->{
                for(JSONObject c:cats)if(Protocol.searchable(c)&&h.addons.enabled(u)&&h.addons.installed().contains(u))
                    catalog(s,u,c.optString("type"),c.optString("id"),q,h.addons.name(u));
            });
        }
    }
    void catalog(Sheet s,String u,String type,String cat,String q,String provider){
        s.run(()->Protocol.rows(Protocol.fetch(LibraryFeed.url(u,type,cat,"search="+Protocol.part(q),0)),"metas"),items->{
            int count=0;
            for(JSONObject o:items){
                String kind=type.equals("anime")?o.optString("type","series"):type;
                if(!s.seen.add(u+"|"+kind+"|"+o.optString("id")))continue;
                s.row(o.optString("name",o.optString("id")),provider+"   ·   "+o.optString("releaseInfo",kind),()->title(u,kind,o));
                s.found++;if(++count>=12)break;
            }
        });
    }
}
