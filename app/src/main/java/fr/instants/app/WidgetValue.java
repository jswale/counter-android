package fr.instants.app;

import android.content.Context;
import java.text.NumberFormat;

final class WidgetValue {
    static long scale(long seconds) { return seconds<60?1:seconds<3600?60:seconds<86400?3600:86400; }
    static long number(long seconds) { return seconds/scale(seconds); }
    static String numberText(Context c,long seconds) {
        return NumberFormat.getIntegerInstance(c.getResources().getConfiguration().getLocales().get(0)).format(number(seconds));
    }
    static String unit(Context c,long seconds) {
        long scale=scale(seconds),n=number(seconds);
        if(scale==1)return c.getString(R.string.unit_seconds);
        if(scale==60)return c.getString(R.string.unit_minutes);
        return c.getResources().getQuantityString(scale==3600?R.plurals.unit_hours:R.plurals.unit_days,(int)Math.min(n,Integer.MAX_VALUE));
    }
    static long nextChange(Counter t,long now) {
        long s=t.seconds(now),scale=scale(s);
        if(t.reference>now&&!t.countdown)return t.reference+1000;
        if(t.countdown){
            if(s==0)return Long.MAX_VALUE;
            long until=scale==1?1:s%scale+1;
            return Math.max(now+1,t.reference-(s-until)*1000);
        }
        return t.reference+(s/scale+1)*scale*1000;
    }
}
