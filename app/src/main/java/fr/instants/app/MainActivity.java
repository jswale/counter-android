package fr.instants.app;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.text.DateFormat;
import java.util.*;

public class MainActivity extends Activity {
    static final int CLASSIC=0,MOSAIC=1,RINGS=2,TYPOGRAPHIC=3; // saved in the settings: never renumber
    static final String[] STYLES={"Classique","Mosaïque","Anneaux","Typographique"};
    static final int ON_TILE=0xff17211b;
    int BG, CARD, INK, MUTED, GREEN;
    LinearLayout page; String selected; Handler handler=new Handler();
    ArrayList<Runnable> ticks=new ArrayList<>();
    Runnable pulse=new Runnable(){ public void run(){ for(Runnable r:new ArrayList<>(ticks))r.run(); handler.postDelayed(this,1000); }};
    @Override public void onCreate(Bundle state){super.onCreate(state);BG=getColor(R.color.app_background);CARD=getColor(R.color.card_background);INK=getColor(R.color.text_primary);MUTED=getColor(R.color.text_secondary);GREEN=getColor(R.color.accent);selected=getIntent().getStringExtra("counter"); if(state!=null)selected=state.getString("selected",selected); if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->back());render();}
    @Override protected void onSaveInstanceState(Bundle state){super.onSaveInstanceState(state);state.putString("selected",selected);}
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);selected=i.getStringExtra("counter");render();}
    @Override protected void onResume(){super.onResume();handler.removeCallbacks(pulse);handler.post(pulse);CounterWidget.refresh(this);}
    @Override protected void onPause(){super.onPause();handler.removeCallbacks(pulse);}
    void back(){if(selected!=null){selected=null;render();}else finish();}
    @SuppressWarnings("deprecation") @android.annotation.SuppressLint("GestureBackNavigation")
    @Override public void onBackPressed(){back();}
    int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
    GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    TextView text(String s,int size,int color){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(ThemeColors.text(this,color));t.setPadding(0,dp(5),0,dp(5));return t;}
    void gap(LinearLayout l,int h){Space v=new Space(this);l.addView(v,new LinearLayout.LayoutParams(1,dp(h)));}
    Button button(String label,int color,Runnable action){Button b=new Button(this);b.setText(label);b.setTextColor(ThemeColors.onButton(color));b.setTextSize(14);b.setAllCaps(false);b.setBackground(shape(color,16));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,dp(52));p.setMargins(0,dp(8),0,dp(4));b.setLayoutParams(p);b.setOnClickListener(v->action.run());return b;}
    void render(){
        ticks.clear();
        Counter t=selected==null?null:Counter.find(this,selected);
        int style=style();boolean colored=t!=null&&style==MOSAIC;int background=colored?t.color:BG;
        getWindow().setStatusBarColor(background);getWindow().setNavigationBarColor(background);
        if(Build.VERSION.SDK_INT>=27){int flags=ThemeColors.dark(this)&&!colored?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;getWindow().getDecorView().setSystemUiVisibility(flags);}
        else getWindow().setNavigationBarColor(0xff101713);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(background);
        page=column();page.setPadding(dp(22),dp(20),dp(22),dp(32));scroll.addView(page);
        // Respect system bars, including Android's edge-to-edge default.
        if(Build.VERSION.SDK_INT>=30)scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
        if(Build.VERSION.SDK_INT<30)scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        setContentView(scroll);
        if(t!=null){if(style==CLASSIC)detail(t);else modernDetail(t,style);}else {selected=null;home();}
    }
    void home(){
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);page.addView(header);
        TextView heading=text("Instants",26,INK);heading.setTypeface(null,Typeface.BOLD);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        icon(header,R.drawable.ic_display,"Changer l’affichage",this::chooseStyle);icon(header,R.drawable.ic_add_counter,"Ajouter un compteur",()->editor(null));
        gap(page,8);
        ArrayList<Counter> list=Counter.all(this);
        if(list.isEmpty()){
            gap(page,24);page.addView(text("Aucun compteur",20,INK));page.addView(button("+  Ajouter un compteur",GREEN,()->editor(null)));
        }
        switch(style()){case MOSAIC:mosaic(list);return;case RINGS:rings(list);return;case TYPOGRAPHIC:typographic(list);return;}
        for(Counter t:list){
            LinearLayout card=column();card.setBackground(shape(CARD,22));card.setPadding(dp(16),dp(10),dp(16),dp(10));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(10),0,dp(2));page.addView(card,cp);
            card.addView(text(t.title(),18,INK));
            TextView value=text("",26,t.color);card.addView(value);
            Runnable tick=()->{
                String prefix=t.countdown?"↘ À venir  ":"↗ Depuis  ";
                android.text.SpannableString line=new android.text.SpannableString(prefix+t.value(System.currentTimeMillis()));
                line.setSpan(new android.text.style.RelativeSizeSpan(.54f),0,prefix.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                line.setSpan(new android.text.style.StyleSpan(Typeface.BOLD),prefix.length(),line.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                value.setText(line);
            };ticks.add(tick);tick.run();
            card.setOnClickListener(v->{selected=t.id;render();});
        }
    }
    void icon(LinearLayout row,int image,String description,Runnable action){
        ImageButton b=new ImageButton(this);b.setImageResource(image);b.setContentDescription(description);
        android.util.TypedValue selectable=new android.util.TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,selectable,true);b.setBackgroundResource(selectable.resourceId);
        b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setOnClickListener(v->action.run());row.addView(b,new LinearLayout.LayoutParams(dp(48),dp(48)));
    }
    String date(long value){return DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT,Locale.FRANCE).format(new Date(value));}
    void detail(Counter t){
        TextView back=text("‹  Tous les compteurs",15,GREEN);back.setPadding(0,dp(8),0,dp(18));back.setOnClickListener(v->{selected=null;render();});page.addView(back);
        page.addView(text(t.countdown?"COMPTE À REBOURS":"CHRONOMÈTRE",12,t.color));
        TextView title=text(t.title(),32,INK);title.setTypeface(null,Typeface.BOLD);page.addView(title);gap(page,24);
        LinearLayout hero=column();hero.setPadding(dp(20),dp(28),dp(20),dp(28));hero.setBackground(shape(CARD,24));page.addView(hero);
        TextView value=text("",36,t.color);value.setTypeface(null,Typeface.BOLD);hero.addView(value);
        TextView status=text("",14,MUTED);hero.addView(status);
        Runnable tick=()->{long now=System.currentTimeMillis();value.setText(t.value(now));status.setText(status(t,now));};ticks.add(tick);tick.run();
        gap(page,22);page.addView(text(t.countdown?"DATE D’ÉCHÉANCE":"DATE DE RÉFÉRENCE",11,MUTED));page.addView(text(date(t.reference),19,INK));
        historyLink(t,INK);gap(page,18);
        page.addView(button("Modifier le compteur",t.color,()->editor(t)));
        if(!t.countdown)page.addView(button("↺  Réinitialiser",0xffdce5dc,()->confirmReset(t)));
        page.addView(button("Ajouter un widget",0xffdce5dc,()->pin(t)));
        gap(page,20);page.addView(button("Supprimer ce compteur",getColor(R.color.danger_button),()->confirmDelete(t)));
    }
    void confirmReset(Counter t){new AlertDialog.Builder(this).setTitle("Réinitialiser le chronomètre ?").setMessage("La date de référence sera remplacée par maintenant. La durée écoulée sera ajoutée à l’historique.").setNegativeButton("Annuler",null).setPositiveButton("Réinitialiser",(d,w)->{t.reset();Counter.put(this,t);render();}).show();}
    void confirmDelete(Counter t){new AlertDialog.Builder(this).setTitle("Supprimer ce compteur ?").setMessage("Les widgets associés indiqueront que le compteur a été supprimé."+(t.history.isEmpty()?"":" Son historique sera aussi effacé.")).setNegativeButton("Annuler",null).setPositiveButton("Supprimer",(d,w)->{ArrayList<Counter> a=Counter.all(this);a.removeIf(x->x.id.equals(t.id));Counter.save(this,a);selected=null;render();}).show();}
    void historyLink(Counter t,int color){
        if(t.countdown)return;
        TextView link=text(t.history.isEmpty()?"Historique  ›":"Historique · moyenne "+Counter.format(t.average())+"  ›",15,color);
        link.setTypeface(null,Typeface.BOLD);link.setMinHeight(dp(48));link.setGravity(Gravity.CENTER_VERTICAL);link.setOnClickListener(v->showHistory(t));page.addView(link);
    }
    void showHistory(Counter t){new AlertDialog.Builder(this).setTitle("Historique").setView(history(t)).setPositiveButton("Fermer",null).show();}
    View history(Counter t){
        LinearLayout list=column();list.setPadding(dp(24),dp(12),dp(24),dp(12));
        int count=t.history.size();
        if(count==0)list.addView(text("Aucune durée enregistrée. Chaque réinitialisation ajoutera ici la durée écoulée.",15,MUTED));
        else{
            list.addView(text(count==1?"MOYENNE SUR 1 DURÉE":"MOYENNE SUR "+count+" DURÉES",12,MUTED));
            TextView average=text(Counter.format(t.average()),26,t.color);average.setTypeface(null,Typeface.BOLD);list.addView(average);gap(list,8);
        }
        for(int i=count-1;i>=0;i--){
            long[] run=t.history.get(i);list.addView(line(),new LinearLayout.LayoutParams(-1,dp(1)));
            TextView length=text(Counter.format((run[1]-run[0])/1000),17,INK),dates=text("Du "+date(run[0])+"\nau "+date(run[1]),13,MUTED);
            length.setPadding(0,dp(10),0,0);dates.setPadding(0,dp(2),0,dp(10));list.addView(length);list.addView(dates);
        }
        ScrollView scroll=new ScrollView(this);scroll.addView(list);return scroll;
    }
    String status(Counter t,long now){return t.countdown?(now>=t.reference?"Échéance atteinte":"avant le prochain instant"):(now<t.reference?"Départ prévu le "+date(t.reference):"de temps écoulé");}
    int style(){return getSharedPreferences("settings",0).getInt("style",CLASSIC);}
    void setStyle(int style){getSharedPreferences("settings",0).edit().putInt("style",style).apply();render();}
    void chooseStyle(){new AlertDialog.Builder(this).setTitle("Affichage").setSingleChoiceItems(STYLES,style(),(d,n)->{d.dismiss();setStyle(n);}).setNegativeButton("Annuler",null).show();}
    // The app itself is in French only, whatever the phone's language.
    Context french(){android.content.res.Configuration config=new android.content.res.Configuration(getResources().getConfiguration());config.setLocale(Locale.FRENCH);return createConfigurationContext(config);}
    static String rest(long seconds){String all=Counter.format(seconds);int cut=all.indexOf(' ',all.indexOf(' ')+1);return cut<0?"":all.substring(cut+1);}
    String caption(Counter t,long now){
        String rest=rest(t.seconds(now)),label=t.countdown?(now>=t.reference?"Échéance atteinte":"À venir"):now<t.reference?"Départ prévu":"Depuis";
        return rest.isEmpty()?label:label+" · "+rest;
    }
    /** Large number followed by its unit; long numbers shrink to stay on one line. */
    CharSequence amount(Context fr,long seconds,int size,String separator){
        String number=WidgetValue.numberText(fr,seconds);
        android.text.SpannableString line=new android.text.SpannableString(number+separator+WidgetValue.unit(fr,seconds));
        line.setSpan(new android.text.style.AbsoluteSizeSpan(size*3/Math.max(3,number.length()),true),0,number.length(),android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        return line;
    }
    void oneLine(TextView t){t.setSingleLine(true);t.setEllipsize(android.text.TextUtils.TruncateAt.END);}
    void open(View v,Counter t){v.setOnClickListener(x->{selected=t.id;render();});}
    void mosaic(ArrayList<Counter> list){
        // Rows alternate: one wide tile, then two half tiles.
        for(int i=0;i<list.size();){
            LinearLayout row=new LinearLayout(this);row.setBaselineAligned(false);
            LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(-1,-2);rp.setMargins(0,dp(10),0,0);page.addView(row,rp);
            boolean pair=i%3==1&&i+1<list.size();
            for(int n=0;n<(pair?2:1);n++,i++){
                Counter t=list.get(i);LinearLayout tile=column();tile.setBackground(shape(t.color,28));tile.setPadding(dp(18),dp(12),dp(14),dp(12));
                LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-1,1);if(n==1)p.setMarginStart(dp(10));row.addView(tile,p);
                TextView name=text(t.title(),16,ON_TILE),value=text("",16,ON_TILE),caption=text("",14,ON_TILE);oneLine(name);
                value.setTypeface(null,Typeface.BOLD);value.setIncludeFontPadding(false);tile.addView(name);tile.addView(value);tile.addView(caption);
                Context fr=french();Runnable tick=()->{long now=System.currentTimeMillis();value.setText(amount(fr,t.seconds(now),pair?56:80,pair?"\n":" "));caption.setText(caption(t,now));};ticks.add(tick);tick.run();
                open(tile,t);
            }
        }
    }
    void rings(ArrayList<Counter> list){
        for(Counter t:list){
            LinearLayout card=new LinearLayout(this);card.setGravity(Gravity.CENTER_VERTICAL);card.setBackground(shape(CARD,28));card.setPadding(dp(16),dp(14),dp(16),dp(14));
            LinearLayout.LayoutParams cp=new LinearLayout.LayoutParams(-1,-2);cp.setMargins(0,dp(10),0,0);page.addView(card,cp);
            RingView ring=new RingView(this,ThemeColors.text(this,t.color),getColor(R.color.ring_track),dp(8));card.addView(ring,new LinearLayout.LayoutParams(dp(76),dp(76)));
            LinearLayout words=column();LinearLayout.LayoutParams wp=new LinearLayout.LayoutParams(0,-2,1);wp.setMarginStart(dp(16));card.addView(words,wp);
            TextView name=text(t.title(),16,INK),value=text("",26,INK),caption=text("",14,MUTED);oneLine(name);value.setTypeface(null,Typeface.BOLD);
            for(TextView line:new TextView[]{name,value,caption}){line.setPadding(0,dp(1),0,dp(1));words.addView(line);}
            Context fr=french();Runnable tick=()->{long now=System.currentTimeMillis();ring.set(RingView.progress(t,now));value.setText(WidgetValue.numberText(fr,t.seconds(now))+" "+WidgetValue.unit(fr,t.seconds(now)));caption.setText(caption(t,now));};ticks.add(tick);tick.run();
            open(card,t);
        }
    }
    void typographic(ArrayList<Counter> list){
        for(Counter t:list){
            if(t!=list.get(0))page.addView(line(),new LinearLayout.LayoutParams(-1,dp(1)));
            LinearLayout block=column();block.setPadding(0,dp(12),0,dp(12));page.addView(block);
            TextView name=text(t.title(),16,t.color),value=text("",16,INK),caption=text("",14,MUTED);oneLine(name);
            value.setTypeface(Typeface.create("sans-serif-light",Typeface.NORMAL));value.setIncludeFontPadding(false);
            for(TextView line:new TextView[]{name,value,caption}){line.setPadding(0,dp(1),0,dp(1));block.addView(line);}
            Context fr=french();Runnable tick=()->{long now=System.currentTimeMillis();value.setText(amount(fr,t.seconds(now),64," "));caption.setText(caption(t,now));};ticks.add(tick);tick.run();
            open(block,t);
        }
    }
    View line(){View v=new View(this);v.setBackgroundColor(getColor(R.color.ring_track));return v;}
    void modernDetail(Counter t,int style){
        boolean mosaic=style==MOSAIC,ringed=style==RINGS;int ink=mosaic?ON_TILE:INK,muted=mosaic?ON_TILE:MUTED;
        TextView back=text("‹  Tous les compteurs",15,mosaic?ON_TILE:GREEN);back.setPadding(0,dp(8),0,dp(18));back.setOnClickListener(v->back());page.addView(back);
        TextView title=text(t.title(),28,style==TYPOGRAPHIC?t.color:ink);if(style!=TYPOGRAPHIC)title.setTypeface(null,Typeface.BOLD);page.addView(title);
        page.addView(text(date(t.reference),16,muted));gap(page,24);
        LinearLayout words=column();TextView value=text("",ringed?20:26,ink),rest=text("",19,ink),status=text("",14,muted);
        value.setIncludeFontPadding(false);value.setTypeface(style==TYPOGRAPHIC?Typeface.create("sans-serif-light",Typeface.NORMAL):Typeface.DEFAULT_BOLD);
        words.addView(value);words.addView(rest);words.addView(status);
        RingView ring=ringed?new RingView(this,ThemeColors.text(this,t.color),getColor(R.color.ring_track),dp(20)):null;
        if(ringed){
            for(TextView line:new TextView[]{value,rest,status}){line.setGravity(Gravity.CENTER);line.setPadding(0,dp(2),0,dp(2));}
            FrameLayout circle=new FrameLayout(this);circle.addView(ring,new FrameLayout.LayoutParams(-1,-1));
            words.setPadding(dp(44),0,dp(44),0);circle.addView(words,new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER));
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(dp(280),dp(280));p.gravity=Gravity.CENTER_HORIZONTAL;page.addView(circle,p);
        }else page.addView(words);
        Context fr=french();Runnable tick=()->{long now=System.currentTimeMillis(),s=t.seconds(now);value.setText(amount(fr,s,mosaic?160:ringed?80:120,"\n"));rest.setText(rest(s));rest.setVisibility(rest(s).isEmpty()?View.GONE:View.VISIBLE);status.setText(status(t,now));if(ringed)ring.set(RingView.progress(t,now));};ticks.add(tick);tick.run();
        gap(page,24);page.addView(new Space(this),new LinearLayout.LayoutParams(1,0,1));
        historyLink(t,ink);
        LinearLayout actions=new LinearLayout(this);page.addView(actions);
        action(actions,"Modifier",ink,()->editor(t));
        if(!t.countdown)action(actions,"↺  Réinitialiser",ink,()->confirmReset(t));
        action(actions,"Supprimer",mosaic?ON_TILE:getColor(R.color.danger),()->confirmDelete(t));
        page.addView(button("Ajouter un widget",mosaic?ON_TILE:t.color,()->pin(t)));
    }
    void action(LinearLayout row,String label,int color,Runnable action){
        TextView v=text(label,15,color);v.setTypeface(null,Typeface.BOLD);v.setGravity(Gravity.CENTER);v.setMinHeight(dp(48));v.setOnClickListener(x->action.run());
        row.addView(v,new LinearLayout.LayoutParams(-2,-2,1));
    }
    void pin(Counter t){
        AppWidgetManager manager=getSystemService(AppWidgetManager.class);
        if(manager.isRequestPinAppWidgetSupported()){
            Bundle extras=new Bundle();extras.putString("counter",t.id);
            extras.putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW,CounterWidget.views(this,t,0,Bundle.EMPTY,System.currentTimeMillis()));
            Intent callback=new Intent(this,CounterWidget.class).setAction("fr.instants.PIN").putExtra("counter",t.id).setData(android.net.Uri.parse("instants://pin/"+t.id));
            PendingIntent pending=PendingIntent.getBroadcast(this,0,callback,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
            manager.requestPinAppWidget(new ComponentName(this,CounterWidget.class),extras,pending);
        }else new AlertDialog.Builder(this).setTitle("Ajouter un widget").setMessage("Faites un appui long sur votre écran d’accueil, choisissez Widgets, puis Instants et sélectionnez ce compteur.").setPositiveButton("Compris",null).show();
    }
    void editor(Counter original){
        Counter t=new Counter();if(original!=null){t.id=original.id;t.name=original.name;t.countdown=original.countdown;t.reference=original.reference;t.duration=original.duration;t.color=original.color;t.history=original.history;}
        LinearLayout form=column();form.setPadding(dp(20),dp(12),dp(20),dp(12));
        EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Nom optionnel · emojis bienvenus ✨");name.setText(t.name);form.addView(name);
        RadioGroup types=new RadioGroup(this);RadioButton up=new RadioButton(this);up.setText("↗  Chronomètre");up.setId(View.generateViewId());RadioButton down=new RadioButton(this);down.setText("↘  Compte à rebours");down.setId(View.generateViewId());types.addView(up);types.addView(down);types.check(t.countdown?down.getId():up.getId());form.addView(types);
        if(original==null)t.reference=System.currentTimeMillis();
        TextView reference=text("",15,INK);form.addView(reference);
        Runnable refresh=()->reference.setText((t.countdown?"Échéance\n":"Départ / référence\n")+date(t.reference));refresh.run();
        types.setOnCheckedChangeListener((g,id)->{t.countdown=id==down.getId();if(original==null)t.reference=System.currentTimeMillis()+(t.countdown?3600000:0);refresh.run();});
        form.addView(button("Choisir la date et l’heure",0xffdce5dc,()->{
            Calendar cal=Calendar.getInstance();cal.setTimeInMillis(t.reference);
            new DatePickerDialog(this,(picker,y,m,d)->{cal.set(y,m,d);new TimePickerDialog(this,(time,h,min)->{cal.set(Calendar.HOUR_OF_DAY,h);cal.set(Calendar.MINUTE,min);cal.set(Calendar.SECOND,0);cal.set(Calendar.MILLISECOND,0);t.reference=cal.getTimeInMillis();refresh.run();},cal.get(Calendar.HOUR_OF_DAY),cal.get(Calendar.MINUTE),true).show();},cal.get(Calendar.YEAR),cal.get(Calendar.MONTH),cal.get(Calendar.DAY_OF_MONTH)).show();
        }));
        form.addView(text("Couleur du compteur et du widget",13,MUTED));
        LinearLayout colors=new LinearLayout(this);colors.setGravity(Gravity.CENTER);form.addView(colors);
        int[] palette={0xffb9f681,0xff86d9ff,0xffc9b4ff,0xffffb1ce,0xffffc680,0xfff9e783};
        ArrayList<TextView> swatches=new ArrayList<>();
        for(int color:palette){TextView swatch=text(t.color==color?"✓":"",22,0xff17211b);swatch.setGravity(Gravity.CENTER);swatch.setContentDescription(String.format("Couleur #%06X",color&0xffffff));swatch.setBackground(shape(color,30));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(42),1);p.setMargins(dp(3),dp(8),dp(3),dp(8));colors.addView(swatch,p);swatches.add(swatch);swatch.setOnClickListener(v->{t.color=color;for(TextView s:swatches)s.setText(s==swatch?"✓":"");});}
        ScrollView scroll=new ScrollView(this);scroll.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(original==null?"Nouvel instant":"Modifier l’instant").setView(scroll).setNegativeButton("Annuler",null).setPositiveButton("Enregistrer",null).create();
        dialog.setOnShowListener(v->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
            long now=System.currentTimeMillis();
            if(t.countdown&&t.reference<=now&&(original==null||t.reference!=original.reference||!original.countdown)){Toast.makeText(this,"Choisissez une échéance dans le futur.",Toast.LENGTH_LONG).show();return;}
            t.name=name.getText().toString().trim();
            if(t.countdown&&(original==null||!original.countdown||t.reference!=original.reference))t.duration=Math.max(1000,t.reference-now);
            Counter.put(this,t);selected=t.id;dialog.dismiss();render();
        }));dialog.show();
    }
}

