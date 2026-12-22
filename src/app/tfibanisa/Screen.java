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
        setContentView(frame);
        controls=new MediaController(this);video.setMediaController(controls);
        video.setOnPreparedListener(mp->{
            wait.setVisibility(View.GONE);ready=true;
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
            controls.hide();
            try{enterPictureInPictureMode(new PictureInPictureParams.Builder().build());}catch(IllegalStateException ignored){}
        }
    }
    protected void onStart(){super.onStart();Session.entered();}
    protected void onResume(){super.onResume();if(isFinishing())return;if(!Session.valid()){Session.lock(this);return;}Session.active();}
    protected void onPause(){if(video==null){super.onPause();return;}checkpoint();if(!isInPictureInPictureMode())video.pause();super.onPause();}
    protected void onStop(){if(video!=null){checkpoint();video.pause();}Session.left();super.onStop();}
    protected void onDestroy(){timer.removeCallbacks(save);if(video!=null){controls.hide();video.stopPlayback();}super.onDestroy();}
}
