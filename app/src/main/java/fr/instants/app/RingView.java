package fr.instants.app;

import android.content.Context;
import android.graphics.*;
import android.view.View;

final class RingView extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color,track;
    private float progress;
    RingView(Context c,int color,int track,int stroke){super(c);this.color=color;this.track=track;paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(stroke);paint.setStrokeCap(Paint.Cap.ROUND);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    /** A countdown fills up to its deadline; a chronometer has no end, so its ring follows the current 24 hours. */
    static float progress(Counter t,long now){
        long s=t.seconds(now);
        if(!t.countdown)return s%86400/86400f;
        return s==0?1:Math.max(0,Math.min(1,1-s*1000f/Math.max(1000,t.duration)));
    }
    void set(float value){progress=value;invalidate();}
    @Override protected void onDraw(Canvas canvas){
        float half=paint.getStrokeWidth()/2,w=getWidth()-half,h=getHeight()-half;
        paint.setColor(track);canvas.drawArc(half,half,w,h,0,360,false,paint);
        if(progress>0){paint.setColor(color);canvas.drawArc(half,half,w,h,-90,360*progress,false,paint);}
    }
}
