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
    static final int PAPER=0xfffff3dc, GOLD=0xfff4d391, DARK=0xff0b0c10, MUTED=0xffaaaab4;
    final Addons addons=new Addons(this);
    final Browse browser=new Browse(this);
    final Discover discover=new Discover(this);
    protected void onDestroy(){cancelLookup();browser.pool.shutdownNow();discover.images.shutdownNow();addons.worker.shutdownNow();super.onDestroy();}
    boolean tv;
    Hub hub;
    int mode,profile,limit=40;
    SharedPreferences db;
    LinearLayout panel;
    ScrollView scroll;
    EditText query;
    List<Film> films=new ArrayList<>();
    String[] tabs={"Home","For you","Saved","Resume","Add-ons"};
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
        g.setCornerRadius(dp(22)); g.setColor(color);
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
        if(state!=null){
            fileTitle=state.getString("fileTitle");fileKey=state.getString("fileKey");fileYear=state.getInt("fileYear");
        }
        db=getSharedPreferences("shelf",0);profile=db.getInt("profile",1);
        tv=(getResources().getConfiguration().uiMode&Configuration.UI_MODE_TYPE_MASK)==Configuration.UI_MODE_TYPE_TELEVISION;
        if(!Session.valid()){Session.lock(this);return;}
        hub=new Hub(this);load();
        LinearLayout root=stack(false);
        root.setBackgroundColor(DARK);
        root.setOnApplyWindowInsetsListener((v,in)->{
            v.setPadding(tv?dp(26):in.getSystemWindowInsetLeft(),Math.max(tv?dp(14):0,in.getSystemWindowInsetTop()),
                tv?dp(26):in.getSystemWindowInsetRight(),Math.max(tv?dp(14):0,in.getSystemWindowInsetBottom()));
            return in;
        });
        LinearLayout head=stack(true);head.setGravity(Gravity.CENTER_VERTICAL);
        head.setPadding(dp(17),0,dp(14),0);
        ImageView logo=new ImageView(this);logo.setImageResource(icon("monogram"));
        logo.setContentDescription("TFI Banisa");head.addView(logo,dp(66),dp(33));
        head.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        head.addView(tool("search","Search",()->toggleSearch()));
        head.addView(tool("plus","Add media",this::sources));
        Profiles profiles=new Profiles(this);
        TextView user=profiles.face(profile,42);user.setFocusable(true);
        user.setOnClickListener(v->profiles.open());
        user.setContentDescription("Profiles · "+profiles.name(profile));
        head.addView(user,dp(42),dp(42));root.addView(head,-1,dp(60));
        search=stack(true);search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(dp(14),0,dp(12),0);
        query=new EditText(this);query.setSingleLine();query.setTextSize(15);
        query.setHint("Search movies online…");query.setHintTextColor(MUTED);
        query.setTextColor(PAPER);query.setPadding(dp(13),0,dp(10),0);
        query.setBackground(shape(0xff211f26,0));
        query.setOnFocusChangeListener((v,on)->v.setBackground(shape(0xff211f26,on?GOLD:0)));
        search.addView(query,new LinearLayout.LayoutParams(0,dp(46),1));
        search.addView(button("Voice",()->launch(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM),3)));
        search.addView(button("Close",this::toggleSearch));
        root.addView(search);search.setVisibility(View.GONE);
        LinearLayout body=stack(tv);root.addView(body,new LinearLayout.LayoutParams(-1,0,1));
        menu=stack(!tv);menu.setBackgroundColor(0xff101116);
        if(tv)body.addView(menu,new LinearLayout.LayoutParams(dp(98),-1));
        String[] icons={"home","picks","saved","resume","addons"};
        for(int i=0;i<tabs.length;i++){
            final int id=i;
            LinearLayout item=stack(false);item.setGravity(Gravity.CENTER);
            item.addView(symbol(icons[i]),dp(22),dp(22));
            item.addView(label(tabs[i],11,MUTED));
            focus(item,0);item.setOnClickListener(v->{
                if(id==4){addons.menu();return;}
                if(search.getVisibility()==View.VISIBLE)toggleSearch();
                mode=id;limit=40;highlight();render();scroll.scrollTo(0,0);
            });
            menu.addView(item,tv?new LinearLayout.LayoutParams(-1,dp(64)):new LinearLayout.LayoutParams(0,-1,1));
        }
        highlight();
        scroll=new ScrollView(this);panel=stack(false);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.addView(panel,new ScrollView.LayoutParams(-1,-2));
        body.addView(scroll,new LinearLayout.LayoutParams(tv?0:-1,tv?-1:0,1));
        if(!tv)body.addView(menu,-1,dp(66));
        query.setImeOptions(android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH);
        query.setOnEditorActionListener((input,action,event)->{
            String service=Channels.channel(query.getText().toString());
            if(!service.isEmpty()){
                ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
                hub.open(service);return true;
            }
            if(MovieSearch.repeat(query.getText().toString())){
                ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
                browser.title(Discover.C,"movie",MovieSearch.offline(query.getText().toString()));return true;
            }
            if(isMole(query.getText().toString())){mole();return true;}
            if(query.getText().toString().replace(" ","").matches("(?i)appletv[+]?")){
                ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
                discover.platform(0);return true;
            }
            if(action==android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH||action==android.view.inputmethod.EditorInfo.IME_NULL){
                ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
                browser.search(query.getText().toString());return true;
            }
            return false;
        });
        query.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int a,int b,int c){}
            public void onTextChanged(CharSequence s,int a,int b,int c){}
            public void afterTextChanged(Editable s){limit=40;render();}
        });
        setContentView(root);
        if(tv)menu.getChildAt(0).requestFocus();
    }
    final android.os.Handler authTimer=new android.os.Handler(android.os.Looper.getMainLooper());
    final Runnable heartbeat=new Runnable(){public void run(){Cloud.check(Cinema.this);authTimer.postDelayed(this,60000);}};
    protected void onStart(){super.onStart();Session.entered();authTimer.postDelayed(heartbeat,60000);}
    protected void onResume(){
        super.onResume();
        if(isFinishing())return;
        if(!Session.valid()){Session.lock(this);return;}
        Session.active();Cloud.check(this);render();
    }
    protected void onStop(){authTimer.removeCallbacks(heartbeat);super.onStop();Session.left();}
    static boolean isMole(String text){
        String q=Scout.clean(text).replace(" ","");
        return q.equals("om")||q.equals("operationmole")||q.equals("omoperationmole");
    }
    void mole(){browser.sources("movie",SourceMatch.MOLE,"O.M. Operation Mole",2026);}
    String fileTitle,fileKey;
    int fileYear;
    void chooseFile(String title,String key,int year){
        fileTitle=title;fileKey=key;fileYear=year;
        launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("video/*").addCategory(Intent.CATEGORY_OPENABLE)
           .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION),74);
    }
    protected void onSaveInstanceState(Bundle state){
        super.onSaveInstanceState(state);
        state.putString("fileTitle",fileTitle);state.putString("fileKey",fileKey);state.putInt("fileYear",fileYear);
    }
    void multiAudio(){
        for(Film film:films)if(film.artwork.equals("big-buck-bunny.webp")){
            play(film);return;
        }
        toast("Movie unavailable");
    }
    void browse(boolean searching){
        HorizontalScrollView bar=new HorizontalScrollView(this);bar.setHorizontalScrollBarEnabled(false);
        LinearLayout row=stack(true);row.setPadding(dp(12),dp(6),dp(12),dp(4));
        String term=query.getText().toString().trim().replace(" ","");
        String channel=Channels.channel(term);
        if(searching&&!channel.isEmpty()){
            panel.addView(button(channel+"   ·   Browse catalog   ›",()->hub.open(channel)));return;
        }
        if(searching&&isMole(term)){
            panel.addView(button("O.M. Operation Mole   ·   Check availability   ›",this::mole));return;
        }
        if(searching&&(term.equalsIgnoreCase("appletv")||term.equalsIgnoreCase("appletv+"))){
            TextView direct=button("Apple TV   ·   Browse films & series   ›",()->discover.platform(0));
            direct.setTextColor(GOLD);panel.addView(direct);return;
        }
        if(searching&&!term.isEmpty()){
            TextView all=button("Search all   ›",()->browser.search(query.getText().toString()));
            all.setTextColor(GOLD);row.addView(all);
        }
        String[] labels=searching?new String[]{"Find movies","Find series","Find anime","Find archive films"}:LibraryFeed.labels;
        for(int i=0;i<labels.length;i++){
            int index=searching?i:new int[]{11,0,2,12,1,3,4,5,6,7,8,9,10}[i];
            TextView chip=button(labels[index],()->{
                if(searching)discover.search(query.getText().toString(),index);
                else discover.choose(index);
            });
            chip.setTextColor(GOLD);row.addView(chip);
        }
        bar.addView(row);panel.addView(bar,-1,-2);
    }
    void watchlist(){
        String pref=profile+":watch";
        ArrayList<String> names=new ArrayList<>(new TreeSet<>(db.getStringSet(pref,Collections.emptySet())));
        if(names.isEmpty())return;
        panel.addView(button("Saved catalog titles · "+names.size(),()->discover.list("Saved titles",names.toArray(new String[0]),i->
            discover.list(names.get(i),new String[]{"Find movie","Find series","Find anime","Remove title"},j->{
                if(j<3)discover.search(names.get(i),j);
                else{names.remove(i);db.edit().putStringSet(pref,new TreeSet<>(names)).apply();render();}
            }))));
    }
    final Handler searchHandler=new Handler(Looper.getMainLooper());
    Runnable delayedLookup;
    java.util.concurrent.Future<?> lookup;
    int generation;
    void cancelLookup(){
        generation++;
        if(delayedLookup!=null)searchHandler.removeCallbacks(delayedLookup);
        if(lookup!=null)lookup.cancel(true);
    }
    void movieMatches(LinearLayout results,List<JSONObject> hits){
        results.removeAllViews();
        for(JSONObject movie:hits.subList(0,Math.min(8,hits.size()))){
            String title=movie.optString("name"),year=movie.optString("releaseInfo","");
            TextView result=button(title+(year.isEmpty()?"":"   ·   "+year)+"   ›",
                ()->browser.title(Discover.C,"movie",movie));
            result.setOnLongClickListener(v->{browser.info(Discover.C,"movie",movie);return true;});
            result.setTextColor(GOLD);result.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
            result.getLayoutParams().width=-1;results.addView(result);
        }
    }
    void inlineSearch(String text){
        if(text.trim().length()<3||!Channels.channel(text).isEmpty()||isMole(text)||text.replace(" ","").matches("(?i)appletv[+]?"))return;
        int token=generation;
        LinearLayout box=stack(false);box.setPadding(dp(12),dp(6),dp(12),dp(6));
        TextView status=label("Searching movies…",13,MUTED);
        LinearLayout results=stack(false);box.addView(status);box.addView(results);panel.addView(box,-1,-2);
        movieMatches(results,MovieSearch.merge(text,Collections.emptyList()));
        delayedLookup=()->{
            if(token!=generation||isDestroyed()||isFinishing())return;
            lookup=browser.pool.submit(()->{
                List<JSONObject> remote=null;
                try{
                    String url=LibraryFeed.url(Discover.C,"movie","top","search="+Protocol.part(MovieSearch.canonical(text)),0);
                    remote=Protocol.rows(Protocol.fetch(url),"metas");
                }catch(Exception ignored){}
                boolean failed=remote==null;
                List<JSONObject> hits=MovieSearch.merge(text,failed?Collections.emptyList():remote);
                runOnUiThread(()->{
                    if(token!=generation||isDestroyed()||isFinishing()||search.getVisibility()!=View.VISIBLE)return;
                    status.setText(MovieSearch.status(hits.size(),failed));
                    if(!MovieSearch.repeat(text)||hits.size()!=1)movieMatches(results,hits);
                    if(failed)box.addView(button("Retry movie search",this::render));
                });
            });
        };
        searchHandler.postDelayed(delayedLookup,500);
    }
    void render(){
        cancelLookup();
        String q=Scout.clean(query.getText().toString()), mood=Scout.mood(q);
        List<Film> choices=new ArrayList<>(), favorites=new ArrayList<>();
        for(Film f:films)if(saved(f)||position(f)>0)favorites.add(f);
        Map<Film,Double> scores=new HashMap<>();
        for(Film f:films){
            if((mode==2&&!saved(f))||(mode==3&&position(f)==0)
                ||(mode==1&&favorites.contains(f)))continue;
            double score=Scout.score(f.title,f.tags+" "+f.year,q,mood);
            if(score==0)continue;
            if(mode==1)for(int j=0;j<Math.min(16,favorites.size());j++)score+=Scout.similarity(favorites.get(j).tags,f.tags);
            scores.put(f,score);choices.add(f);
        }
        choices.sort((a,b)->Double.compare(scores.get(b),scores.get(a)));
        panel.removeAllViews();scroll.scrollTo(0,0);
        if(mode==0&&q.isEmpty()&&search.getVisibility()!=View.VISIBLE){
            List<Film> originals=new ArrayList<>(),mine=new ArrayList<>(),resume=new ArrayList<>();
            for(Film f:films){
                if(f.artwork.isEmpty())mine.add(f);else originals.add(f);
                if(position(f)>0)resume.add(f);
            }
            List<Film> features=new ArrayList<>(),shorts=new ArrayList<>();
            for(Film f:originals)if(f.full())features.add(f);else shorts.add(f);
            List<Film> telugu=new ArrayList<>();
            for(Film film:features)if(film.tags.startsWith("Telugu "))telugu.add(film);
            List<Film> indie=new ArrayList<>();
            for(Film f:originals)if(!f.credit.isEmpty())indie.add(f);
            hub.strip();
            panel.addView(button("▶   Two Distant Figures   ·   1080p   ·   66 min",()->play(Film.fullHdSample())));
            rail("Continue watching",resume);
            rail("Telugu movies  ·  Full length",telugu);
            rail("Independent cinema  ·  Direct play",indie);
            if(!features.isEmpty())hero(features.get(0));
            browse(false);
            HorizontalScrollView spot=new HorizontalScrollView(this);spot.setHorizontalScrollBarEnabled(false);
            LinearLayout strip=stack(true);strip.setPadding(dp(14),dp(6),dp(14),dp(4));
            section("Spotlight");
            spotlight(strip,"MULTI-AUDIO","Big Buck Bunny","Telugu · Hindi · English narration",this::multiAudio,0xff23433e);
            boolean linked=!db.getString(profile+":omFile","").isEmpty()||!SourceMatch.find(films,"Operation Mole",SourceMatch.MOLE,2026).isEmpty();
            spotlight(strip,linked?"MY SOURCES":"CATALOG","O.M. Operation Mole",linked?"Play linked video":"Catalog · Check availability",this::mole,0xff472f29);
            spotlight(strip,"ADAPTIVE HD","Sintel","Short film · Captions",()->play(new Film("Sintel","",2010,"https://storage.googleapis.com/shaka-demo-assets/sintel/dash.mpd","")),0xff372f50);
            spotlight(strip,"AUDIO DEMO","Angel One","Languages & subtitles",()->play(new Film("Angel One","",0,"https://storage.googleapis.com/shaka-demo-assets/angel-one/dash.mpd","")),0xff213d51);
            spot.addView(strip);panel.addView(spot);
            rail("Full movies · 60+ minutes",features);
            panel.addView(button("Browse all categories  ›",()->discover.list("Explore",LibraryFeed.labels,discover::choose)));
            rail("My media",mine);
            if(mine.size()>24)panel.addView(button("Browse full library",this::toggleSearch));
            List<Film> drama=new ArrayList<>(),adventure=new ArrayList<>(),animation=new ArrayList<>();
            for(Film f:features){
                if(f.genre.equals("Animation"))animation.add(f);
                else if(f.genre.matches("Horror|Thriller|Mystery|Sci-Fi|Adventure|Western"))adventure.add(f);
                else drama.add(f);
            }
            rail("Adventures & mysteries",adventure);
            rail("Drama, romance & comedy",drama);
            rail("Animated features",animation);
            rail("Short films · under 60 minutes",shorts);
            TextView credits=label("Blender Studio  ·  Wikimedia Commons  ·  Internet Archive",11,MUTED);
            credits.setPadding(dp(18),dp(24),dp(18),dp(30));panel.addView(credits);
            return;
        }
        if(search.getVisibility()==View.VISIBLE){
            inlineSearch(query.getText().toString());
            browse(true);
        }
        if(mode==2)watchlist();
        section(search.getVisibility()==View.VISIBLE?(mood.isEmpty()?"Library search":"Mood · "+mood):tabs[mode]);
        if(mode==1&&favorites.isEmpty())panel.addView(label("Save a film to personalize your picks.",14,MUTED));
        if(choices.isEmpty())panel.addView(label(search.getVisibility()==View.VISIBLE?"No matching files in your library.":"No titles here yet. Use + to add a video or stream.",15,PAPER));
        int cols=tv?4:getResources().getConfiguration().screenWidthDp>=600?3:2;
        LinearLayout row=null;
        for(int i=0;i<Math.min(limit,choices.size());i++){
            if(i%cols==0){row=stack(true);row.setPadding(dp(10),0,dp(10),dp(10));panel.addView(row,-1,-2);}
            row.addView(card(choices.get(i),tv?115:110),new LinearLayout.LayoutParams(0,-2,1));
        }
        if(row!=null)while(row.getChildCount()<cols)row.addView(new View(this),new LinearLayout.LayoutParams(0,1,1));
        if(limit<choices.size())panel.addView(button("Show 40 more",()->{
            int y=scroll.getScrollY();limit+=40;render();
            scroll.post(()->scroll.scrollTo(0,y));
        }));
    }
    void play(Film f){
        if(!f.alternate.isEmpty()){
            boolean hd=f.url.endsWith(".ia.mp4");
            play(f,new String[]{f.url,f.alternate},hd?new String[]{"480p","1080p · HEVC"}:new String[]{"1080p","480p"});
        }else if(f.artwork.equals("pd.jpg")&&f.year==1926&&f.title.equals("The General")){
            String path="/The%20General%20%281926%29.mp4";
            String base=LibraryFeed.IA+"/download/the-general-1926_";
            play(f,new String[]{f.url,base+"202506"+path,base+"202505"+path},
                new String[]{"Original source","Archive · 76 min","Archive · 107 min"});
        }else play(f,null,null);
    }
    void play(Film f,String[] variants,String[] names){
        play(f,variants,names,null);
    }
    void play(Film f,String[] variants,String[] names,String[] subs){
        int[] sizes=Renditions.heights(f.url);
        boolean wiki=variants==null&&sizes!=null;
        if(wiki){
            variants=new String[sizes.length];names=new String[sizes.length];
            for(int i=0;i<sizes.length;i++){
                names[i]=sizes[i]+"p";variants[i]=f.url.replace(".480p.vp9.", "."+names[i]+".vp9.");
            }
        }
        startActivity(new Intent(this,Screen.class).putExtra("sourceSubs",subs).putExtra("narrated",f.artwork.equals("big-buck-bunny.webp")).putExtra("wiki",wiki).putExtra("variants",variants).putExtra("qualities",names).putExtra("profile",profile).putExtra("url",f.url).putExtra("sub",f.sub).putExtra("key",key("pos",f)));
    }
    void details(Film f){browser.detail(f);}
    void spotlight(LinearLayout strip,String category,String title,String meta,Runnable action,int color){
        LinearLayout card=stack(false);card.setPadding(dp(12),dp(10),dp(12),dp(10));card.setGravity(Gravity.CENTER_VERTICAL);
        TextView stamp=label(category,10,GOLD);stamp.setLetterSpacing(.14f);card.addView(stamp);
        TextView heading=label(title,tv?21:19,PAPER);heading.setTypeface(Typeface.create("serif",Typeface.BOLD));card.addView(heading);
        card.addView(label(meta,12,MUTED));focus(card,color);card.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(dp(tv?275:245),-2);
        params.setMarginEnd(dp(10));strip.addView(card,params);
    }
    void launch(Intent intent,int id){
        try{startActivityForResult(intent,id);}catch(ActivityNotFoundException e){toast("No compatible app installed on this device");}
    }
    LinearLayout menu,search;
    final Map<String,Bitmap> covers=new HashMap<>();
    int icon(String n){return getResources().getIdentifier(n,"drawable",getPackageName());}
    ImageView symbol(String s){
        ImageView v=new ImageView(this);v.setImageResource(icon("ic_"+s));v.setColorFilter(PAPER);return v;
    }
    View tool(String s,String desc,Runnable action){
        ImageView v=symbol(s);v.setContentDescription(desc);
        v.setPadding(dp(13),dp(13),dp(13),dp(13));focus(v,0);
        v.setOnClickListener(x->action.run());v.setLayoutParams(new LinearLayout.LayoutParams(dp(48),dp(48)));return v;
    }
    void highlight(){
        for(int j=0;j<menu.getChildCount();j++){
            LinearLayout child=(LinearLayout)menu.getChildAt(j);
            int color=j==mode?GOLD:MUTED;
            ((ImageView)child.getChildAt(0)).setColorFilter(color);
            ((TextView)child.getChildAt(1)).setTextColor(color);
        }
    }
    void toggleSearch(){
        if(search.getVisibility()==View.VISIBLE){
            search.setVisibility(View.GONE);query.setText("");
            ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(query.getWindowToken(),0);
        }else{
            mode=0;highlight();search.setVisibility(View.VISIBLE);query.requestFocus();render();
            if(!tv)query.post(()->((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).showSoftInput(query,0));
        }
    }
    public void onBackPressed(){
        if(search.getVisibility()==View.VISIBLE)toggleSearch();
        else if(mode!=0){mode=0;highlight();render();}
        else super.onBackPressed();
    }
    View art(Film f){
        if(!f.credit.isEmpty())return new Poster(this,f.title);
        if(!f.artwork.isEmpty()){
            if(!covers.containsKey(f.artwork)){
                try(java.io.InputStream in=getAssets().open(f.artwork)){
                    BitmapFactory.Options opts=new BitmapFactory.Options();
                    opts.inSampleSize=f.artwork.endsWith(".jpg")?1:2;
                    covers.put(f.artwork,BitmapFactory.decodeStream(in,null,opts));
                }catch(IOException ignored){}
            }
            if(covers.get(f.artwork)!=null){
                ImageView image=new ImageView(this);image.setScaleType(ImageView.ScaleType.CENTER_CROP);
                image.setImageBitmap(covers.get(f.artwork));return image;
            }
        }
        return new Poster(this,f.title);
    }
    String info(Film f){
        return (f.year>0?f.year+"   ·   ":"")+(f.genre.isEmpty()?"My media":f.genre+"   ·   "+f.duration);
    }
    void hero(Film f){
        FrameLayout box=new FrameLayout(this);
        box.addView(art(f),-1,-1);
        View fade=new View(this);
        fade.setBackground(new GradientDrawable(tv?GradientDrawable.Orientation.RIGHT_LEFT:GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0x0009090b,0x0909090b,0x95101014,DARK}));
        box.addView(fade,-1,-1);
        LinearLayout col=stack(false);col.setGravity(Gravity.BOTTOM);
        col.setPadding(dp(16),0,dp(16),dp(15));
        TextView mark=label("FEATURED FILM",10,GOLD);mark.setLetterSpacing(.22f);
        col.addView(mark);
        TextView title=label(f.title,tv?44:46,PAPER);
        title.setTypeface(Typeface.create("serif",Typeface.BOLD));title.setIncludeFontPadding(false);
        col.addView(title);col.addView(label(info(f),14,0xffe1e1e6));
        LinearLayout actions=stack(true);actions.setPadding(dp(1),dp(10),0,0);
        TextView start=button(position(f)>0?"▶︎   Resume":"▶︎   Play now",()->play(f));
        start.setTypeface(Typeface.DEFAULT_BOLD);start.setTextColor(DARK);focus(start,GOLD);
        actions.addView(start,new LinearLayout.LayoutParams(dp(144),dp(48)));
        actions.addView(new View(this),dp(10),1);
        ImageView save=symbol("saved");save.setPadding(dp(12),dp(12),dp(12),dp(12));
        focus(save,0xff28292e);save.setColorFilter(saved(f)?GOLD:PAPER);
        save.setContentDescription("Toggle saved");
        save.setOnClickListener(v->{db.edit().putBoolean(key("save",f),!saved(f)).apply();save.setColorFilter(saved(f)?GOLD:PAPER);toast(saved(f)?"Saved":"Removed");});
        actions.addView(save,dp(48),dp(48));
        actions.addView(button("Info",()->details(f)));
        col.addView(actions);box.addView(col,-1,-1);
        box.setOnClickListener(v->play(f));box.setFocusable(false);
        panel.addView(box,-1,dp(tv?278:Math.min(415,getResources().getConfiguration().screenWidthDp)));
    }
    void section(String title){
        TextView t=label(title,19,PAPER);t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(dp(19),dp(19),dp(12),dp(13));panel.addView(t);
    }
    LinearLayout card(Film f,int height){
        LinearLayout tile=stack(false);tile.setPadding(dp(4),dp(4),dp(4),dp(6));
        FrameLayout pic=new FrameLayout(this);pic.setBackground(shape(0xff202127,0));pic.setClipToOutline(true);
        pic.addView(art(f),-1,-1);
        if(position(f)>0&&f.duration.matches("[0-9]+m")){
            int minutes=Integer.parseInt(f.duration.replace("m",""));
            ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
            progress.setMax(minutes*60000);progress.setProgress(position(f));
            progress.setProgressTintList(android.content.res.ColorStateList.valueOf(GOLD));
            pic.addView(progress,new FrameLayout.LayoutParams(-1,dp(6),Gravity.BOTTOM));
        }
        if(position(f)>0||saved(f)){
            TextView tag=label(position(f)>0?"Resume":"Saved",11,GOLD);
            tag.setBackgroundColor(0xd0101014);
            pic.addView(tag,new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END));
        }
        tile.addView(pic,-1,dp(height));
        TextView name=label(f.title,15,PAPER);name.setSingleLine();name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(dp(2),dp(8),0,0);tile.addView(name);
        TextView meta=label(info(f),12,MUTED);meta.setSingleLine();meta.setPadding(dp(2),dp(4),0,0);tile.addView(meta);
        focus(tile,0);tile.setOnClickListener(v->play(f));tile.setOnLongClickListener(v->{details(f);return true;});
        return tile;
    }
    void rail(String title,List<Film> items){
        if(items.isEmpty())return;
        section(title);
        HorizontalScrollView rail=new HorizontalScrollView(this);rail.setHorizontalScrollBarEnabled(false);
        LinearLayout line=stack(true);line.setPadding(dp(14),0,dp(14),0);
        for(int i=0;i<Math.min(50,items.size());i++)line.addView(card(items.get(i),tv?118:107),dp(tv?220:196),-2);
        rail.addView(line);panel.addView(rail,-1,-2);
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
            for(int j=0;j<a.length();j++)if(url.equals(a.getJSONObject(j).optString("url")))return;
            a.put(new JSONObject().put("title",title).put("url",url));
            Film.read(a.toString(),true);
            db.edit().putString("local",a.toString()).apply();load();render();toast("Added to My media");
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
        if(id==74&&fileTitle!=null&&fileKey!=null){
            try{
                getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                db.edit().putString(fileKey,uri.toString()).apply();
            }catch(SecurityException ignored){toast("Temporary file access");}
            play(new Film(fileTitle,"",fileYear,uri.toString(),""));return;
        }
        if(id>=71&&id<=73){new Profiles(this).photo(id-70,uri);return;}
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
