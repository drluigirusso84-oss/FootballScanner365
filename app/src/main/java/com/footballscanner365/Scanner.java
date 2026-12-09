package com.footballscanner365;

import android.graphics.Rect;
import android.view.accessibility.AccessibilityNodeInfo;
import android.content.res.Resources;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

final class Scanner {
    private Scanner(){}
    private static final Pattern ODD=Pattern.compile("^\\d{1,2}[\\.,]\\d{2,3}$");
    private static final Pattern NAME=Pattern.compile(".*[\\p{L}]{2,}.*");
    static final class Token {
        final String text;
        final Rect rect;
        Token(String s,Rect b) {text=s;rect=b;}
        int y(){return rect.centerY();}
        int x(){return rect.centerX();}
    }
    static final class Scan {
        final List<ScanStore.Match> matches=new ArrayList<>();
        int nodeCount=0;
        int texts=0;
        int odds=0;
    }
    static Scan read(AccessibilityNodeInfo root, int screenWidth) {
        Scan result=new Scan();
        List<Token> tokens=new ArrayList<>();
        collect(root,tokens,new int[]{0},new HashSet<String>());
        result.texts=tokens.size();
        result.nodeCount=tokens.size();
        List<Token> odds=new ArrayList<>();
        for(Token t:tokens)
            if(t.x()>screenWidth*0.68 && oddValue(t.text)>1) odds.add(t);
        result.odds=odds.size();
        Collections.sort(odds,Comparator.comparingInt(Token::y).thenComparingInt(Token::x));
        int maxGap=(int)(Resources.getSystem().getDisplayMetrics().density*85);
        int maxTeamGap=(int)(Resources.getSystem().getDisplayMetrics().density*29);
        long now=System.currentTimeMillis();
        Set<String> ids=new HashSet<>();
        for(int i=0;i+2<odds.size();i++) {
            Token a=odds.get(i), x=odds.get(i+1), b=odds.get(i+2);
            if(a.y()>=x.y() || x.y()>=b.y()) continue;
            if(x.y()-a.y()>maxGap/2 || b.y()-x.y()>maxGap/2) continue;
            if(Math.abs(a.x()-b.x())>screenWidth*.14) continue;
            String h=nearestTeam(tokens,a.y(),screenWidth,maxTeamGap,null);
            String v=nearestTeam(tokens,b.y(),screenWidth,maxTeamGap,h);
            if(h==null || v==null) continue;
            String key=(h+"|"+v).toLowerCase(Locale.ROOT);
            if(ids.add(key)) result.matches.add(new ScanStore.Match(
                h,v,oddValue(a.text),oddValue(x.text),oddValue(b.text),now,""));
            i+=2;
        }
        return result;
    }

    private static String nearestTeam(List<Token> all, int y, int width, int maxDistance,String exclude) {
        Token closest=null;
        int score=Integer.MAX_VALUE;
        for(Token t:all) {
            if(t.x()>width*.70 || t.rect.left<0 || !isTeam(t.text)) continue;
            if(exclude!=null && t.text.equalsIgnoreCase(exclude)) continue;
            int delta=Math.abs(t.y()-y);
            if(delta>maxDistance) continue;
            // Prefer a name aligned with the corresponding odd's vertical position.
            int rank=delta*10 - (int)(t.x()*3.0/Math.max(1,width));
            if(rank<score) {score=rank;closest=t;}
        }
        return closest==null?null:closest.text;
    }

    private static boolean isTeam(String s) {
        String a=s.toLowerCase(Locale.ROOT).trim();
        if(s.length()<3||s.length()>42||!NAME.matcher(s).matches()) return false;
        if(a.contains("classific")||a.contains("preview")||a.contains("diretta")||
            a.contains("calcio")||a.contains("tutte")||a.contains("oggi")||
            a.contains("favorit")||a.contains("partit")||a.contains("news")||
            a.contains("risultat")||a.contains("italia")) return false;
        return true;
    }

    private static double oddValue(String text) {
        try {
            String s=text.trim();
            if(!ODD.matcher(s).matches()) return -1;
            double n=Double.parseDouble(s.replace(',','.'));
            return n>1.0 && n<30?n:-1;
        }catch(Exception e){return -1;}
    }
    private static void collect(AccessibilityNodeInfo node,List<Token> out,int[] count,Set<String> unique) {
        if(node==null || count[0]++>900) return;
        Rect b=new Rect();
        node.getBoundsInScreen(b);
        if(!b.isEmpty()) {
            add(node.getText(),b,out,unique);
            add(node.getContentDescription(),b,out,unique);
        }
        for(int i=0;i<node.getChildCount() && count[0]<900;i++)
            collect(node.getChild(i),out,count,unique);
    }
    private static void add(CharSequence cs,Rect b,List<Token> out,Set<String> unique) {
        if(cs==null)return;
        String s=cs.toString().trim();
        if(s.isEmpty() || s.length()>70) return;
        String key=s+"|"+b.flattenToString();
        if(unique.add(key)) out.add(new Token(s,new Rect(b)));
    }
}
