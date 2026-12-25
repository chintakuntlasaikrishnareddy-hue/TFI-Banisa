package app.tfibanisa;

import android.app.AlertDialog;
import android.text.InputType;
import android.widget.EditText;
import java.util.*;
import java.util.concurrent.*;
import org.json.*;

final class Addons {
    final Cinema host;
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    static final String demo="https://raw.githubusercontent.com/chintakuntlasaikrishnareddy-hue/TFI-Banisa/main/sample/manifest.json";
    Addons(Cinema h){host=h;}
    interface Action {void accept(JSONObject response)throws Exception;}
    void request(String url,Action action){
        AlertDialog wait=new AlertDialog.Builder(host).setMessage("Loading add-on…").setNegativeButton("Cancel",null).show();
        Future<?> pending=worker.submit(()->{
            JSONObject result=null;
            try{result=Protocol.fetch(url);}catch(Exception ignored){}
            final JSONObject response=result;
            host.runOnUiThread(()->{
                if(host.isDestroyed()||host.isFinishing()||!wait.isShowing())return;
                wait.dismiss();
                try{
                    if(response==null)throw new Exception();
                    action.accept(response);
                }catch(Exception e){host.toast("Could not load compatible JSON. Check the provider and connection.");}
            });
        });
        wait.setOnCancelListener(d->pending.cancel(true));
        wait.getButton(-2).setOnClickListener(v->wait.cancel());
    }
    Set<String> installed(){return new TreeSet<>(host.db.getStringSet("providers",Collections.emptySet()));}
    String name(String url){return host.db.getString("provider:"+url,"Provider");}
    boolean restricted(){return host.db.getBoolean("builtinsOnly",true);}
    void filter(){
        new AlertDialog.Builder(host).setTitle("Source filter")
          .setMessage("Built-in only disables custom add-ons. It cannot verify licensing or inspect your own files and imported links.")
          .setSingleChoiceItems(new String[]{"Built-in only","Allow manually installed add-ons"},restricted()?0:1,(dialog,i)->{
             host.db.edit().putBoolean("builtinsOnly",i==0).apply();dialog.dismiss();menu();
          }).show();
    }
    boolean enabled(String u){return !host.db.getBoolean("disabled:"+u,false)&&(!restricted()||demo.equals(u));}
    boolean supports(String url,String type,String id){
        if(!enabled(url)||!host.db.getBoolean("streams:"+url,false))return false;
        String rules=host.db.getString("rules:"+url,"");
        if(rules.isEmpty())return true;
        try{return Channels.supports(new JSONObject(rules),type,id);}catch(Exception e){return false;}
    }
    void menu(){
        Browse.Sheet sheet=host.browser.new Sheet("Add-ons","LIBRARY & SOURCES");
        sheet.row("1080p playback check","Two Distant Figures · 5 seconds · Uses data",()->{
            host.startActivity(new android.content.Intent(host,Screen.class)
                .putExtra("check",true).putExtra("fullHd",true).putExtra("key","diagnostic")
                .putExtra("url",Film.fullHdSample().url));
        });
        sheet.row("Playback check","Simulate a failed source, then play Missamma · Uses data",()->{
            for(Film film:Film.collection())if(film.artwork.equals("teMiss.jpg")){
                String backup=film.url.replace(".480p.vp9.",".240p.vp9.");
                host.startActivity(new android.content.Intent(host,Screen.class)
                    .putExtra("check",true).putExtra("key","diagnostic")
                    .putExtra("url","asset:///missing-test-video.mp4")
                    .putExtra("variants",new String[]{film.url,backup})
                    .putExtra("qualities",new String[]{"480p","240p"}));
                return;
            }
        });
        sheet.row("Watch free","Direct videos · Full films and shorts",host.hub::free);
        sheet.row("Platform directory","Curated picks · 10 services",host.hub::directory);
        sheet.row("TVmaze","Global episode schedule",()->host.hub.day(java.time.LocalDate.now()));
        sheet.row("Cinemeta","Movies and series",()->host.discover.list("Cinemeta",new String[]{"Films","Series","Animation","Year"},j->host.discover.choose(new int[]{0,1,5,6}[j])));
        sheet.row("Kitsu","Anime and animated films",()->host.discover.choose(2));
        sheet.row("Internet Archive","Public-domain film catalog",()->host.discover.choose(8));
        sheet.row("Classic cartoons","Internet Archive",()->host.discover.choose(9));
        sheet.row("TFI trailers","Blender Foundation",()->inspect(demo,true));
        sheet.row("Install or manage providers",installed().size()+" installed",()->{sheet.dialog.dismiss();manageInstalled();});
        sheet.row("Source filter",restricted()?"Built-in only":"Custom allowed",()->{sheet.dialog.dismiss();filter();});
        for(String url:installed()){
            String state=enabled(url)?"Enabled":"Inactive";
            sheet.row(name(url),state+"   ·   "+(host.db.getBoolean("streams:"+url,false)?"Streams":"Catalog"),()->{sheet.dialog.dismiss();manage(url);});
        }
    }
    void manageInstalled(){
        List<String> urls=new ArrayList<>(installed());
        List<String> labels=new ArrayList<>(Arrays.asList("Install manifest URL","Try TFI trailers","How it works"));
        for(String u:urls)labels.add(name(u)+"  ·  "+android.net.Uri.parse(u).getHost());
        new AlertDialog.Builder(host).setTitle("Add-ons").setItems(labels.toArray(new String[0]),(d,i)->{
            if(i==0){
                EditText field=new EditText(host);field.setHint("https://…/manifest.json");
                field.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
                new AlertDialog.Builder(host).setTitle("Trusted HTTPS manifest").setView(field)
                  .setMessage("Only use trusted sources. The provider receives your IP and requested IDs. Avoid private tokens.")
                  .setPositiveButton("Check",(a,b)->inspect(field.getText().toString().trim(),false)).setNegativeButton("Cancel",null).show();
            }else if(i==1)inspect(demo,installed().contains(demo));
            else if(i==2)new AlertDialog.Builder(host).setTitle("From catalog to player")
              .setMessage("Install a JSON manifest. Choose a catalog, then a movie or episode. Select a provider with a direct HTTPS stream. Some catalogs only list titles. TV and phone share the same controls.")
              .setPositiveButton("OK",null).show();
            else manage(urls.get(i-3));
        }).show();
    }
    void manage(String u){
        new AlertDialog.Builder(host).setTitle(name(u)).setItems(new String[]{"Browse / refresh",host.db.getBoolean("disabled:"+u,false)?"Enable":"Disable","Remove add-on"},(d,i)->{
            if(i==0)inspect(u,true);
            else if(i==1){
                host.db.edit().putBoolean("disabled:"+u,!host.db.getBoolean("disabled:"+u,false)).apply();menu();
            }
            else{
                Set<String> urls=installed();urls.remove(u);
                host.db.edit().putStringSet("providers",urls).remove("provider:"+u).remove("streams:"+u).remove("disabled:"+u).remove("rules:"+u).apply();
                host.toast("Add-on removed");menu();
            }
        }).show();
    }
    void inspect(String url,boolean known){
        try{Protocol.base(url);}catch(Exception e){host.toast("Use a direct HTTPS /manifest.json URL");return;}
        if(restricted()&&!url.equals(demo)){
            new AlertDialog.Builder(host).setTitle("Allow custom sources?")
              .setMessage("This enables all installed add-ons. They can receive searches and title IDs. Continue only with trusted providers.")
              .setPositiveButton("Allow and check",(d,i)->{host.db.edit().putBoolean("builtinsOnly",false).apply();inspect(url,known);})
              .setNegativeButton("Cancel",null).show();return;
        }
        request(url,m->{
            String title=m.getString("name");
            if(m.getString("id").isEmpty()||title.trim().isEmpty()||title.length()>100)throw new Exception();
            List<JSONObject> cats=Protocol.catalogs(m);
            boolean streams=Protocol.streams(m);
            if(cats.isEmpty()&&!streams){host.toast("No compatible resources");return;}
            JSONObject rules=new JSONObject(m,new String[]{"resources","types","idPrefixes"});
            Runnable commit=()->{
                Set<String> urls=installed();urls.add(url);
                host.db.edit().putStringSet("providers",urls).putString("provider:"+url,title)
                    .putBoolean("streams:"+url,streams).putString("rules:"+url,rules.toString()).apply();
                catalogs(url,cats);
            };
            if(known){commit.run();return;}
            new AlertDialog.Builder(host).setTitle(title).setMessage(android.net.Uri.parse(url).getHost()+"\n"+cats.size()+" catalogs"+(streams?" · stream lookup":"")+"\nAvailable to all local profiles.")
                .setPositiveButton("Install",(d,i)->commit.run()).setNegativeButton("Cancel",null).show();
        });
    }
    void catalogs(String url,List<JSONObject> cats){
        if(cats.isEmpty()){host.toast("Stream provider ready. Browse an installed catalog to use it.");return;}
        List<String> labels=new ArrayList<>();
        for(JSONObject c:cats)labels.add(c.optString("name",c.optString("id"))+" · "+c.optString("type"));
        new AlertDialog.Builder(host).setTitle(name(url)).setItems(labels.toArray(new String[0]),(d,i)->{
            JSONObject c=cats.get(i);
            String type=c.optString("type");
            resource(url,"catalog",type,c.optString("id"),r->{
                List<JSONObject> rows=Protocol.rows(r,"metas");
                show(url,type,rows,labels.get(i),false);
            });
        }).show();
    }
    void resource(String url,String kind,String type,String id,Action action){
        try{request(Protocol.endpoint(url,kind,type,id),action);}
        catch(Exception e){host.toast("Invalid provider identifier");}
    }
    void show(String url,String type,List<JSONObject> rows,String heading,boolean episode){
        if(rows.isEmpty()){host.toast("No titles returned");return;}
        if(episode){host.browser.episodes(heading,rows);return;}
        host.discover.show(heading,rows,url,type,null);
    }
    void providers(String type,String id,String title){
        host.browser.sources(type,id,title);
    }
    void play(String title,List<JSONObject> links,List<String> labels,int j){
        String[] subsByUrl=new String[links.size()];
        String[] variants=new String[links.size()],qualities=new String[links.size()];
        for(int k=0;k<links.size();k++){
            variants[k]=links.get(k).optString("url");
            qualities[k]=labels.get(k);
            subsByUrl[k]=caption(links.get(k));

        }
        host.play(new Film(title,"",0,variants[j],subsByUrl[j]),variants,qualities,subsByUrl);
    }
    String caption(JSONObject item){
        String caption="";
        org.json.JSONArray subs=item.optJSONArray("subtitles");
        if(subs!=null)for(int n=0;n<subs.length();n++){
            try{
                String link=subs.getJSONObject(n).getString("url");
                Protocol.checked(link);
                String path=android.net.Uri.parse(link).getPath().toLowerCase(java.util.Locale.ROOT);
                if(path.endsWith(".vtt")||path.endsWith(".srt")){caption=link;break;}
            }catch(Exception ignored){}
        }
        return caption;
    }
}
