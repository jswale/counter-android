package fr.instants.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.View;
import android.widget.RemoteViews;

public class CounterWidget extends AppWidgetProvider {
    static final String TICK="fr.instants.TICK";
    public static void bind(Context c,int id,String counter){c.getSharedPreferences("widgets",0).edit().putString("widget_"+id,counter).apply();update(c,AppWidgetManager.getInstance(c),id);schedule(c);}
    public static void refresh(Context c){AppWidgetManager m=AppWidgetManager.getInstance(c);for(int id:m.getAppWidgetIds(new ComponentName(c,CounterWidget.class)))update(c,m,id);schedule(c);}
    static RemoteViews views(Context c,Counter t,int id,Bundle options,long now){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
        Intent open=new Intent(c,MainActivity.class).setData(android.net.Uri.parse("instants://widget/"+id));
        if(t!=null)open.putExtra("counter",t.id);
        v.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(c,id,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
        String name=t==null?"Instants":t.name.trim();
        v.setTextViewText(R.id.widget_name,name);
        v.setViewVisibility(R.id.widget_name,name.isEmpty()?View.GONE:View.VISIBLE);
        long seconds=t==null?0:t.seconds(now);
        v.setTextViewText(R.id.widget_number,t==null?c.getString(R.string.widget_open):WidgetValue.numberText(c,seconds));
        v.setTextViewText(R.id.widget_unit,t==null?c.getString(R.string.widget_missing):WidgetValue.unit(c,seconds));
        int background=t==null?c.getColor(R.color.card_background):t.color;
        int foreground=ThemeColors.onWidget(background);
        v.setInt(R.id.widget_background,"setColorFilter",background);
        v.setTextColor(R.id.widget_name,foreground);
        v.setTextColor(R.id.widget_number,foreground);
        v.setTextColor(R.id.widget_unit,foreground);
        int width=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,40);
        int height=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,40);
        v.setTextViewTextSize(R.id.widget_number,android.util.TypedValue.COMPLEX_UNIT_SP,width>=100&&height>=90?40:28);
        return v;
    }
    static void update(Context c,AppWidgetManager m,int id){
        Counter t=Counter.find(c,c.getSharedPreferences("widgets",0).getString("widget_"+id,""));
        m.updateAppWidget(id,views(c,t,id,m.getAppWidgetOptions(id),System.currentTimeMillis()));
    }
    static void schedule(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        AlarmManager alarm=c.getSystemService(AlarmManager.class);
        PendingIntent pending=PendingIntent.getBroadcast(c,0,new Intent(c,CounterWidget.class).setAction(TICK),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent boundary=PendingIntent.getBroadcast(c,1,new Intent(c,CounterWidget.class).setAction(TICK),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        alarm.cancel(pending);alarm.cancel(boundary);
        long now=System.currentTimeMillis(),next=Long.MAX_VALUE,deadline=Long.MAX_VALUE;
        for(int id:m.getAppWidgetIds(new ComponentName(c,CounterWidget.class))){
            Counter t=Counter.find(c,c.getSharedPreferences("widgets",0).getString("widget_"+id,""));
            if(t==null)continue;
            next=Math.min(next,WidgetValue.nextChange(t,now));
            if(t.countdown&&t.reference>now)deadline=Math.min(deadline,t.reference);
        }
        boolean exact=Build.VERSION.SDK_INT<31||alarm.canScheduleExactAlarms();
        // Visible number changes never wake the device; only the timer deadline can.
        if(next!=Long.MAX_VALUE){if(exact)alarm.setExact(AlarmManager.RTC,next,pending);else alarm.set(AlarmManager.RTC,next,pending);}
        if(deadline!=Long.MAX_VALUE){if(exact)alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,deadline,boundary);else alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,deadline,boundary);}
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)update(c,m,id);schedule(c);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle b){
        Counter t=Counter.find(c,c.getSharedPreferences("widgets",0).getString("widget_"+id,""));
        m.updateAppWidget(id,views(c,t,id,b,System.currentTimeMillis()));
    }
    @Override public void onDeleted(Context c,int[] ids){for(int id:ids)c.getSharedPreferences("widgets",0).edit().remove("widget_"+id).apply();schedule(c);}
    @Override public void onReceive(Context c,Intent i){super.onReceive(c,i);if("fr.instants.PIN".equals(i.getAction())){int id=i.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);String key=i.getStringExtra("counter");if(id!=-1&&key!=null)bind(c,id,key);}else if(TICK.equals(i.getAction())||Intent.ACTION_BOOT_COMPLETED.equals(i.getAction())||Intent.ACTION_TIME_CHANGED.equals(i.getAction())||Intent.ACTION_TIMEZONE_CHANGED.equals(i.getAction())||Intent.ACTION_LOCALE_CHANGED.equals(i.getAction()))refresh(c);}
}
