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
    int BG, CARD, INK, MUTED, GREEN;
    LinearLayout page; String selected; Handler handler=new Handler();
    ArrayList<Runnable> ticks=new ArrayList<>();
    Runnable pulse=new Runnable(){ public void run(){ for(Runnable r:new ArrayList<>(ticks))r.run(); handler.postDelayed(this,1000); }};
    @Override public void onCreate(Bundle state){super.onCreate(state);BG=getColor(R.color.app_background);CARD=getColor(R.color.card_background);INK=getColor(R.color.text_primary);MUTED=getColor(R.color.text_secondary);GREEN=getColor(R.color.accent);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);selected=getIntent().getStringExtra("counter"); if(state!=null)selected=state.getString("selected",selected); if(Build.VERSION.SDK_INT>=33)getOnBackInvokedDispatcher().registerOnBackInvokedCallback(android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,()->back());render();}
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
        if(Build.VERSION.SDK_INT>=27){int flags=ThemeColors.dark(this)?0:View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;getWindow().getDecorView().setSystemUiVisibility(flags);}
        else getWindow().setNavigationBarColor(0xff101713);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        page=column();page.setPadding(dp(22),dp(20),dp(22),dp(32));scroll.addView(page);
        // Respect system bars, including Android's edge-to-edge default.
        if(Build.VERSION.SDK_INT>=30)scroll.setOnApplyWindowInsetsListener((v,insets)->{android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());v.setPadding(bars.left,bars.top,bars.right,bars.bottom);return insets;});
        if(Build.VERSION.SDK_INT<30)scroll.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        setContentView(scroll);
        Counter t=selected==null?null:Counter.find(this,selected);
        if(t!=null) detail(t);else {selected=null;home();}
    }
    void home(){
        LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);page.addView(header);
        TextView heading=text("Instants",26,INK);heading.setTypeface(null,Typeface.BOLD);header.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        ImageButton add=new ImageButton(this);add.setImageResource(R.drawable.ic_add_counter);add.setContentDescription("Ajouter un compteur");
        android.util.TypedValue selectable=new android.util.TypedValue();getTheme().resolveAttribute(android.R.attr.selectableItemBackgroundBorderless,selectable,true);add.setBackgroundResource(selectable.resourceId);
        add.setPadding(dp(10),dp(10),dp(10),dp(10));add.setOnClickListener(v->editor(null));header.addView(add,new LinearLayout.LayoutParams(dp(48),dp(48)));
        gap(page,8);
        ArrayList<Counter> list=Counter.all(this);
        if(list.isEmpty()){
            gap(page,24);page.addView(text("Aucun compteur",20,INK));page.addView(button("+  Ajouter un compteur",GREEN,()->editor(null)));
        }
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
    String date(long value){return DateFormat.getDateTimeInstance(DateFormat.MEDIUM,DateFormat.SHORT,Locale.FRANCE).format(new Date(value));}
    void detail(Counter t){
        TextView back=text("‹  Tous les compteurs",15,GREEN);back.setPadding(0,dp(8),0,dp(18));back.setOnClickListener(v->{selected=null;render();});page.addView(back);
        page.addView(text(t.countdown?"COMPTE À REBOURS":"CHRONOMÈTRE",12,t.color));
        TextView title=text(t.title(),32,INK);title.setTypeface(null,Typeface.BOLD);page.addView(title);gap(page,24);
        LinearLayout hero=column();hero.setPadding(dp(20),dp(28),dp(20),dp(28));hero.setBackground(shape(CARD,24));page.addView(hero);
        TextView value=text("",36,t.color);value.setTypeface(null,Typeface.BOLD);hero.addView(value);
        TextView status=text("",14,MUTED);hero.addView(status);
        Runnable tick=()->{long now=System.currentTimeMillis();value.setText(t.value(now));status.setText(t.countdown?(now>=t.reference?"Échéance atteinte":"avant le prochain instant"):(now<t.reference?"Départ prévu le "+date(t.reference):"de temps écoulé"));};ticks.add(tick);tick.run();
        gap(page,22);page.addView(text(t.countdown?"DATE D’ÉCHÉANCE":"DATE DE RÉFÉRENCE",11,MUTED));page.addView(text(date(t.reference),19,INK));
        gap(page,18);
        page.addView(button("Modifier le compteur",t.color,()->editor(t)));
        if(!t.countdown)page.addView(button("↺  Réinitialiser",0xffdce5dc,()->new AlertDialog.Builder(this).setTitle("Réinitialiser le chronomètre ?").setMessage("La date de référence sera remplacée par maintenant.").setNegativeButton("Annuler",null).setPositiveButton("Réinitialiser",(d,w)->{t.reset();Counter.put(this,t);render();}).show()));
        page.addView(button("Ajouter un widget",0xffdce5dc,()->pin(t)));
        gap(page,20);page.addView(button("Supprimer ce compteur",getColor(R.color.danger_button),()->new AlertDialog.Builder(this).setTitle("Supprimer ce compteur ?").setMessage("Les widgets associés indiqueront que le compteur a été supprimé.").setNegativeButton("Annuler",null).setPositiveButton("Supprimer",(d,w)->{ArrayList<Counter> a=Counter.all(this);a.removeIf(x->x.id.equals(t.id));Counter.save(this,a);selected=null;render();}).show()));
    }
    void pin(Counter t){
        AppWidgetManager manager=getSystemService(AppWidgetManager.class);
        if(manager.isRequestPinAppWidgetSupported()){
            Bundle extras=new Bundle();extras.putString("counter",t.id);
            Intent callback=new Intent(this,CounterWidget.class).setAction("fr.instants.PIN").putExtra("counter",t.id).setData(android.net.Uri.parse("instants://pin/"+t.id));
            PendingIntent pending=PendingIntent.getBroadcast(this,0,callback,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_MUTABLE);
            manager.requestPinAppWidget(new ComponentName(this,CounterWidget.class),extras,pending);
        }else new AlertDialog.Builder(this).setTitle("Ajouter un widget").setMessage("Faites un appui long sur votre écran d’accueil, choisissez Widgets, puis Instants et sélectionnez ce compteur.").setPositiveButton("Compris",null).show();
    }
    void editor(Counter original){
        Counter t=new Counter();if(original!=null){t.id=original.id;t.name=original.name;t.countdown=original.countdown;t.reference=original.reference;t.duration=original.duration;t.color=original.color;}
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

