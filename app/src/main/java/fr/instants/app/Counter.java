package fr.instants.app;

import android.content.Context;
import org.json.*;
import java.util.*;

public class Counter {
    public String id = UUID.randomUUID().toString(), name = "";
    public boolean countdown;
    public long reference = System.currentTimeMillis(), duration = 3600000;
    public int color = 0xffb9f681;
    /** Runs ended by a reset, oldest first: {start, end}. */
    public ArrayList<long[]> history = new ArrayList<>();
    public String title() { return name.trim().isEmpty() ? (countdown ? "Compte à rebours" : "Chronomètre") : name; }
    public long seconds(long now) { return Math.max(0, (countdown ? reference - now + 999 : now - reference) / 1000); }
    public String value(long now) { return format(seconds(now)); }
    public static String format(long s) {
        if (s < 60) return s + " s";
        if (s < 3600) return s / 60 + " min " + s % 60 + " s";
        if (s < 86400) return s / 3600 + " h " + (s % 3600) / 60 + " min " + s % 60 + " s";
        return s / 86400 + " j " + (s % 86400) / 3600 + " h " + (s % 3600) / 60 + " min";
    }
    public void reset() {
        if(countdown)return;
        long now=System.currentTimeMillis();
        if(seconds(now)>0)history.add(new long[]{reference,now}); // a start planned in the future never ran
        reference=now;
    }
    /** Average length in seconds of the finished runs; the current one is not counted. */
    public long average() { long sum=0; for(long[] run:history)sum+=run[1]-run[0]; return history.isEmpty()?0:sum/history.size()/1000; }
    public static ArrayList<Counter> all(Context c) {
        ArrayList<Counter> result = new ArrayList<>();
        try {
            JSONArray a = new JSONArray(c.getSharedPreferences("instants", 0).getString("counters", "[]"));
            for (int i=0;i<a.length();i++) {
                JSONObject o=a.getJSONObject(i); Counter t=new Counter();
                t.id=o.getString("id"); t.name=o.optString("name"); t.countdown=o.getBoolean("countdown");
                t.reference=o.getLong("reference"); t.duration=o.optLong("duration",3600000); t.color=o.optInt("color",0xffb9f681);
                JSONArray runs=o.optJSONArray("history");
                if(runs!=null)for(int n=0;n<runs.length();n++){JSONArray run=runs.getJSONArray(n);t.history.add(new long[]{run.getLong(0),run.getLong(1)});}
                result.add(t);
            }
        } catch (JSONException e) { throw new IllegalStateException("Impossible de lire les compteurs", e); }
        return result;
    }
    public static Counter find(Context c, String id) { for(Counter t:all(c)) if(t.id.equals(id)) return t; return null; }
    public static void save(Context c, ArrayList<Counter> list) {
        JSONArray a=new JSONArray();
        try { for(Counter t:list) { JSONObject o=new JSONObject(); o.put("id",t.id);o.put("name",t.name);o.put("countdown",t.countdown);o.put("reference",t.reference);o.put("duration",t.duration);o.put("color",t.color); JSONArray runs=new JSONArray();for(long[] run:t.history)runs.put(new JSONArray().put(run[0]).put(run[1]));o.put("history",runs); a.put(o); } }
        catch(JSONException e) { throw new IllegalStateException(e); }
        c.getSharedPreferences("instants",0).edit().putString("counters",a.toString()).apply();
        CounterWidget.refresh(c);
    }
    public static void put(Context c, Counter t) {
        ArrayList<Counter> list=all(c); list.removeIf(x->x.id.equals(t.id)); list.add(t); save(c,list);
    }
}
