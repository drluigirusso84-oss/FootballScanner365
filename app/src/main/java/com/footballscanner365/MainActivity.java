package com.footballscanner365;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public final class MainActivity extends Activity {
    private int category=1;
    private LinearLayout results;
    private TextView status;

    private int dp(int d) {return (int)(d*getResources().getDisplayMetrics().density+.5f);}

    private TextView makeText(String text,int size,int color){
        TextView v=new TextView(this);
        v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setPadding(dp(7),dp(6),dp(7),dp(6));
        return v;
    }
    private Button makeButton(String text,Runnable onClick){
        Button b=new Button(this);
        b.setText(text);b.setAllCaps(false);
        b.setOnClickListener(v->onClick.run());
        return b;
    }

    @Override public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        LinearLayout app=new LinearLayout(this);
        app.setOrientation(LinearLayout.VERTICAL);
        app.setBackgroundColor(Color.rgb(245,248,251));
        app.setPadding(dp(8),dp(10),dp(8),dp(8));

        app.addView(makeText("⭐ PREFERITI FILTRATI",24,Color.rgb(17,44,74)));
        app.addView(makeText("Football Scanner 365 • per l'app Diretta.it",12,Color.DKGRAY));

        LinearLayout commands=new LinearLayout(this);
        commands.addView(makeButton("Apri Diretta.it",this::openDiretta),
            new LinearLayout.LayoutParams(0,-2,1.5f));
        commands.addView(makeButton("Attiva lettura",()->startActivity(
            new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))),
            new LinearLayout.LayoutParams(0,-2,1.5f));
        app.addView(commands);

        app.addView(makeText(
            "Nella tua app Diretta.it, apri un campionato con le quote. Il pulsante ⭐ flottante " +
            "apre questi Preferiti. Verranno analizzate solo le partite visibili sullo schermo.",
            13,Color.rgb(62,76,88)));

        LinearLayout tabs=new LinearLayout(this);
        for(int cat=1;cat<=3;cat++){
            final int c=cat;
            tabs.addView(makeButton("CAT "+cat,()->{category=c;render();}),
                new LinearLayout.LayoutParams(0,-2,1));
        }
        app.addView(tabs);

        LinearLayout manage=new LinearLayout(this);
        manage.addView(makeButton("Squadre escluse",this::editExclusions),
            new LinearLayout.LayoutParams(0,-2,2));
        manage.addView(makeButton("Aggiorna",this::render),
            new LinearLayout.LayoutParams(0,-2,1));
        app.addView(manage);

        status=makeText("",12,Color.rgb(118,71,26));
        app.addView(status);

        ScrollView scroll=new ScrollView(this);
        results=new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        app.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));

        app.addView(makeText(
            "Nota: non modifica Diretta.it e non aggiunge preferiti al suo account. " +
            "Quote di elenco non certificate Bet365. Lettura sperimentale, " +
            "non garantita a schermo spento o con Diretta in background.",
            11,Color.rgb(105,96,96)));
        setContentView(app);
        render();
    }

    @Override protected void onResume(){super.onResume();if(results!=null)render();}

    private void openDiretta(){
        for(String pkg:new String[]{"eu.livesport.FlashScore_com","eu.livesport.Diretta_it"}){
            Intent intent=getPackageManager().getLaunchIntentForPackage(pkg);
            if(intent!=null) { startActivity(intent);return; }
        }
        new AlertDialog.Builder(this).setTitle("App Diretta.it non trovata")
            .setMessage("Installa l'app originale Diretta.it dal Play Store, poi riprova.")
            .setPositiveButton("OK",null).show();
    }

    private void editExclusions(){
        EditText edit=new EditText(this);
        edit.setSingleLine(false);
        edit.setMinLines(5);
        edit.setGravity(Gravity.TOP);
        edit.setHint("Una squadra per riga");
        edit.setText(ScanStore.prefs(this).getString("exclude"+category,""));
        new AlertDialog.Builder(this)
            .setTitle("Esclusioni • Categoria "+category)
            .setMessage("Le squadre di questa lista non appariranno fra i preferiti della categoria.")
            .setView(edit).setNegativeButton("Annulla",null)
            .setPositiveButton("Salva",(dialog,id)->{
                ScanStore.prefs(this).edit()
                    .putString("exclude"+category,edit.getText().toString()).apply();
                render();
            }).show();
    }

    private void render(){
        if(results==null)return;
        results.removeAllViews();
        String rule=category==1?"Entrambe le quote 1 e 2 ≤ 3,00"
            :category==2?"La quota sfavorita > 4,00 e < 7,50"
            :"Entrambe le quote 1 e 2 fra 2,80 e 4,00 (inclusi)";
        results.addView(makeText("CATEGORIA "+category+" • "+rule,15,Color.rgb(15,62,107)));
        List<ScanStore.Match> favorites=ScanStore.favorites(this,category);
        int all=ScanStore.all(this).size();
        long t=ScanStore.prefs(this).getLong("lastScan",0L);
        status.setText((t>0?"Ultima lettura: "+
            new SimpleDateFormat("dd/MM HH:mm:ss", Locale.ITALY).format(new Date(t))+
            " • testi riconosciuti: "+ScanStore.prefs(this).getInt("nodeCount",0)+
            " • partite in ultima schermata: "+ScanStore.prefs(this).getInt("lastParsed",0)
            :"Nessuna lettura eseguita.")+
            "\nPartite memorizzate (24 ore): "+all+" • Preferiti Cat "+category+": "+favorites.size());
        for(ScanStore.Match m:favorites){
            TextView row=makeText(
                "⭐ "+m.home+"  —  "+m.away+
                "\n1: "+String.format(Locale.ITALY,"%.2f",m.one)+
                "  X: "+String.format(Locale.ITALY,"%.2f",m.draw)+
                "  2: "+String.format(Locale.ITALY,"%.2f",m.two)+
                "\nUltima lettura: "+
                new SimpleDateFormat("HH:mm",Locale.ITALY).format(new Date(m.seen)),
                16,Color.rgb(30,53,70));
            row.setBackgroundColor(Color.WHITE);
            LinearLayout.LayoutParams params=new LinearLayout.LayoutParams(-1,-2);
            params.bottomMargin=dp(6);
            results.addView(row,params);
        }
        if(favorites.isEmpty()){
            results.addView(makeText(all==0
                ?"Nessuna partita ancora riconosciuta. Apri Diretta.it e visualizza un campionato."
                :"Nessuna partita soddisfa i filtri di questa categoria.",
                15,Color.GRAY));
        }
    }
}
