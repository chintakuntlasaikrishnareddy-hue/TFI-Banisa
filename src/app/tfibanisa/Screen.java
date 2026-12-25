package app.tfibanisa;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.net.*;

public class Screen extends Activity {
    ExoPlayer video;
    SurfaceView surface;
    TextView captions;
    LinearLayout tracks;
    float rate=1f;
    String current,external;
    boolean narrated;
    String displayLanguage(String code){
        if(code==null||code.isEmpty()||code.equals("und"))return narrated?"Original soundtrack":"Original";
        switch(code){
            case "tel":case "te":return "Telugu";
            case "hin":case "hi":return "Hindi";
            case "eng":case "en":return "English";
            default:return java.util.Locale.forLanguageTag(code).getDisplayLanguage(java.util.Locale.ENGLISH);
        }
    }
    String[] urls,names;
    boolean autoFiles,pausedForPicker;
    long lastChange;
    final java.util.Set<String> failed=new java.util.HashSet<>();
    void speed(float value){
        if(!ready)return;
        video.setPlaybackSpeed(value);rate=value;
        ((Button)tracks.getChildAt(3)).setText(value+"×");
    }
    void load(String url,long pos,boolean playNow){
        generation++;rendered=false;timer.removeCallbacks(stall);
        current=url;ready=false;captions.setText("");
        String[] subs=getIntent().getStringArrayExtra("sourceSubs");
        if(subs!=null&&urls!=null&&(external==null||!external.startsWith("content:"))){
            for(int i=0;i<urls.length&&i<subs.length;i++)if(url.equals(urls[i]))external=subs[i];
        }
        MediaItem.Builder item=new MediaItem.Builder().setUri(url);
        if(external!=null&&!external.isEmpty()){
            String mime=external.toLowerCase(java.util.Locale.ROOT).contains(".srt")?MimeTypes.APPLICATION_SUBRIP:MimeTypes.TEXT_VTT;
            if(external.startsWith("content:"))mime=subtitleMime;
            item.setSubtitleConfigurations(java.util.Collections.singletonList(new MediaItem.SubtitleConfiguration.Builder(Uri.parse(external))
                .setMimeType(mime).setLabel("External subtitles").setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()));
        }
        if(narrated){
            androidx.media3.exoplayer.source.DefaultMediaSourceFactory factory=new androidx.media3.exoplayer.source.DefaultMediaSourceFactory(this);
            androidx.media3.exoplayer.source.MediaSource original=factory.createMediaSource(item.build());
            androidx.media3.exoplayer.source.MediaSource voices=factory.createMediaSource(MediaItem.fromUri("asset:///voices.m4a"));
            video.setMediaSource(new androidx.media3.exoplayer.source.MergingMediaSource(original,voices),Math.max(0,pos));
        }else video.setMediaItem(item.build(),Math.max(0,pos));
        video.prepare();video.setPlayWhenReady(playNow);
    }
    String subtitleMime=MimeTypes.APPLICATION_SUBRIP;
    void pickSub(){
        pausedForPicker=video.getPlayWhenReady();video.pause();
        try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*"),73);}
        catch(ActivityNotFoundException e){notice("No file picker available");video.setPlayWhenReady(pausedForPicker);}
    }
    protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=73||video==null)return;
        if(result!=RESULT_OK||data==null||data.getData()==null){video.setPlayWhenReady(pausedForPicker);return;}
        Uri uri=data.getData();
        try(android.database.Cursor cursor=getContentResolver().query(uri,new String[]{"_display_name"},null,null,null)){
            String name=cursor!=null&&cursor.moveToFirst()?cursor.getString(0).toLowerCase(java.util.Locale.ROOT):"";
            if(!"content".equals(uri.getScheme())||!(name.endsWith(".vtt")||name.endsWith(".srt")))throw new IOException();
            subtitleMime=name.endsWith(".vtt")?MimeTypes.TEXT_VTT:MimeTypes.APPLICATION_SUBRIP;
            external=uri.toString();clear(C.TRACK_TYPE_TEXT,false);
            load(current,video.getCurrentPosition(),pausedForPicker);
        }catch(Exception e){notice("Choose an SRT or WebVTT file");video.setPlayWhenReady(pausedForPicker);}
    }
    void clear(int type,boolean disable){
        video.setTrackSelectionParameters(video.getTrackSelectionParameters().buildUpon()
            .clearOverridesOfType(type).setTrackTypeDisabled(type,disable).build());
    }
    void switchFile(String url){
        if(current.equals(url))return;
        lastChange=SystemClock.elapsedRealtime();checkpoint();
        load(url,video.getCurrentPosition(),video.getPlayWhenReady());
    }
    void adapt(boolean force){
        if(!autoFiles||urls==null||!ready||(!force&&!video.isPlaying())||(!force&&SystemClock.elapsedRealtime()-lastChange<30000))return;
        long bps=androidx.media3.exoplayer.upstream.DefaultBandwidthMeter.getSingletonInstance(this).getBitrateEstimate();
        int target=Renditions.target(bps);
        String best=null;int diff=Integer.MAX_VALUE;
        for(int i=0;i<urls.length;i++){
            if(failed.contains(urls[i]))continue;
            int h=Integer.parseInt(names[i].replace("p",""));
            int distance=h<=target?target-h:2000+h;
            if(distance<diff){diff=distance;best=urls[i];}
        }
        if(best!=null)switchFile(best);
    }
    void options(int which){
        if(!ready){notice("Loading track information…");return;}
        if(which==3){
            float[] rates={.5f,.75f,1,1.25f,1.5f,1.75f,2};
            String[] labels=new String[rates.length];
            for(int i=0;i<rates.length;i++)labels[i]=(rates[i]==rate?"✓ ":"")+rates[i]+"×";
            new AlertDialog.Builder(this).setTitle("Playback speed").setItems(labels,(d,i)->speed(rates[i])).show();return;
        }
        int type=which==0?C.TRACK_TYPE_VIDEO:which==1?C.TRACK_TYPE_AUDIO:C.TRACK_TYPE_TEXT;
        java.util.List<String> labels=new java.util.ArrayList<>();
        java.util.List<Runnable> actions=new java.util.ArrayList<>();
        boolean multi=urls!=null&&names!=null&&urls.length>1&&urls.length==names.length;
        boolean files=multi&&getIntent().getBooleanExtra("wiki",false);
        Format now=video.getVideoFormat();
        boolean overridden=false;
        for(TrackSelectionOverride o:video.getTrackSelectionParameters().overrides.values())if(o.getType()==type)overridden=true;
        int videoOptions=0;
        for(Tracks.Group g:video.getCurrentTracks().getGroups())if(g.getType()==C.TRACK_TYPE_VIDEO)
            for(int i=0;i<g.length;i++)if(g.isTrackSupported(i))videoOptions++;
        if(which==0){
            if(files||videoOptions>1){
            if(!files||autoFiles)labels.add((!overridden?"✓ ":"")+"Auto"+(now!=null&&now.height>0?"  ·  "+now.height+"p":""));
            else labels.add("Auto");
            actions.add(()->{clear(type,false);autoFiles=files;adapt(true);});
            }
            if(multi)for(int k=0;k<urls.length;k++){
                String url=urls[k];labels.add((url.equals(current)&&!autoFiles?"✓ ":"")+names[k]);
                actions.add(()->{autoFiles=false;clear(type,false);switchFile(url);});
            }
        }
        if(which==2){
            labels.add("Subtitles off");actions.add(()->{clear(type,true);captions.setText("");});
            labels.add("Load .srt or .vtt file…");actions.add(this::pickSub);
        }
        int count=0;
        for(Tracks.Group group:video.getCurrentTracks().getGroups()){
            if(group.getType()!=type||(files&&which==0))continue;
            for(int k=0;k<group.length;k++){
                if(!group.isTrackSupported(k))continue;
                final int index=k;
                Format f=group.getTrackFormat(k);
                String lang=displayLanguage(f.language);
                String label=which==0?(f.height>0?f.height+"p":"Video"):(f.label==null?lang:f.label+" · "+lang);
                if(which!=2&&f.bitrate>0)label+="  ·  "+(f.bitrate/1000)+" kbps";
                if(which==1&&f.channelCount>0)label+="  ·  "+f.channelCount+" ch";
                labels.add((group.isTrackSelected(k)&&(which!=0||overridden)?"✓ ":"")+label);
                count++;
                actions.add(()->{
                    video.setTrackSelectionParameters(video.getTrackSelectionParameters().buildUpon()
                        .setTrackTypeDisabled(type,false).setOverrideForType(new TrackSelectionOverride(group.getMediaTrackGroup(),index)).build());
                    if(which==1){
                        String value=f.language==null?"und":f.language;
                        db.edit().putString(audioKey(),value).apply();
                        notice("Audio · "+displayLanguage(value));
                    }
                });
            }
        }
        String title=which==0?(count<=1&&!multi?"Quality · single source":"Video quality"):which==1?"Audio languages":"Subtitles";
        if(which==2&&count==0)title="No embedded subtitles";
        if(labels.isEmpty()){notice(which==0?"No selectable video quality":"No playable audio tracks in this source");return;}
        new AlertDialog.Builder(this).setTitle(title).setItems(labels.toArray(new String[0]),(d,i)->actions.get(i).run()).show();
    }
    String audioKey(){return (narrated?"bunnyAudio:":"audio:")+getIntent().getIntExtra("profile",1);}
    final Runnable hideTracks=()->{
        if(this.ready && video.isPlaying() && !tracks.hasFocus() && !this.scrubbing) hidePanel();
    };
    void hidePanel(){tracks.setVisibility(View.GONE);transport.setVisibility(View.GONE);timeline.setVisibility(View.GONE);}
    void reveal(){
        if(!ready||isInPictureInPictureMode())return;
        transport.setVisibility(View.VISIBLE);timeline.setVisibility(View.VISIBLE);tracks.setVisibility(View.VISIBLE);timer.removeCallbacks(hideTracks);timer.postDelayed(hideTracks,5500);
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
        if(video.isPlaying())video.pause();else video.play();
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
            int total=video.getDuration()>0?(int)video.getDuration():0,pos=(int)video.getCurrentPosition();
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
        hidePanel();surface.setOnClickListener(v->reveal());timer.post(tick);
    }
    SharedPreferences db;
    String key;
    boolean ready,finished,checking,rendered,reported,fullHd;
    int generation;
    final Runnable stall=()->{
        if(video!=null&&!isFinishing()&&video.getPlayWhenReady()&&
            video.getPlaybackState()==Player.STATE_BUFFERING&&Failover.next(urls,failed)!=null)
            recover("Buffer timeout");
    };
    void recover(String reason){
        timer.removeCallbacks(stall);
        ready=false;failed.add(current);
        String original=getIntent().getBooleanExtra("wiki",false)?getIntent().getStringExtra("url"):null;
        String next=Failover.choose(original,urls,failed);
        if(next==null){
            if(checking)report("Failed · "+reason);
            else{notice("Playback unavailable · "+reason);finish();}
            return;
        }
        long position=video.getCurrentPosition();
        int token=generation;
        if(!checking)notice("Trying another stream");
        timer.post(()->{
            if(!isDestroyed()&&!isFinishing()&&token==generation&&!reported){
                autoFiles=next.equals(original);
                load(next,position,video.getPlayWhenReady());
            }
        });
    }
    void report(String result){
        if(reported||isFinishing()||isDestroyed())return;
        reported=true;video.pause();timer.removeCallbacks(stall);
        new AlertDialog.Builder(this).setTitle("Playback check").setMessage(result)
            .setPositiveButton("Done",(d,i)->finish()).setOnCancelListener(d->finish()).show();
    }
    final Runnable checkFrame=new Runnable(){
        public void run(){
            if(reported||isFinishing()||isDestroyed())return;
            if(fullHd){
                VideoSize size=video.getVideoSize();
                if(rendered&&video.isPlaying()&&video.getCurrentPosition()>=5000&&video.getAudioFormat()!=null&&size.height>0){
                    report((Film.fullHd(size.width,size.height)?"Passed · Full HD":"1080p not confirmed")
                        +"\nRendered video · "+size.width+" × "+size.height+"\nAudio track · "+video.getAudioFormat().sampleMimeType);
                }else timer.postDelayed(this,300);
                return;
            }
            if(rendered&&video.isPlaying()&&video.getCurrentPosition()>=3000&&video.getAudioFormat()!=null
                    &&failed.contains("asset:///missing-test-video.mp4")&&current.startsWith("https://")){
                report("Passed · Missamma\nBackup played for 3 seconds.\nVideo rendered · "+video.getVideoSize().height+"p\nAudio track · "+video.getAudioFormat().sampleMimeType);
            }else timer.postDelayed(this,300);
        }
    };
    final Handler timer=new Handler(Looper.getMainLooper());
    final Runnable save=new Runnable(){
        public void run(){checkpoint();timer.postDelayed(this,5000);}
    };
    void checkpoint(){
        if(!checking&&ready&&!finished&&video.getCurrentPosition()>0)
            db.edit().putInt(key,(int)video.getCurrentPosition()).apply();
    }
    protected void onCreate(Bundle state){
        super.onCreate(state);
        if(!Session.valid()){Session.lock(this);return;}
        db=getSharedPreferences("shelf",0);key=getIntent().getStringExtra("key");
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        FrameLayout frame=new FrameLayout(this);frame.setBackgroundColor(Color.BLACK);
        video=new ExoPlayer.Builder(this).build();
        surface=new SurfaceView(this);surface.setFocusable(true);video.setVideoSurfaceView(surface);
        frame.addView(surface,new FrameLayout.LayoutParams(-1,-1,Gravity.CENTER));
        ProgressBar wait=new ProgressBar(this);frame.addView(wait,new FrameLayout.LayoutParams(-2,-2,Gravity.CENTER));
        current=getIntent().getStringExtra("url");
        fullHd=getIntent().getBooleanExtra("fullHd",false);
        checking=getIntent().getBooleanExtra("check",false);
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
        captions=stamp();captions.setTextSize(19);captions.setShadowLayer(6,0,2,Color.BLACK);
        captions.setBackgroundColor(0xaa000000);captions.setPadding(dp(6),0,dp(6),0);
        captions.setVisibility(View.GONE);
        FrameLayout.LayoutParams cp=new FrameLayout.LayoutParams(-2,-2,Gravity.BOTTOM|Gravity.CENTER_HORIZONTAL);
        cp.bottomMargin=dp(68);frame.addView(captions,cp);
        narrated=getIntent().getBooleanExtra("narrated",false);
        String preferred=db.getString(audioKey(),narrated?"te":"");
        if(!preferred.isEmpty())video.setTrackSelectionParameters(video.getTrackSelectionParameters().buildUpon().setPreferredAudioLanguage(preferred).build());
        video.addListener(new Player.Listener(){
            public void onTracksChanged(Tracks currentTracks){
                for(Tracks.Group group:currentTracks.getGroups())if(group.getType()==C.TRACK_TYPE_AUDIO){
                    for(int i=0;i<group.length;i++)if(group.isTrackSelected(i)){
                        String language=displayLanguage(group.getTrackFormat(i).language);
                        Button audio=(Button)tracks.getChildAt(1);
                        audio.setText(language.equals("Original soundtrack")||language.equals("Original")?"Audio":"Audio · "+language);
                        audio.setContentDescription("Audio language · "+language);
                    }
                }
            }
            public void onCues(androidx.media3.common.text.CueGroup group){
                StringBuilder text=new StringBuilder();
                for(androidx.media3.common.text.Cue cue:group.cues)if(cue.text!=null){
                    if(text.length()>0)text.append("\n");text.append(cue.text);
                }
                captions.setText(text);captions.setVisibility(text.length()>0?View.VISIBLE:View.GONE);
            }
            public void onVideoSizeChanged(VideoSize size){fit(frame,size);}
            public void onRenderedFirstFrame(){rendered=true;}
            public void onEvents(Player player,Player.Events events){
                if(events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)||events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED)){
                    timer.removeCallbacks(stall);
                    if(player.getPlayWhenReady()&&player.getPlaybackState()==Player.STATE_BUFFERING)
                        timer.postDelayed(stall,18000);
                }
            }
            public void onPlaybackStateChanged(int state){
                wait.setVisibility(state==Player.STATE_BUFFERING?View.VISIBLE:View.GONE);
                if(state==Player.STATE_READY){
                    ready=true;reveal();timer.removeCallbacks(save);timer.postDelayed(save,5000);
                }else if(state==Player.STATE_ENDED){finished=true;db.edit().remove(key).apply();finish();}
            }
            public void onPlayerError(PlaybackException error){
                recover(error.getErrorCodeName());
            }
        });
        frame.addOnLayoutChangeListener((v,l,t,r,b,ol,ot,or,ob)->{
            if(video!=null&&(r-l!=or-ol||b-t!=ob-ot))fit(frame,video.getVideoSize());
        });
        urls=getIntent().getStringArrayExtra("variants");names=getIntent().getStringArrayExtra("qualities");
        autoFiles=getIntent().getBooleanExtra("wiki",false);lastChange=SystemClock.elapsedRealtime()-20000;
        external=getIntent().getStringExtra("sub");
        if(checking){
            timer.post(checkFrame);
            timer.postDelayed(()->report("Not confirmed within 45 seconds. Check connection and retry."),45000);
        }
        load(current,checking?0:db.getInt(key,0),true);surface.requestFocus();
    }
    void fit(FrameLayout frame,VideoSize s){
        if(s.width<=0||s.height<=0||frame.getWidth()==0||frame.getHeight()==0)return;
        float ratio=s.width*s.pixelWidthHeightRatio/s.height;
        int w=Math.min(frame.getWidth(),Math.round(frame.getHeight()*ratio));
        surface.setLayoutParams(new FrameLayout.LayoutParams(w,Math.round(w/ratio),Gravity.CENTER));
    }
    public boolean dispatchKeyEvent(KeyEvent e){
        if(ready){
            int k=e.getKeyCode();
            if(tracks.hasFocus()){
                if(k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_BACK){
                    if(e.getAction()==KeyEvent.ACTION_UP){surface.requestFocus();hidePanel();}return true;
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
        if(!checking&&video!=null&&video.isPlaying()&&getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)){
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
    protected void onDestroy(){timer.removeCallbacksAndMessages(null);if(video!=null){video.release();}super.onDestroy();}
}
