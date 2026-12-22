package app.tfibanisa;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.speech.RecognizerIntent;
import android.text.*;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;
import org.json.*;

public class Cinema extends Activity {
    static final int PAPER=0xfffff3dc, ORANGE=0xffff704a, DARK=0xff110f14, MUTED=0xffbbb5b3;
    final Addons addons=new Addons(this);
    protected void onDestroy(){addons.worker.shutdownNow();super.onDestroy();}
    boolean tv;
    int mode,profile,limit=40;
    SharedPreferences db;
    LinearLayout panel;
    ScrollView scroll;
    EditText query;
    List<Film> films=new ArrayList<>();
    String[] tabs={"Discover","For you","Saved","Resume","Playable"};
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    LinearLayout stack(boolean horizontal){
        LinearLayout v=new LinearLayout(this);
        v.setOrientation(horizontal?0:1);
        return v;
    }
    TextView label(String s,int size,int color){
        TextView v=new TextView(this);
        v.setText(s);v.setTextSize(size);v.setTextColor(color);
        v.setTypeface(Typeface.create("sans-serif-medium",0));
        v.setPadding(dp(4),dp(4),dp(4),dp(5));
        return v;
    }
    GradientDrawable shape(int color,int stroke){
        GradientDrawable g=new GradientDrawable();
        g.setCornerRadius(dp(12)); g.setColor(color);
        if(stroke!=0)g.setStroke(dp(3),stroke);
        return g;
    }
    void focus(View v,int color){
        StateListDrawable states=new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed},shape(0x50ffffff,PAPER));
        states.addState(new int[]{android.R.attr.state_focused},shape(0x38ffffff,0xffffdd8b));
        states.addState(new int[]{},shape(color,0));
        v.setFocusable(true);v.setBackground(states);
    }
    TextView button(String s,Runnable action){
        TextView b=label(s,14,PAPER);
        b.setGravity(Gravity.CENTER);b.setMinHeight(dp(46));
        b.setPadding(dp(13),0,dp(13),0);
        focus(b,0xff27252b);b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams l=new LinearLayout.LayoutParams(-2,-2);
        l.setMargins(dp(3),dp(3),dp(3),dp(3)); b.setLayoutParams(l);
        return b;
    }
    void toast(String message){Toast.makeText(this,message,Toast.LENGTH_LONG).show();}
    String key(String field,Film f){return profile+":"+field+":"+f.id();}
    boolean saved(Film f){return db.getBoolean(key("save",f),false);}
    int position(Film f){return db.getInt(key("pos",f),0);}
    void load(){
        films.clear();
        try{
            films.addAll(Film.read(db.getString("local","[]"),true));
            films.addAll(Film.read(db.getString("catalog","[]"),false));
        }catch(Exception e){toast("Could not load imported library");}
        films.addAll(Film.collection());
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);
        db=getSharedPreferences("shelf",0);profile=db.getInt("profile",1);
        tv=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_TYPE_MASK)==Configuration.UI_MODE_TYPE_TELEVISION;
        load();
        LinearLayout root=stack(false);
        root.setBackgroundColor(DARK);
        int edge=dp(tv?36:13);
        root.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(edge,Math.max(dp(tv?18:7),in.getSystemWindowInsetTop()),edge,
              Math.max(dp(tv?15:0),in.getSystemWindowInsetBottom()));
            return in;
        });
        LinearLayout head=stack(true);head.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand=label("TFI Banisa",tv?30:23,ORANGE);
        brand.setTypeface(Typeface.SERIF,Typeface.BOLD_ITALIC);
        head.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
        head.addView(button("+ Media",this::sources));
        head.addView(button("P"+profile,()->{
            db.edit().putInt("profile",profile%3+1).apply();recreate();
        }));
        root.addView(head);
        LinearLayout search=stack(true);search.setGravity(Gravity.CENTER_VERTICAL);
        query=new EditText(this);query.setSingleLine();query.setTextSize(15);
        query.setHint("Title, actor or mood…");query.setHintTextColor(MUTED);
        query.setTextColor(PAPER);query.setPadding(dp(13),0,dp(10),0);
        query.setBackground(shape(0xff211f26,0));
        query.setOnFocusChangeListener((v,on)->v.setBackground(shape(0xff211f26,on?ORANGE:0)));
        search.addView(query,new LinearLayout.LayoutParams(0,dp(46),1));
        search.addView(button("Voice",()->launch(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM),3)));
        search.addView(button("Web",()->web(query.getText().toString())));
        root.addView(search);
        LinearLayout body=stack(tv);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        LinearLayout menu=stack(!tv);
        if(tv)body.addView(menu,new LinearLayout.LayoutParams(dp(138),-1));
        else{
            HorizontalScrollView h=new HorizontalScrollView(this);h.addView(menu);
            h.setHorizontalScrollBarEnabled(false);body.addView(h,new LinearLayout.LayoutParams(-1,-2));
        }
        for(int i=0;i<tabs.length;i++){
            int id=i;
            TextView b=button(tabs[i],()->{
                mode=id;limit=40;
                for(int j=0;j<menu.getChildCount();j++)
                    ((TextView)menu.getChildAt(j)).setTextColor(j==(id==0?0:id+1)?ORANGE:PAPER);
                render();
            });
            if(i==0)b.setTextColor(ORANGE);
            menu.addView(b);
            if(i==0)menu.addView(button("Add-ons",addons::menu));
        }
        scroll=new ScrollView(this);panel=stack(false);
        scroll.addView(panel,new ScrollView.LayoutParams(-1,-2));
        body.addView(scroll,new LinearLayout.LayoutParams(tv?0:-1,tv?-1:0,1));
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){limit=40;render();}
        });
        setContentView(root);
        if(tv)menu.getChildAt(0).requestFocus();
    }
    protected void onResume(){super.onResume();render();}
    void render(){
        String q=Scout.clean(query.getText().toString()), mood=Scout.mood(q);
        List<Film> choices=new ArrayList<>(), favorites=new ArrayList<>();
        for(Film f:films)if(saved(f)||position(f)>0)favorites.add(f);
        Map<Film,Double> scores=new HashMap<>();
        for(Film f:films){
            if((mode==2&&!saved(f))||(mode==3&&position(f)==0)||(mode==4&&f.url.isEmpty())
                ||(mode==1&&favorites.contains(f)))continue;
            double score=Scout.score(f.title,f.tags+" "+f.year,q,mood);
            if(score==0)continue;
            if(mode==1)for(int j=0;j<Math.min(16,favorites.size());j++)score+=Scout.similarity(favorites.get(j).tags,f.tags);
            scores.put(f,score);choices.add(f);
        }
        choices.sort((a,b)->Double.compare(scores.get(b),scores.get(a)));
        panel.removeAllViews();scroll.scrollTo(0,0);
        String caption=mode==1?(favorites.isEmpty()?"Save a film to tune your picks":"Based on saved and unfinished films"):
            !mood.isEmpty()?"Mood match   /   "+mood:tabs[mode]+"   /   "+choices.size()+" titles";
        panel.addView(label(caption,14,MUTED));
        if(choices.isEmpty())panel.addView(label("No matches here. Try Discover, clear search or add media.",17,PAPER));
        int cols=tv?4:getResources().getConfiguration().screenWidthDp>=600?3:2;
        LinearLayout row=null;
        for(int i=0;i<Math.min(limit,choices.size());i++){
            boolean feature=i==0&&mode==0&&q.isEmpty();
            if(row==null){row=stack(true);panel.addView(row,new LinearLayout.LayoutParams(-1,-2));}
            Film f=choices.get(i);
            FrameLayout tile=new FrameLayout(this);
            tile.addView(new Poster(this,f.title),new FrameLayout.LayoutParams(-1,-1));
            LinearLayout copy=stack(false);copy.setGravity(Gravity.BOTTOM);
            copy.setPadding(dp(9),dp(6),dp(9),dp(8));
            if(feature)copy.addView(label("THE MARQUEE     /     01",11,PAPER));
            TextView name=label(f.title,feature?30:18,PAPER);
            name.setTypeface(Typeface.SERIF,Typeface.BOLD);name.setMaxLines(2);
            name.setEllipsize(TextUtils.TruncateAt.END);copy.addView(name);
            String info=(saved(f)?"★  ":"")+(f.year>0?f.year+"   ":"")+
              (f.url.isEmpty()?"Explore":position(f)>0?"Resume":"Play");
            copy.addView(label(info,12,PAPER));
            tile.addView(copy,new FrameLayout.LayoutParams(-1,-1));
            focus(tile,0);tile.setClipToOutline(true);
            Drawable selector=tile.getBackground();tile.setBackground(shape(0,0));tile.setForeground(selector);
            tile.setOnClickListener(v->details(f));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(feature?180:tv?149:178),1);
            lp.setMargins(dp(4),dp(4),dp(4),dp(5));row.addView(tile,lp);
            if(feature||row.getChildCount()==cols)row=null;
        }
        if(row!=null)while(row.getChildCount()<cols)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        if(limit<choices.size())panel.addView(button("Show 40 more",()->{
            int y=scroll.getScrollY();limit+=40;render();
            scroll.post(()->scroll.scrollTo(0,y));
        }));
    }
    void play(Film f){
        startActivity(new Intent(this,Screen.class).putExtra("url",f.url).putExtra("sub",f.sub).putExtra("key",key("pos",f)));
    }
    void details(Film f){
        String[] options={f.url.isEmpty()?"Search official trailer":position(f)>0?"Resume playback":"Play",
            saved(f)?"Remove from saved":"Save for later","Find similar","Where to watch", "Clear progress"};
        new AlertDialog.Builder(this).setTitle(f.title+"\n"+f.tags).setItems(options,(d,i)->{
            switch(i){
            case 0:
                if(f.url.isEmpty())external("https://www.youtube.com/results?search_query=",f.title+" Telugu official trailer");
                else play(f);
                break;
            case 1:db.edit().putBoolean(key("save",f),!saved(f)).apply();render();break;
            case 2:
                List<Film> related=new ArrayList<>(films);related.remove(f);
                related.sort((a,b)->Double.compare(Scout.similarity(f.tags,b.tags),Scout.similarity(f.tags,a.tags)));
                String[] names=new String[Math.min(6,related.size())];
                for(int j=0;j<names.length;j++)names[j]=related.get(j).title;
                new AlertDialog.Builder(this).setTitle("Similar to "+f.title).setItems(names,(a,j)->details(related.get(j))).show();break;
            case 3:external("https://www.google.com/search?q=",f.title+" "+(f.year>0?f.year:"")+" official streaming India");break;
            case 4:db.edit().remove(key("pos",f)).apply();render();break;
            }
        }).show();
    }
    void launch(Intent intent,int id){
        try{startActivityForResult(intent,id);}catch(ActivityNotFoundException e){toast("No compatible app installed on this device");}
    }
    void external(String base,String text){launch(new Intent(Intent.ACTION_VIEW,Uri.parse(base+Uri.encode(text))),8);}
    void web(String text){
        if(text.trim().isEmpty()){toast("Enter a title first");return;}
        new AlertDialog.Builder(this).setTitle("Search outside TFI Banisa")
          .setItems(new String[]{"YouTube · official trailers","Google · streaming services","IMDb · cast and titles"},
            (d,i)->external(new String[]{"https://www.youtube.com/results?search_query=","https://www.google.com/search?q=","https://www.imdb.com/find/?q="}[i],
              text+new String[]{" official trailer"," official streaming India",""}[i])).show();
    }
    void sources(){
        new AlertDialog.Builder(this).setTitle("Your media · shared across profiles")
          .setItems(new String[]{"Open video file","Add HTTPS stream","Replace JSON catalog","Clear imported media and history"},(d,i)->{
            if(i==1){
                LinearLayout form=stack(false);
                EditText name=new EditText(this),url=new EditText(this);
                name.setHint("Title");url.setHint("https://…");form.addView(name);form.addView(url);
                new AlertDialog.Builder(this).setTitle("Add a stream you can use").setView(form)
                  .setPositiveButton("Save",(a,b)->{
                    String link=url.getText().toString().trim();
                    if(link.startsWith("https://"))add(name.getText().toString(),link);
                    else toast("An HTTPS URL is required");
                  }).setNegativeButton("Cancel",null).show();
            }else if(i==3){
                new AlertDialog.Builder(this).setMessage("Remove all imports, saved titles and progress for all three profiles?")
                  .setPositiveButton("Clear all",(a,b)->{db.edit().clear().apply();recreate();}).setNegativeButton("Cancel",null).show();
            }else launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType(i==0?"video/*":"*/*").addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),i==0?1:2);
          }).show();
    }
    void add(String title,String url){
        try{
            JSONArray a=new JSONArray(db.getString("local","[]"));
            a.put(new JSONObject().put("title",title).put("url",url));
            Film.read(a.toString(),true);
            db.edit().putString("local",a.toString()).apply();load();render();toast("Added to Playable");
        }catch(Exception e){toast("Check the title or library size");}
    }
    protected void onActivityResult(int id,int result,Intent data){
        super.onActivityResult(id,result,data);
        if(result!=RESULT_OK||data==null)return;
        if(id==3){
            ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(words!=null&&!words.isEmpty())query.setText(words.get(0));return;
        }
        Uri uri=data.getData();if(uri==null||!"content".equals(uri.getScheme()))return;
        if(id==1){
            try{getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);}
            catch(SecurityException e){toast("Reopen the file if its permission expires");}
            String name=uri.getLastPathSegment();
            try(android.database.Cursor c=getContentResolver().query(uri,new String[]{"_display_name"},null,null,null)){
                if(c!=null&&c.moveToFirst())name=c.getString(0);
            }catch(Exception ignored){}
            add(name==null?"Local video":name,uri.toString());
        }
        if(id==2)new Thread(()->{
            try(InputStream in=getContentResolver().openInputStream(uri)){
                ByteArrayOutputStream bytes=new ByteArrayOutputStream();
                byte[] buf=new byte[4096];int n;
                while((n=in.read(buf))!=-1){if(bytes.size()+n>512000)throw new IOException();bytes.write(buf,0,n);}
                String json=bytes.toString("UTF-8");Film.read(json,false);
                runOnUiThread(()->{if(!isDestroyed()){db.edit().putString("catalog",json).apply();load();render();toast("Catalog loaded");}});
            }catch(Exception e){runOnUiThread(()->toast("Cannot load catalog. Check JSON, HTTPS and 500 KB limit."));}
        }).start();
    }
}
