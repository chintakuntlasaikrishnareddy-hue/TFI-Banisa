package app.tfibanisa;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.text.InputFilter;
import android.view.*;
import android.widget.*;
import java.io.*;

final class Profiles {
    final Cinema h;
    final SharedPreferences prefs;
    static final String[] icons={"🦊","🐼","🐯","🐨","🐸","🦁","🐙","🚀","🎬","🎧","🌙","🤖"};
    static final int[] colors={0xff683728,0xff31575a,0xff574332,0xff3c395e,0xff2d5336,0xff632e41};
    Profiles(Cinema host){h=host;prefs=h.getSharedPreferences("appearance",0);}
    String name(int id){return prefs.getString("name"+id,"Profile "+id);}
    File file(int id){return new File(h.getFilesDir(),"profile-"+id+".jpg");}
    TextView face(int id,int size){
        int index=prefs.getInt("icon"+id,id-1);
        TextView v=h.label("",size/2,Cinema.PAPER);v.setGravity(Gravity.CENTER);v.setPadding(0,0,0,0);
        h.focus(v,colors[id%colors.length]);v.setOutlineProvider(new ViewOutlineProvider(){
            public void getOutline(View view,Outline o){o.setOval(0,0,view.getWidth(),view.getHeight());}
        });v.setClipToOutline(true);v.setContentDescription(name(id));
        if(index<0){
            Bitmap b=BitmapFactory.decodeFile(file(id).getAbsolutePath());
            if(b!=null){v.setBackground(new BitmapDrawable(h.getResources(),b));GradientDrawable ring=new GradientDrawable();ring.setShape(GradientDrawable.OVAL);ring.setStroke(h.dp(2),Cinema.GOLD);v.setForeground(ring);
                v.setOnFocusChangeListener((view,on)->ring.setStroke(h.dp(on?4:2),on?Color.WHITE:Cinema.GOLD));return v;}
            index=id-1;
        }
        v.setText(icons[index]);v.setFocusable(false);return v;
    }
    void open(){
        LinearLayout outer=h.stack(false);outer.setPadding(h.dp(14),h.dp(8),h.dp(14),h.dp(12));
        AlertDialog dialog=new AlertDialog.Builder(h).setTitle("Who's watching?").setView(outer).create();
        for(int i=1;i<=3;i++){
            int id=i;
            LinearLayout row=h.stack(true);row.setGravity(Gravity.CENTER_VERTICAL);
            row.addView(face(id,42),h.dp(42),h.dp(42));
            TextView select=h.button(name(id),()->{dialog.dismiss();h.db.edit().putInt("profile",id).apply();h.recreate();});
            select.setTextColor(id==h.profile?Cinema.GOLD:Cinema.PAPER);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(h.dp(7),h.dp(5),0,h.dp(5));
            row.addView(select,lp);row.addView(h.button("Edit",()->{dialog.dismiss();edit(id);}));outer.addView(row);
        }
        if(!Cloud.token.isEmpty()||h.getSharedPreferences("local_access",0).contains("hash"))outer.addView(h.button("Change password",()->{
            dialog.dismiss();
            h.startActivity(new Intent(h,Access.class).putExtra("change",true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
        }));
        if(!Cloud.token.isEmpty()){
            if(Cloud.id.startsWith("+"))outer.addView(h.button("Verify alert email",()->{dialog.dismiss();Cloud.link(h);}));
            outer.addView(h.button("Sign out everywhere",()->{dialog.dismiss();Cloud.signOut(h);}));
        }
        outer.addView(h.button("Lock & sign out",()->{dialog.dismiss();Session.lock(h);}));
        dialog.show();
    }
    void edit(int id){
        LinearLayout form=h.stack(false);form.setPadding(h.dp(15),0,h.dp(15),0);
        EditText input=new EditText(h);input.setSingleLine();input.setText(name(id));input.setSelectAllOnFocus(true);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(24)});form.addView(input);
        form.addView(h.label("Choose an avatar",14,Cinema.GOLD));
        final int[] choice={prefs.getInt("icon"+id,id-1)};
        TextView[] buttons=new TextView[icons.length];
        for(int r=0;r<3;r++){
            LinearLayout row=h.stack(true);
            for(int j=0;j<4;j++){
                int n=r*4+j;
                TextView b=buttons[n]=h.button(icons[n],()->{
                    choice[0]=n;
                    for(int k=0;k<buttons.length;k++)buttons[k].setText((k==n?"✓ ":"")+icons[k]);
                });
                b.setTextSize(21);b.setPadding(0,0,0,0);
                if(choice[0]==n)b.setText("✓ "+icons[n]);
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,h.dp(50),1);
                lp.setMargins(4,4,4,4);row.addView(b,lp);
            }
            form.addView(row);
        }
        ScrollView scroll=new ScrollView(h);scroll.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(h).setTitle("Edit profile").setView(scroll)
            .setPositiveButton("Save",null).setNegativeButton("Cancel",null).setNeutralButton("Pick photo",null).show();
        dialog.getButton(-1).setOnClickListener(v->{
            String value=input.getText().toString().trim();
            if(value.isEmpty()){input.setError("Enter a name");return;}
            prefs.edit().putString("name"+id,value).putInt("icon"+id,choice[0]).apply();
            if(choice[0]>=0)file(id).delete();
            dialog.dismiss();h.recreate();
        });
        dialog.getButton(-3).setOnClickListener(v->{
            String value=input.getText().toString().trim();
            if(value.isEmpty()){input.setError("Enter a name");return;}
            prefs.edit().putString("pending"+id,value).apply();
            dialog.dismiss();h.launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*"),70+id);
        });
    }
    void photo(int id,Uri uri){
        new Thread(()->{
            try{
                BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
                try(InputStream in=h.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
                if(opt.outWidth<=0||opt.outHeight<=0)throw new IOException();
                opt.inJustDecodeBounds=false;opt.inSampleSize=1;
                while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>1024)opt.inSampleSize*=2;
                Bitmap raw;
                try(InputStream in=h.getContentResolver().openInputStream(uri)){raw=BitmapFactory.decodeStream(in,null,opt);}
                if(raw==null)throw new IOException();
                try(InputStream in=h.getContentResolver().openInputStream(uri)){
                    android.media.ExifInterface ex=new android.media.ExifInterface(in);
                    Matrix m=new Matrix();
                    switch(ex.getAttributeInt("Orientation",1)){
                        case 2:m.setScale(-1,1);break;
                        case 3:m.setRotate(180);break;
                        case 4:m.setScale(1,-1);break;
                        case 5:m.setRotate(90);m.postScale(-1,1);break;
                        case 6:m.setRotate(90);break;
                        case 7:m.setRotate(270);m.postScale(-1,1);break;
                        case 8:m.setRotate(270);break;
                    }
                    if(!m.isIdentity())raw=Bitmap.createBitmap(raw,0,0,raw.getWidth(),raw.getHeight(),m,true);
                }catch(IOException ignored){}
                int side=Math.min(raw.getWidth(),raw.getHeight());
                int x=(raw.getWidth()-side)/2,y=(raw.getHeight()-side)/2;
                try{
                    int width=raw.getWidth()&~1;
                    if(width>0){
                        Bitmap rgb=Bitmap.createBitmap(width,raw.getHeight(),Bitmap.Config.RGB_565);
                        new Canvas(rgb).drawBitmap(raw,0,0,null);
                        android.media.FaceDetector.Face[] faces=new android.media.FaceDetector.Face[1];
                        if(new android.media.FaceDetector(width,rgb.getHeight(),1).findFaces(rgb,faces)>0){
                            PointF eyes=new PointF();faces[0].getMidPoint(eyes);
                            side=Math.min(side,Math.max(side/3,Math.round(faces[0].eyesDistance()*4.6f)));
                            x=Math.max(0,Math.min(raw.getWidth()-side,Math.round(eyes.x-side*.5f)));
                            y=Math.max(0,Math.min(raw.getHeight()-side,Math.round(eyes.y-side*.42f)));
                        }
                        rgb.recycle();
                    }
                }catch(RuntimeException ignored){}
                Bitmap crop=Bitmap.createBitmap(raw,x,y,side,side);
                Bitmap thumb=Bitmap.createScaledBitmap(crop,256,256,true);
                File temp=File.createTempFile("avatar",".tmp",h.getFilesDir());
                try(OutputStream out=new FileOutputStream(temp)){if(!thumb.compress(Bitmap.CompressFormat.JPEG,92,out))throw new IOException();}
                if(!temp.renameTo(file(id)))throw new IOException();
                prefs.edit().putInt("icon"+id,-1).putString("name"+id,prefs.getString("pending"+id,name(id))).remove("pending"+id).apply();
                h.runOnUiThread(()->{if(!h.isDestroyed()&&!h.isFinishing())h.recreate();});
            }catch(Exception e){h.runOnUiThread(()->h.toast("Could not read photo. Try a JPEG or PNG."));}
        }).start();
    }
}
