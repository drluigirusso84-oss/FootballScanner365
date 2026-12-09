package com.footballscanner365;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class ScanStore {
    private static final long TTL_MS = 24L * 60L * 60L * 1000L;
    private static final int MAX_MATCHES = 250;
    private ScanStore() {}
    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("scanner_data", Context.MODE_PRIVATE);
    }
    static final class Match {
        String home, away;
        double one, draw, two;
        long seen;
        String league = "";
        Match(String h, String a, double v1, double vx, double v2, long t, String leagueName) {
            home=h; away=a; one=v1; draw=vx; two=v2; seen=t; league=leagueName;
        }
        String id() { return (home+"|"+away).toLowerCase(Locale.ROOT); }
        JSONObject json() {
            JSONObject obj=new JSONObject();
            try {
                obj.put("home",home).put("away",away).put("one",one).put("draw",draw)
                   .put("two",two).put("seen",seen).put("league",league);
            } catch (Exception ignore) {}
            return obj;
        }
        static Match from(JSONObject o) {
            return new Match(o.optString("home"),o.optString("away"),o.optDouble("one",0),
                o.optDouble("draw",0),o.optDouble("two",0),o.optLong("seen",0),o.optString("league"));
        }
        boolean passes(int cat) {
            if (one<=1 || two<=1) return false;
            if (cat==1) return one<=3.0 && two<=3.0;
            if (cat==2) { double max=Math.max(one,two); return max>4.0 && max<7.5; }
            return one>=2.8 && one<=4.0 && two>=2.8 && two<=4.0;
        }
    }
    static synchronized List<Match> all(Context c) {
        List<Match> list=new ArrayList<>();
        long oldest=System.currentTimeMillis()-TTL_MS;
        try {
            JSONArray a=new JSONArray(prefs(c).getString("matches","[]"));
            for (int i=0;i<a.length();i++) {
                Match m=Match.from(a.getJSONObject(i));
                if (m.seen>=oldest && !m.home.isEmpty() && !m.away.isEmpty()) list.add(m);
            }
        } catch(Exception ignore){}
        return list;
    }
    static synchronized void add(Context c,List<Match> input, int nodes, String packageName) {
        List<Match> list=all(c);
        for (Match m:input) {
            for (int i=list.size()-1;i>=0;i--)
                if (list.get(i).id().equals(m.id())) list.remove(i);
            list.add(0,m);
        }
        while(list.size()>MAX_MATCHES) list.remove(list.size()-1);
        JSONArray array=new JSONArray();
        for(Match m:list) array.put(m.json());
        prefs(c).edit().putString("matches",array.toString())
           .putLong("lastScan",System.currentTimeMillis())
           .putInt("nodeCount",nodes)
           .putInt("lastParsed",input.size())
           .putString("lastPackage",packageName).apply();
    }
    static boolean excluded(Context c, int cat, Match m) {
        String raw=prefs(c).getString("exclude"+cat,"");
        for(String word:raw.split("[,;\\n]")) {
            String excluded=word.trim();
            if(excluded.isEmpty()) continue;
            if(m.home.equalsIgnoreCase(excluded)||m.away.equalsIgnoreCase(excluded)) return true;
        }
        return false;
    }
    static List<Match> favorites(Context c,int cat) {
        List<Match> out=new ArrayList<>();
        for(Match m:all(c)) if(m.passes(cat) && !excluded(c,cat,m)) out.add(m);
        return out;
    }
    static int favoritesCount(Context c) {
        Set<String> ids=new HashSet<>();
        for (int cat=1;cat<=3;cat++) for (Match m:favorites(c,cat)) ids.add(m.id());
        return ids.size();
    }
}
