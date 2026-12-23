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
    void menu(){
        host.discover.list("Add-ons",new String[]{"Cinemeta · movies and series","Kitsu · anime","Internet Archive · films","Internet Archive · cartoons","TFI trailers","Install or manage providers","Source filter · "+(restricted()?"Built-in only":"Custom allowed")},i->{
            if(i==0)host.discover.list("Cinemeta",new String[]{"Latest films","Popular series","Animated films","Year"},j->host.discover.choose(new int[]{0,1,5,6}[j]));
            else if(i<=3)host.discover.choose(new int[]{0,2,8,9}[i]);
            else if(i==4)inspect(demo,true);else if(i==6)filter();else manageInstalled();
        });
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
        new AlertDialog.Builder(host).setTitle(name(u)).setItems(new String[]{"Browse / refresh","Remove add-on"},(d,i)->{
            if(i==0)inspect(u,true);
            else{
                Set<String> urls=installed();urls.remove(u);
                host.db.edit().putStringSet("providers",urls).remove("provider:"+u).remove("streams:"+u).apply();
                host.toast("Add-on removed");menu();
            }
        }).show();
    }
    void inspect(String url,boolean known){
        if(restricted()&&!url.equals(demo)){host.toast("Custom add-ons disabled in Source filter");return;}
        try{Protocol.base(url);}catch(Exception e){host.toast("Use a direct HTTPS /manifest.json URL");return;}
        request(url,m->{
            String title=m.getString("name");
            if(m.getString("id").isEmpty()||title.trim().isEmpty()||title.length()>100)throw new Exception();
            List<JSONObject> cats=Protocol.catalogs(m);
            boolean streams=Protocol.streams(m);
            if(cats.isEmpty()&&!streams){host.toast("No compatible resources");return;}
            Runnable commit=()->{
                Set<String> urls=installed();urls.add(url);
                host.db.edit().putStringSet("providers",urls).putString("provider:"+url,title)
                    .putBoolean("streams:"+url,streams).apply();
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
        List<String> titles=new ArrayList<>();
        for(JSONObject o:rows)titles.add((episode?"S"+o.optInt("season")+" E"+o.optInt("episode")+"  ":"")+
            o.optString("name",o.optString("title",o.optString("id"))));
        new AlertDialog.Builder(host).setTitle(heading).setItems(titles.toArray(new String[0]),(d,i)->{
            String id=rows.get(i).optString("id"),title=titles.get(i);
            if("series".equals(type)&&!episode)
                resource(url,"meta",type,id,r->show(url,type,Protocol.rows(r.getJSONObject("meta"),"videos"),title,true));
            else providers(type,id,episode?heading+" · "+title:title);
        }).show();
    }
    void providers(String type,String id,String title){
        List<String> sources=new ArrayList<>(),names=new ArrayList<>();
        for(String u:installed())if((!restricted()||demo.equals(u))&&(!demo.equals(u)||"tfisintel".equals(id))&&host.db.getBoolean("streams:"+u,false)){
            sources.add(u);names.add(name(u)+" · "+android.net.Uri.parse(u).getHost());
        }
        if(sources.isEmpty()){host.toast("Install a compatible stream provider first");return;}
        new AlertDialog.Builder(host).setTitle("Choose provider · "+title).setItems(names.toArray(new String[0]),(d,i)->
            resource(sources.get(i),"stream",type,id,r->{
                List<JSONObject> links=Protocol.rows(r,"streams");
                if(links.isEmpty()){host.toast("No direct HTTPS streams available");return;}
                List<String> labels=new ArrayList<>();
                for(JSONObject item:links)labels.add(item.optString("name","Stream")+"  "+item.optString("title",item.optString("description",""))+"\n"+android.net.Uri.parse(item.optString("url")).getHost());
                labels.add("Save a stream to My media…");
                new AlertDialog.Builder(host).setTitle("Play · "+title).setItems(labels.toArray(new String[0]),(a,j)->{
                    if(j<links.size()){
                        String[] variants=new String[links.size()],qualities=new String[links.size()];
                        for(int k=0;k<links.size();k++){
                            variants[k]=links.get(k).optString("url");
                            qualities[k]=labels.get(k);
                        }
                        String caption="";
                        org.json.JSONArray subs=links.get(j).optJSONArray("subtitles");
                        if(subs!=null)for(int n=0;n<subs.length();n++){
                            try{
                                String link=subs.getJSONObject(n).getString("url");
                                Protocol.checked(link);
                                String path=android.net.Uri.parse(link).getPath().toLowerCase(java.util.Locale.ROOT);
                                if(path.endsWith(".vtt")||path.endsWith(".srt")){caption=link;break;}
                            }catch(Exception ignored){}
                        }
                        host.play(new Film(title,"",0,variants[j],caption),variants,qualities);
                    }else{
                        String[] choices=labels.subList(0,links.size()).toArray(new String[0]);
                        new AlertDialog.Builder(host).setTitle("Save · "+title).setItems(choices,
                            (dialog,index)->host.add(title,links.get(index).optString("url"))).show();
                    }
                }).show();
            })).show();
    }
}
