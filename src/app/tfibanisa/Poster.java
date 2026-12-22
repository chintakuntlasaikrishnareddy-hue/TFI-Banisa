package app.tfibanisa;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Screen-printed geometric covers generated locally, without downloaded artwork. */
final class Poster extends View {
    static final int[] inks={0xffcb432d,0xff24576a,0xff553566,0xff99552e,0xff136459,0xff354679};
    final int seed;
    final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    Poster(Context c,String name){super(c);seed=name.hashCode()&0x7fffffff;}
    protected void onDraw(Canvas c){
        float w=getWidth(),h=getHeight();
        int ink=inks[seed%inks.length];
        c.drawColor(ink);
        p.setColor(0xffffdf99);
        float x=w*(.52f+(seed%5)*.07f);
        c.drawCircle(x,h*.36f,Math.min(w*.34f,h*.33f),p);
        p.setColor(0x58111219);
        for(int i=0;i<8;i++)c.drawRect(0,h*(.34f+i*.044f),w,h*(.35f+i*.046f),p);
        p.setColor(0xff19171d);
        for(int i=0;i<13;i++){
            float y=h*(.43f+((seed>>(i%16))&7)*.042f);
            c.drawRect(i*w/13,y,(i+1)*w/13+1,h,p);
        }
        p.setShader(new LinearGradient(0,h*.26f,0,h,0x00110f13,0xff100e13,Shader.TileMode.CLAMP));
        c.drawRect(0,0,w,h,p);p.setShader(null);
    }
}
