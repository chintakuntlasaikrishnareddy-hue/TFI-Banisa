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
    Button tracks;
    final Runnable hideTracks=()->tracks.setVisibility(View.GONE);
    void reveal(){
        if(!ready||isInPictureInPictureMode())return;
        tracks.setVisibility(View.VISIBLE);timer.removeCallbacks(hideTracks);timer.postDelayed(hideTracks,5500);
    }
    void chooseTracks(){
        if(!ready||player==null)return;
        controls.hide();tracks.setVisibility(View.GONE);
        try{
            MediaPlayer.TrackInfo[] available=player.getTrackInfo();
            java.util.List<String> names=new java.util.ArrayList<>();
            java.util.List<Integer> indexes=new java.util.ArrayList<>();
            for(int i=0;i<available.length;i++){
                MediaPlayer.TrackInfo t=available[i];
                int kind=t.getTrackType();
                if(kind!=2&&kind!=3&&kind!=4)continue;
                String code=t.getLanguage();
                String language=code==null||code.equals("und")?"Unlabelled":java.util.Locale.forLanguageTag(code.replace('_','-')).getDisplayLanguage(java.util.Locale.ENGLISH);
                String label=(kind==2?"Audio":"Subtitles")+" · "+language+"  #"+(i+1);
                if(player.getSelectedTrack(kind)==i)label="✓ "+label;
                names.add(label);indexes.add(i);
            }
            if(names.isEmpty()){notice("No selectable tracks in this source");return;}
            names.add("Subtitles off");
            new AlertDialog.Builder(this).setTitle("Tracks in this video").setItems(names.toArray(new String[0]),(dialog,n)->{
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
    MediaController controls;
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
        tracks=new Button(this);tracks.setText("Audio & subtitles");tracks.setAllCaps(false);
        tracks.setTextColor(Cinema.GOLD);tracks.setBackgroundColor(0xc018161e);tracks.setVisibility(View.GONE);
        tracks.setOnClickListener(v->chooseTracks());
        FrameLayout.LayoutParams corner=new FrameLayout.LayoutParams(-2,-2,Gravity.TOP|Gravity.END);
        corner.topMargin=(int)(32*getResources().getDisplayMetrics().density);
        corner.setMarginEnd(corner.topMargin);frame.addView(tracks,corner);
        setContentView(frame);
        controls=new MediaController(this);video.setMediaController(controls);
        video.setOnPreparedListener(mp->{
            wait.setVisibility(View.GONE);ready=true;player=mp;reveal();
            String preferred=db.getString("audio:"+getIntent().getIntExtra("profile",1),"");
            if(!preferred.isEmpty())try{
                MediaPlayer.TrackInfo[] all=mp.getTrackInfo();
                for(int n=0;n<all.length;n++)if(all[n].getTrackType()==2&&preferred.equals(all[n].getLanguage())){mp.selectTrack(n);break;}
            }catch(RuntimeException ignored){}
            int pos=db.getInt(key,0);
            if(pos>0&&pos<mp.getDuration()-1000)video.seekTo(pos);
            video.start();timer.postDelayed(save,5000);
            String sub=getIntent().getStringExtra("sub");
            if(sub!=null&&!sub.isEmpty())subtitle(sub);
        });
        video.setOnCompletionListener(mp->{finished=true;db.edit().remove(key).apply();finish();});
        video.setOnErrorListener((mp,what,extra)->{
            ready=false;
            Toast.makeText(this,"Playback unavailable. Check file access, codec or stream URL.",Toast.LENGTH_LONG).show();
            finish();return true;
        });
        video.setVideoURI(Uri.parse(getIntent().getStringExtra("url")));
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
            if(k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_MENU||k==KeyEvent.KEYCODE_MEDIA_AUDIO_TRACK){
                if(e.getAction()==KeyEvent.ACTION_DOWN&&e.getRepeatCount()==0)chooseTracks();
                return true;
            }
            if(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_DPAD_RIGHT){
                if(e.getAction()==0)video.seekTo(Math.max(0,video.getCurrentPosition()+(k==21?-10000:10000)));
                return true;
            }
            if(k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_ENTER||k==KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE){
                if(e.getAction()==0&&e.getRepeatCount()==0){if(video.isPlaying())video.pause();else video.start();}
                return true;
            }
        }
        return super.dispatchKeyEvent(e);
    }
    protected void onUserLeaveHint(){
        if(video!=null&&video.isPlaying()&&getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)){
            controls.hide();tracks.setVisibility(View.GONE);
            try{enterPictureInPictureMode(new PictureInPictureParams.Builder().build());}catch(IllegalStateException ignored){}
        }
    }
    protected void onStart(){super.onStart();Session.entered();}
    protected void onResume(){super.onResume();if(isFinishing())return;if(!Session.valid()){Session.lock(this);return;}Session.active();}
    protected void onPause(){if(video==null){super.onPause();return;}checkpoint();if(!isInPictureInPictureMode())video.pause();super.onPause();}
    protected void onStop(){if(video!=null){checkpoint();video.pause();}Session.left();super.onStop();}
    protected void onDestroy(){timer.removeCallbacksAndMessages(null);if(video!=null){controls.hide();video.stopPlayback();}super.onDestroy();}
}
