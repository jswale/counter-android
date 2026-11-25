package fr.instants.app;

import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;

final class ThemeColors {
    static boolean dark(Context c){return (c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;}
    static double luminance(int color){
        double sum=0;double[] weights={.2126,.7152,.0722};int[] channels={Color.red(color),Color.green(color),Color.blue(color)};
        for(int i=0;i<3;i++){double v=channels[i]/255.0;sum+=weights[i]*(v<=.04045?v/12.92:Math.pow((v+.055)/1.055,2.4));}return sum;
    }
    static int text(Context c,int color){
        if(dark(c))return color;
        double bg=luminance(c.getColor(R.color.app_background));
        while((bg+.05)/(luminance(color)+.05)<4.5){color=Color.rgb((int)(Color.red(color)*.9),(int)(Color.green(color)*.9),(int)(Color.blue(color)*.9));}
        return color;
    }
    static int onButton(int color){return luminance(color)>.179?0xff17211b:Color.WHITE;}
    static int onWidget(int color){return luminance(color)>Math.sqrt(.05*1.05)-.05?Color.BLACK:Color.WHITE;}
}
