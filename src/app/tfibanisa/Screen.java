package app.tfibanisa;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;

public class Screen extends Activity {
    VideoView video;
    MediaPlayer player;
    LinearLayout tracks;
    float rate=1f;
    int pending=-1;
    boolean resumeSwitch=true;
    String current;
    void speed(float value){
        if(!ready)return;
        try{
            boolean playing=video.isPlaying();
            player.setPlaybackParams(new PlaybackParams().allowDefaults().setSpeed(value).setPitch(1f));
            if(!playing)player.pause();
            rate=value;((Button)tracks.getChildAt(3)).setText(value+"×");
        }catch(RuntimeException ex){notice("Speed unavailable for this source");}
    }
    void options(int which){
        if(!ready)return;

        if(which==1||which==2){chooseTracks(which==1);return;}
        if(which==3){
            float[] rates={.5f,.75f,1,1.25f,1.5f,1.75f,2};
            String[] labels=new String[rates.length];
            for(int i=0;i<rates.length;i++)labels[i]=(rates[i]==rate?"✓ ":"")+rates[i]+"×";
            new AlertDialog.Builder(this).setTitle("Playback speed").setItems(labels,(d,i)->speed(rates[i])).show();
            return;
        }
        String[] urls=getIntent().getStringArrayExtra("variants"),names=getIntent().getStringArrayExtra("qualities");
        if(urls==null||urls.length<2||names==null||names.length!=urls.length){
            int height=0;
            try{height=player.getVideoHeight();}catch(RuntimeException ignored){}
            notice(height>0?"Source controlled · "+height+"p":"Source controlled");return;
        }
        String[] choices=names.clone();
        for(int i=0;i<urls.length;i++)if(urls[i].equals(current))choices[i]="✓ "+choices[i];
        new AlertDialog.Builder(this).setTitle("Video quality").setItems(choices,(d,i)->{
            if(!ready||current.equals(urls[i]))return;
            pending=video.getCurrentPosition();resumeSwitch=video.isPlaying();checkpoint();ready=false;
            current=urls[i];timer.removeCallbacks(save);tracks.setVisibility(View.GONE);
            video.setVideoURI(Uri.parse(current));
        }).show();
    }
    final Runnable hideTracks=()->{
        if(this.ready && video.isPlaying() && !tracks.hasFocus() && !this.scrubbing) hidePanel();
    };
    void hidePanel(){tracks.setVisibility(View.GONE);transport.setVisibility(View.GONE);timeline.setVisibility(View.GONE);}
    void reveal(){
        if(!ready||isInPictureInPictureMode())return;
        transport.setVisibility(View.VISIBLE);timeline.setVisibility(View.VISIBLE);tracks.setVisibility(View.VISIBLE);timer.removeCallbacks(hideTracks);timer.postDelayed(hideTracks,5500);
    }
    void chooseTracks(boolean audio){
        if(!ready||player==null)return;
        reveal();
        try{
            MediaPlayer.TrackInfo[] available=player.getTrackInfo();
            java.util.List<String> names=new java.util.ArrayList<>();
            java.util.List<Integer> indexes=new java.util.ArrayList<>();
            for(int i=0;i<available.length;i++){
                MediaPlayer.TrackInfo t=available[i];
                int kind=t.getTrackType();
                if(audio?kind!=2:(kind!=3&&kind!=4))continue;
                String code=t.getLanguage();
                String language=code==null||code.equals("und")?"Unlabelled":java.util.Locale.forLanguageTag(code.replace('_','-')).getDisplayLanguage(java.util.Locale.ENGLISH);
                String label=(kind==2?"Audio":"Subtitles")+" · "+language+"  #"+(i+1);
                if(player.getSelectedTrack(kind)==i)label="✓ "+label;
                names.add(label);indexes.add(i);
            }
            if(names.isEmpty()){notice("No selectable tracks in this source");return;}
            if(!audio)names.add("Subtitles off");
            new AlertDialog.Builder(this).setTitle(audio?"Audio language":"Subtitles").setItems(names.toArray(new String[0]),(dialog,n)->{
                try{
                    if(n==indexes.size()){
                        for(int type:new int[]{3,4}){int id=player.getSelectedTrack(type);if(id>=0)player.deselectTrack(id);}
                    }else{
                        int index=indexes.get(n);player.selectTrack(index);
                        String code=available[index].getLanguage();
                        if(available[index].getTrackType()==2&&code!=null&&!code.equals("und"))
                            db.edit().putString("audio:"+getIntent().getIntExtra("profile",1),code).apply();
                    }
                }catch(RuntimeException e){notice("This codec or track is unavailable");}
            }).show();
        }catch(RuntimeException e){notice("Track selection unavailable");}
    }
    void notice(String msg){Toast.makeText(this,msg,Toast.LENGTH_SHORT).show();}
    public boolean dispatchTouchEvent(android.view.MotionEvent event){
        if(event.getActionMasked()==0)reveal();
        return super.dispatchTouchEvent(event);
    }
    LinearLayout transport,timeline;
    SeekBar progress;
    TextView elapsed,duration;
    boolean scrubbing;
    View play;
    int dp(int v){return Math.round(getResources().getDisplayMetrics().density*v);}
    String clock(int ms){return android.text.format.DateUtils.formatElapsedTime(Math.max(0,ms)/1000);}
    void toggle(){
        if(!ready)return;
        if(video.isPlaying())video.pause();else video.start();
        play.invalidate();reveal();
    }
    void skip(int by){
        if(!ready)return;
        video.seekTo(Math.max(0,video.getCurrentPosition()+by));reveal();
    }
    TextView stamp(){
        TextView t=new TextView(this);t.setTextColor(Color.WHITE);t.setTextSize(12);t.setGravity(Gravity.CENTER);return t;
    }
    View action(int step){
        View item=new View(this){
            final android.graphics.Paint brush=new android.graphics.Paint(3);
            protected void onDraw(android.graphics.Canvas c){
                float r=getWidth()/2f;
                c.translate(r,r);
                brush.setStyle(android.graphics.Paint.Style.FILL);
                brush.setColor(step==0?Cinema.GOLD:0xd51c1d23);
                c.drawCircle(0,0,r-dp(3),brush);
                if(isPressed()){brush.setColor(0x55ffffff);c.drawCircle(0,0,r,brush);}
                if(isFocused()){
                    brush.setStyle(android.graphics.Paint.Style.STROKE);brush.setStrokeWidth(dp(2));brush.setColor(Color.WHITE);
                    c.drawCircle(0,0,r-dp(1),brush);brush.setStyle(android.graphics.Paint.Style.FILL);
                }
                brush.setColor(step==0?Color.BLACK:Color.WHITE);
                if(step!=0){
                    brush.setTextSize(dp(15));brush.setTextAlign(android.graphics.Paint.Align.CENTER);
                    c.drawText(step<0?"−10":"+10",0,dp(5),brush);
                }else if(ready&&video.isPlaying()){
                    for(int x:new int[]{-10,4})c.drawRoundRect(dp(x),-dp(12),dp(x+6),dp(12),dp(2),dp(2),brush);
                }else{
                    android.graphics.Path path=new android.graphics.Path();path.moveTo(-dp(8),-dp(13));path.lineTo(dp(13),0);path.lineTo(-dp(8),dp(13));path.close();c.drawPath(path,brush);
                }
            }
        };
        item.setContentDescription(step==0?"Play or pause":step<0?"Back 10 seconds":"Forward 10 seconds");
        item.setOnClickListener(v->{if(step==0)toggle();else skip(step);});
        return item;
    }
    final Runnable tick=new Runnable(){public void run(){
        if(ready && timeline.getVisibility()==View.VISIBLE){
            int total=video.getDuration(),pos=video.getCurrentPosition();
            progress.setEnabled(total>0);
            if(!scrubbing){progress.setMax(Math.max(1,total));progress.setProgress(pos);elapsed.setText(clock(pos));}
            duration.setText(total>0?clock(total):"LIVE");
            play.invalidate();
        }
        timer.postDelayed(this,400);
    }};
    void installPlayer(FrameLayout frame){
        transport=new LinearLayout(this);transport.setGravity(Gravity.CENTER);
        for(int step:new int[]{-10000,0,10000}){
            View item=action(step);if(step==0)play=item;
            int size=dp(step==0?74:54);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(size,size);lp.setMarginStart(dp(8));lp.setMarginEnd(dp(8));
            transport.addView(item,lp);
        }
        frame.addView(transport,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        timeline=new LinearLayout(this);timeline.setGravity(Gravity.CENTER_VERTICAL);
        timeline.setBackground(new android.graphics.drawable.GradientDrawable(android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0,0xee000000}));
        timeline.setPadding(dp(15),dp(8),dp(15),dp(12));
        elapsed=stamp();duration=stamp();progress=new SeekBar(this);progress.setContentDescription("Playback position");
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(Cinema.GOLD));
        progress.setThumbTintList(android.content.res.ColorStateList.valueOf(Cinema.GOLD));
        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar b){scrubbing=true;}
            public void onProgressChanged(SeekBar b,int x,boolean user){if(user){elapsed.setText(clock(x));if(!scrubbing&&ready)video.seekTo(x);}}
            public void onStopTrackingTouch(SeekBar b){if(ready)video.seekTo(b.getProgress());scrubbing=false;reveal();}
        });
        timeline.addView(elapsed);timeline.addView(progress,new LinearLayout.LayoutParams(0,dp(48),1));timeline.addView(duration);
        frame.addView(timeline,new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM));
        hidePanel();video.setOnClickListener(v->reveal());timer.post(tick);
    }
    SharedPreferences db;
    String key;
    boolean ready,finished;
    final Handler timer=new Handler(Looper.getMainLooper());
    final Runnable save=new Runnable(){
        public void run(){checkpoint();timer.postDelayed(this,5000);}
    };
    void checkpoint(){
        if(ready&&!finished&&video.getCurrentPosition()>0)
            db.edit().putInt(key,video.getCurrentPosition()).apply();
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);
        if(!Session.valid()){Session.lock(this);return;}
        db=getSharedPreferences("shelf",0);key=getIntent().getStringExtra("key");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.BLACK);
        video=new VideoView(this);
        frame.addView(video,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        ProgressBar wait=new ProgressBar(this);frame.addView(wait,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        current=getIntent().getStringExtra("url");
        tracks=new LinearLayout(this);tracks.setVisibility(View.GONE);
        String[] labels={"Quality","Audio","Subtitles","Speed"};
        int unit=Math.max(1,(int)getResources().getDisplayMetrics().density);
        int side=Math.min((int)(64*getResources().getDisplayMetrics().density),getResources().getDisplayMetrics().widthPixels/5);
        for(int i=0;i<labels.length;i++){
            int index=i;
            Button b=new Button(this);b.setText(labels[i]);b.setTextColor(Cinema.GOLD);
            b.setPadding(0,0,0,0);b.setAllCaps(false);b.setTextSize(12);b.setSingleLine(true);
            b.setAutoSizeTextTypeUniformWithConfiguration(8,13,1,2);
            android.graphics.drawable.GradientDrawable circle=new android.graphics.drawable.GradientDrawable();
            circle.setShape(android.graphics.drawable.GradientDrawable.OVAL);circle.setColor(0xe6191820);
            b.setBackgroundTintList(null);b.setBackground(circle);
            b.setOnFocusChangeListener((v,on)->{circle.setStroke(unit*2,on?Cinema.GOLD:0);if(on)timer.removeCallbacks(hideTracks);});
            b.setOnClickListener(v->options(index));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(side,side);lp.leftMargin=4*unit;
            tracks.addView(b,lp);
        }
        FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        corner.topMargin=dp(12);
        corner.setMarginEnd(dp(12));frame.addView(tracks,corner);
        setContentView(frame);
        installPlayer(frame);
        video.setOnPreparedListener(mp->{
            wait.setVisibility(View.GONE);ready=true;player=mp;reveal();
            timer.removeCallbacks(tick);timer.post(tick);
            String preferred=db.getString("audio:"+getIntent().getIntExtra("profile",1),"");
            if(!preferred.isEmpty())try{
                MediaPlayer.TrackInfo[] all=mp.getTrackInfo();
                for(int n=0;n<all.length;n++)if(all[n].getTrackType()==2&&preferred.equals(all[n].getLanguage())){mp.selectTrack(n);break;}
            }catch(RuntimeException ignored){}
            int pos=pending>=0?pending:db.getInt(key,0);pending=-1;
            if(pos>0&&pos<mp.getDuration()-1000)video.seekTo(pos);
            if(resumeSwitch)video.start();else video.pause();if(rate!=1)speed(rate);timer.removeCallbacks(save);timer.postDelayed(save,5000);
            String sub=getIntent().getStringExtra("sub");
            if(sub!=null&&!sub.isEmpty())subtitle(sub);
        });
        video.setOnCompletionListener(mp->{finished=true;db.edit().remove(key).apply();finish();});
        video.setOnErrorListener((mp,what,extra)->{
            ready=false;
            Toast.makeText(this,"Playback unavailable. Check file access, codec or stream URL.",Toast.LENGTH_LONG).show();
            finish();return true;
        });
        video.setVideoURI(Uri.parse(current));
        video.requestFocus();
    }
    void subtitle(String link){
        new Thread(()->{
            try{
                HttpURLConnection c=(HttpURLConnection)new URL(link).openConnection();
                c.setInstanceFollowRedirects(false);c.setConnectTimeout(8000);c.setReadTimeout(8000);
                try(InputStream in=c.getInputStream()){
                    ByteArrayOutputStream out=new ByteArrayOutputStream();
                    byte[] buffer=new byte[4096];int n;
                    while((n=in.read(buffer))!=-1){if(out.size()+n>1000000)throw new IOException();out.write(buffer,0,n);}
                    runOnUiThread(()->{
                        if(isDestroyed()||!ready)return;
                        try{
                            MediaFormat fmt=MediaFormat.createSubtitleFormat("text/vtt","und");
                            fmt.setInteger(MediaFormat.KEY_IS_DEFAULT,1);
                            fmt.setInteger(MediaFormat.KEY_IS_AUTOSELECT,1);
                            video.addSubtitleSource(new ByteArrayInputStream(out.toByteArray()),fmt);
                        }catch(Exception ignored){subtitleError();}
                    });
                }finally{c.disconnect();}
            }catch(Exception e){runOnUiThread(this::subtitleError);}
        }).start();
    }
    void subtitleError(){Toast.makeText(this,"WebVTT captions unavailable",Toast.LENGTH_SHORT).show();}
    public boolean dispatchKeyEvent(KeyEvent e){
        if(ready){
            int k=e.getKeyCode();
            if(tracks.hasFocus()){
                if(k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_BACK){
                    if(e.getAction()==KeyEvent.ACTION_UP){video.requestFocus();hidePanel();}return true;
                }
                return super.dispatchKeyEvent(e);
            }
            if(k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_MENU||k==KeyEvent.KEYCODE_MEDIA_AUDIO_TRACK){
                if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0){reveal();tracks.getChildAt(0).requestFocus();}
                return true;
            }
            if(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT){
                if(e.getAction()==0)skip(k==21?-10000:10000);
                return true;
            }
            if(k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_ENTER||k==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE){
                if(e.getAction()==0&&e.getRepeatCount()==0)toggle();
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }
    public void onPictureInPictureModeChanged(boolean small,android.content.res.Configuration config){
        super.onPictureInPictureModeChanged(small,config);
        if(transport!=null){if(small)hidePanel();else reveal();}
    }
    protected void onUserLeaveHint(){
        if(video!=null&&video.isPlaying()&&getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)){
            hidePanel();
            try{enterPictureInPictureMode(new PictureInPictureParams.Builder().build());}catch(IllegalStateException ignored){}
        }
    }
    final android.os.Handler authTimer=new android.os.Handler(android.os.Looper.getMainLooper());
    final Runnable heartbeat=new Runnable(){public void run(){Cloud.check(Screen.this);authTimer.postDelayed(this,60000);}};
    protected void onStart(){super.onStart();Session.entered();authTimer.postDelayed(heartbeat,60000);}
    protected void onResume(){super.onResume();if(isFinishing())return;if(!Session.valid()){Session.lock(this);return;}Session.active();Cloud.check(this);}
    protected void onPause(){if(video==null){super.onPause();return;}checkpoint();if(!isInPictureInPictureMode())video.pause();super.onPause();}
    protected void onStop(){authTimer.removeCallbacks(heartbeat);if(video!=null){checkpoint();video.pause();}Session.left();super.onStop();}
    protected void onDestroy(){timer.removeCallbacksAndMessages(null);if(video!=null){video.stopPlayback();}super.onDestroy();}
}
