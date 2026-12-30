package fr.instants.app;

import android.app.*;
import android.appwidget.*;
import android.content.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** Dependency-free device checks. Run only on an emulator/test device. */
public class CounterChecks extends Instrumentation {
    int checks=0;
    void check(boolean ok,String name){if(!ok)throw new AssertionError(name);checks++;}
    @Override public void onCreate(Bundle args){super.onCreate(args);start();}
    @Override public void onStart(){
        Bundle report=new Bundle();Context c=getTargetContext();
        SharedPreferences settings=c.getSharedPreferences("settings",0);int styleBackup=settings.getInt("style",0);settings.edit().putInt("style",0).commit();
        String backup=c.getSharedPreferences("instants",0).getString("counters","[]");
        try{
            widgetChecks(c);
            themeChecks(c);
            styleChecks(c);
            check(Counter.format(0).equals("0 s"),"zero");check(Counter.format(59).equals("59 s"),"seconds");
            check(Counter.format(60).equals("1 min 0 s"),"minutes boundary");
            check(Counter.format(3600).equals("1 h 0 min 0 s"),"hours boundary");
            check(Counter.format(86400).equals("1 j 0 h 0 min"),"days boundary");
            long now=System.currentTimeMillis();Counter up=new Counter();up.name="Depuis le début 🌱";up.reference=now-90061000;up.color=0xff86d9ff;
            check(up.seconds(now)==90061,"elapsed time");Counter down=new Counter();down.name="Prochaine aventure ✈️";down.countdown=true;down.reference=now+3600000;down.duration=3600000;
            check(down.seconds(now)==3600,"remaining time");check(down.seconds(now+4000000)==0,"expired clamp");
            check(up.seconds(now-100000000)==0,"future start clamp");
            Counter blank=new Counter();check(blank.title().equals("Chronomètre"),"optional name");blank.countdown=true;check(blank.title().equals("Compte à rebours"),"optional countdown name");
            ArrayList<Counter> list=new ArrayList<>();list.add(up);list.add(down);Counter.save(c,list);
            Counter loaded=Counter.find(c,up.id);check(loaded.name.equals(up.name)&&loaded.color==up.color&&loaded.reference==up.reference,"persistence emoji color date");
            long deadline=down.reference;down.reset();check(down.reference==deadline,"countdown deadline cannot reset");
            Counter resetChrono=new Counter();resetChrono.reference=0;resetChrono.reset();check(Math.abs(resetChrono.reference-System.currentTimeMillis())<1000,"chronometer reset");
            historyChecks(c);
            Counter.put(c,down);check(Counter.all(c).size()==2,"update no duplicate");
            MainActivity activity=(MainActivity)startActivitySync(new Intent(c,MainActivity.class).putExtra("counter",up.id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            waitForIdleSync();runOnMainSync(()->{check(activity.selected.equals(up.id),"widget detail routing");check(findText(activity.page,up.name),"detail title");check(findText(activity.page,"↺  Réinitialiser"),"chrono reset visible");activity.selected=down.id;activity.render();check(!findText(activity.page,"↺  Réinitialiser"),"countdown reset absent");activity.back();check(activity.selected==null,"back to list");check(findText(activity.page,down.name),"both counters listed");check(!findText(activity.page,activity.date(down.reference)+"   ·   Voir le détail →"),"list without date or detail label");});
            runOnMainSync(()->{
                for(int style=0;style<MainActivity.STYLES.length;style++){
                    String name=MainActivity.STYLES[style];activity.setStyle(style);
                    check(activity.style()==style,name+" saved");check(findText(activity.page,up.name)&&findText(activity.page,down.name),name+" list");
                    activity.selected=up.id;activity.render();check(findText(activity.page,"↺  Réinitialiser")&&findText(activity.page,"Ajouter un widget"),name+" chronometer detail");
                    activity.selected=down.id;activity.render();check(findText(activity.page,down.name)&&!findText(activity.page,"↺  Réinitialiser"),name+" countdown detail");
                    activity.back();
                }
                activity.setStyle(0);
            });
            Counter past=Counter.find(c,up.id);past.history.add(new long[]{0,3600000});past.history.add(new long[]{3600000,10800000});Counter.put(c,past);
            runOnMainSync(()->{
                for(int style=0;style<MainActivity.STYLES.length;style++){
                    activity.setStyle(style);activity.selected=up.id;activity.render();check(findText(activity.page,"Historique · moyenne 1 h 30 min 0 s  ›"),MainActivity.STYLES[style]+" average");
                    activity.selected=down.id;activity.render();check(!findText(activity.page,"Historique  ›"),MainActivity.STYLES[style]+" countdown without history");activity.back();
                }
                activity.setStyle(0);View runs=activity.history(past);
                check(findText(runs,"MOYENNE SUR 2 DURÉES")&&findText(runs,"1 h 0 min 0 s")&&findText(runs,"2 h 0 min 0 s"),"history list");
                activity.editor(past);
            });
            waitForIdleSync();click("Enregistrer");waitForIdleSync();
            check(Counter.find(c,up.id).history.size()==2,"editing keeps history");
            runOnMainSync(()->activity.back());
            waitForIdleSync();SystemClock.sleep(1000);
            android.graphics.Bitmap screenshot=getUiAutomation().takeScreenshot();
            if(screenshot!=null){try(java.io.FileOutputStream out=new java.io.FileOutputStream(new java.io.File(c.getExternalFilesDir(null),"preview.png"))){screenshot.compress(android.graphics.Bitmap.CompressFormat.PNG,100,out);}screenshot.recycle();}
            runOnMainSync(()->activity.editor(null));waitForIdleSync();
            click("Enregistrer");waitForIdleSync();
            check(Counter.all(c).size()==3,"create through UI with optional name");
            runOnMainSync(()->{check(activity.selected!=null,"created detail opened");activity.back();});
            // Render the actual RemoteViews through an AppWidgetHost, exercising 1x1 and resize.
            runOnMainSync(()->{
                AppWidgetHost host=new AppWidgetHost(c,92);int widget=host.allocateAppWidgetId();
                try{
                    CounterWidget.bind(c,widget,up.id);
                    android.widget.RemoteViews views=new android.widget.RemoteViews(c.getPackageName(),R.layout.widget);
                    check(views.apply(c,new android.widget.FrameLayout(c))!=null,"widget layout inflation");
                    Bundle size=new Bundle();size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,180);size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,120);
                    new CounterWidget().onAppWidgetOptionsChanged(c,AppWidgetManager.getInstance(c),widget,size);
                    check(c.getSharedPreferences("widgets",0).getString("widget_"+widget,"").equals(up.id),"widget association");
                    new CounterWidget().onDeleted(c,new int[]{widget});check(!c.getSharedPreferences("widgets",0).contains("widget_"+widget),"widget cleanup");
                }finally{host.deleteAppWidgetId(widget);}
                activity.finish();
            });
            list.remove(0);Counter.save(c,list);check(Counter.find(c,up.id)==null,"delete");
            report.putString("stream","OK — "+checks+" checks passed\n");finish(Activity.RESULT_OK,report);
        }catch(Throwable e){report.putString("stream","FAILED: "+e+"\n"+android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,report);}
        finally{c.getSharedPreferences("instants",0).edit().putString("counters",backup).commit();settings.edit().putInt("style",styleBackup).commit();CounterWidget.refresh(c);}
    }
    /** A slow device may show the dialog well after the app is idle. */
    void click(String label){
        for(int i=0;i<50;i++){
            android.view.accessibility.AccessibilityNodeInfo root=getUiAutomation().getRootInActiveWindow();
            if(root!=null)for(android.view.accessibility.AccessibilityNodeInfo node:root.findAccessibilityNodeInfosByText(label))if(node.isClickable()){check(node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK),label+" clicked");return;}
            SystemClock.sleep(200);
        }
        throw new AssertionError(label+" button not shown");
    }
    boolean findText(View v,String s){if(v instanceof TextView&&s.contentEquals(((TextView)v).getText()))return true;if(v instanceof ViewGroup){ViewGroup g=(ViewGroup)v;for(int i=0;i<g.getChildCount();i++)if(findText(g.getChildAt(i),s))return true;}return false;}
    void historyChecks(Context c){
        ArrayList<Counter> before=Counter.all(c);long now=System.currentTimeMillis();
        Counter t=new Counter();check(t.average()==0,"empty average");
        t.reference=now-100000;t.reset();check(t.history.size()==1&&t.history.get(0)[0]==now-100000&&t.history.get(0)[1]==t.reference,"reset records the run");
        t.reference=System.currentTimeMillis()-300000;t.reset();check(t.average()==200,"average of finished runs");
        t.reference=System.currentTimeMillis()+60000;t.reset();check(t.history.size()==2,"planned start not recorded");
        Counter.put(c,t);Counter loaded=Counter.find(c,t.id);check(loaded.history.size()==2&&loaded.history.get(1)[1]==t.history.get(1)[1],"history saved");
        t.countdown=true;t.reset();check(t.history.size()==2,"countdown not recorded");
        c.getSharedPreferences("instants",0).edit().putString("counters","[{\"id\":\"old\",\"countdown\":false,\"reference\":1}]").commit();
        check(Counter.find(c,"old").history.isEmpty(),"counters saved before history still load");
        Counter.save(c,before);
    }
    void widgetChecks(Context c){
        long[] seconds={0,59,60,3599,3600,86399,86400,172800};
        long[] expected={0,59,1,59,1,23,1,2};
        for(int i=0;i<seconds.length;i++)check(WidgetValue.number(seconds[i])==expected[i],"widget threshold "+seconds[i]);
        android.content.res.Configuration config=new android.content.res.Configuration(c.getResources().getConfiguration());
        config.setLocale(Locale.FRENCH);Context fr=c.createConfigurationContext(config);
        check(WidgetValue.unit(fr,3600).equals("heure"),"French singular");check(WidgetValue.unit(fr,7200).equals("heures"),"French plural");check(WidgetValue.unit(fr,172800).equals("jours"),"French days");
        config.setLocale(Locale.ENGLISH);Context en=c.createConfigurationContext(config);
        check(WidgetValue.unit(en,3600).equals("hour"),"English singular");check(WidgetValue.unit(en,172800).equals("days"),"English plural");
        config.setLocale(Locale.JAPANESE);check(WidgetValue.unit(c.createConfigurationContext(config),172800).equals("days"),"international English fallback");
        Counter t=new Counter();t.reference=1000000;t.countdown=true;
        check(WidgetValue.nextChange(t,t.reference-60000)==t.reference-59000,"countdown minutes to seconds");
        check(WidgetValue.nextChange(t,t.reference-59999)==t.reference-59000,"avoid zero-delay refresh loop");
        check(WidgetValue.nextChange(t,t.reference)==Long.MAX_VALUE,"expired refresh stops");
        t.countdown=false;check(WidgetValue.nextChange(t,t.reference+59999)==t.reference+60000,"chronometer next unit");
        runOnMainSync(()->{
            t.name="Un nom très long pour mon voyage ✈️";t.reference=System.currentTimeMillis()-172800000;
            Bundle size=new Bundle();size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,60);size.putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,60);
            View rendered=CounterWidget.views(fr,t,9876,size,System.currentTimeMillis()).apply(c,new FrameLayout(c));
            TextView title=rendered.findViewById(R.id.widget_name),number=rendered.findViewById(R.id.widget_number),unit=rendered.findViewById(R.id.widget_unit);
            check(title.getMaxLines()==1&&title.getEllipsize()==android.text.TextUtils.TruncateAt.END,"single-line truncated name");
            check(number.getText().toString().equals("2")&&unit.getText().toString().equals("jours"),"number and unit separate");
            t.name="";rendered=CounterWidget.views(en,t,9876,size,System.currentTimeMillis()).apply(c,new FrameLayout(c));
            check(rendered.findViewById(R.id.widget_name).getVisibility()==View.GONE,"empty name hidden");
        });
    }
    void styleChecks(Context c){
        check(MainActivity.rest(59).isEmpty(),"no remainder under a minute");check(MainActivity.rest(90061).equals("1 h 1 min"),"remainder after days");
        Counter t=new Counter();t.reference=1000000000L;t.countdown=true;t.duration=100000;
        check(RingView.progress(t,t.reference-100000)==0,"ring starts empty");check(Math.abs(RingView.progress(t,t.reference-25000)-.75f)<.001,"ring share elapsed");check(RingView.progress(t,t.reference+1)==1,"ring full at deadline");
        t.countdown=false;check(RingView.progress(t,t.reference+86400000L+43200000L)==.5f,"chronometer ring follows the day");
        AppWidgetProviderInfo info=null;for(AppWidgetProviderInfo i:AppWidgetManager.getInstance(c).getInstalledProviders())if(i.provider.getPackageName().equals(c.getPackageName()))info=i;
        check(info!=null&&info.previewImage!=0,"widget list preview image");if(Build.VERSION.SDK_INT>=31)check(info.previewLayout!=0,"widget list preview layout");
    }
    void themeChecks(Context c){
        android.content.res.Configuration config=new android.content.res.Configuration(c.getResources().getConfiguration());
        config.uiMode=(config.uiMode & ~android.content.res.Configuration.UI_MODE_NIGHT_MASK)|android.content.res.Configuration.UI_MODE_NIGHT_NO;
        Context light=c.createConfigurationContext(config);int lightBg=light.getColor(R.color.app_background);
        check(ThemeColors.luminance(lightBg)>.9,"light surface");
        int[] palette={0xffb9f681,0xff86d9ff,0xffc9b4ff,0xffffb1ce,0xffffc680,0xfff9e783};
        for(int color:palette){int text=ThemeColors.text(light,color);check((ThemeColors.luminance(lightBg)+.05)/(ThemeColors.luminance(text)+.05)>=4.5,"light counter contrast");}
        check(ThemeColors.onButton(light.getColor(R.color.accent))==android.graphics.Color.WHITE,"light accent button label");
        config.uiMode=(config.uiMode & ~android.content.res.Configuration.UI_MODE_NIGHT_MASK)|android.content.res.Configuration.UI_MODE_NIGHT_YES;
        Context dark=c.createConfigurationContext(config);
        check(ThemeColors.luminance(dark.getColor(R.color.app_background))<.02,"dark surface");
        check(ThemeColors.text(dark,palette[0])==palette[0],"dark original counter color");
        check(ThemeColors.onButton(palette[0])==0xff17211b,"pastel button label");
        android.view.ContextThemeWrapper themed=new android.view.ContextThemeWrapper(light,R.style.AppTheme);
        android.util.TypedValue attribute=new android.util.TypedValue();themed.getTheme().resolveAttribute(android.R.attr.isLightTheme,attribute,true);check(attribute.data!=0,"native dialogs light theme");
        themed=new android.view.ContextThemeWrapper(dark,R.style.AppTheme);themed.getTheme().resolveAttribute(android.R.attr.isLightTheme,attribute,true);check(attribute.data==0,"native dialogs dark theme");
    }
}
