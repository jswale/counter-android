package fr.instants.app;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.os.Bundle;
import java.util.ArrayList;

public class WidgetConfigActivity extends Activity {
    @Override public void onCreate(Bundle state){super.onCreate(state);setResult(RESULT_CANCELED);
        int id=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);if(id==-1){finish();return;}
        ArrayList<Counter> list=Counter.all(this);
        if(list.isEmpty()){
            new AlertDialog.Builder(this).setTitle("Créez votre premier compteur").setMessage("Ajoutez un compteur dans Instants, puis ajoutez votre widget.").setPositiveButton("Ouvrir Instants",(d,w)->{startActivity(new Intent(this,MainActivity.class));finish();}).setNegativeButton("Annuler",(d,w)->finish()).setOnCancelListener(d->finish()).show();return;
        }
        String[] labels=new String[list.size()];for(int n=0;n<labels.length;n++)labels[n]=list.get(n).title()+" · "+(list.get(n).countdown?"À venir":"Depuis");
        new AlertDialog.Builder(this).setTitle("Choisir un compteur").setItems(labels,(d,n)->{CounterWidget.bind(this,id,list.get(n).id);setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id));finish();}).setNegativeButton("Annuler",(d,w)->finish()).setOnCancelListener(d->finish()).show();
    }
}
