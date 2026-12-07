package com.footballscanner365;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONTokener;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final String[] LEAGUES = {"Serie A", "Premier", "LaLiga", "Bundesliga", "Ligue 1", "Portogallo"};
    private static final String[] URLS = {
        "https://www.diretta.it/serie-a/",
        "https://www.diretta.it/premier-league/",
        "https://www.diretta.it/laliga/",
        "https://www.diretta.it/bundesliga/",
        "https://www.diretta.it/ligue-1/",
        "https://www.diretta.it/liga-portugal/"
    };

    private WebView browser;
    private LinearLayout results;
    private TextView status;
    private int category = 1;
    private SharedPreferences prefs;
    private String reader = "";
    private final List<Match> matches = new ArrayList<>();

    private static class Match {
        final String home, away;
        final double one, two;
        final Double draw;

        Match(JSONObject obj) {
            home = obj.optString("home");
            away = obj.optString("away");
            one = obj.optDouble("one", -1);
            two = obj.optDouble("two", -1);
            draw = obj.isNull("draw") ? null : obj.optDouble("draw");
        }

        boolean passes(int c) {
            if (one <= 1 || two <= 1) return false;
            if (c == 1) return one <= 3.0 && two <= 3.0;
            if (c == 2) return Math.max(one, two) > 4.0 && Math.max(one, two) < 7.5;
            return one >= 2.8 && one <= 4.0 && two >= 2.8 && two <= 4.0;
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        prefs = getSharedPreferences("filters", MODE_PRIVATE);
        try (InputStream input = getAssets().open("reader.js"); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int n;
            while ((n = input.read(buf)) != -1) out.write(buf, 0, n);
            reader = out.toString("UTF-8");
        } catch (Exception e) {
            reader = "";
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(7), dp(7), dp(7), dp(7));
        root.setBackgroundColor(Color.rgb(245, 248, 251));

        TextView title = new TextView(this);
        title.setText("⚽ Football Scanner 365");
        title.setTextSize(21);
        title.setTextColor(Color.rgb(20, 42, 69));
        root.addView(title);

        TextView disclaimer = new TextView(this);
        disclaimer.setText("PROVA: lettura manuale di quote visibili. Bookmaker NON verificato. Nessun aggiornamento in background.");
        disclaimer.setTextSize(12);
        disclaimer.setTextColor(Color.rgb(140, 70, 30));
        root.addView(disclaimer);

        HorizontalScrollView navScroll = new HorizontalScrollView(this);
        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        for (int i = 0; i < LEAGUES.length; i++) {
            final String address = URLS[i];
            Button button = new Button(this);
            button.setText(LEAGUES[i]);
            button.setTextSize(11);
            button.setAllCaps(false);
            button.setOnClickListener(v -> browser.loadUrl(address));
            nav.addView(button);
        }
        navScroll.addView(nav);
        root.addView(navScroll);

        browser = new WebView(this);
        browser.getSettings().setJavaScriptEnabled(true);
        browser.getSettings().setDomStorageEnabled(true);
        browser.setWebChromeClient(new WebChromeClient());
        browser.setWebViewClient(new WebViewClient() {
            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                String host = uri.getHost();
                if (host != null && (host.equals("diretta.it") || host.endsWith(".diretta.it"))) return false;
                if ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme())) {
                    startActivity(new Intent(Intent.ACTION_VIEW, uri));
                }
                return true;
            }
            @Override public void onPageFinished(WebView view, String url) {
                status.setText("Apri l'elenco delle partite con quote, poi premi «Leggi quote visibili».");
            }
        });
        root.addView(browser, new LinearLayout.LayoutParams(-1, 0, 5));

        LinearLayout tools = new LinearLayout(this);
        tools.setOrientation(LinearLayout.HORIZONTAL);
        Button scan = new Button(this);
        scan.setText("Leggi quote visibili");
        scan.setAllCaps(false);
        scan.setOnClickListener(v -> scan());
        tools.addView(scan, new LinearLayout.LayoutParams(0, -2, 2));
        Button exclude = new Button(this);
        exclude.setText("Esclusioni");
        exclude.setAllCaps(false);
        exclude.setOnClickListener(v -> editExclusions());
        tools.addView(exclude, new LinearLayout.LayoutParams(0, -2, 1));
        root.addView(tools);

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        for (int c = 1; c <= 3; c++) {
            final int selected = c;
            Button tab = new Button(this);
            tab.setText("CAT " + c);
            tab.setOnClickListener(v -> { category = selected; render(); });
            tabs.addView(tab, new LinearLayout.LayoutParams(0, -2, 1));
        }
        root.addView(tabs);

        status = new TextView(this);
        status.setTextSize(12);
        status.setTextColor(Color.DKGRAY);
        status.setText("Scegli un campionato e apri le quote.");
        root.addView(status);

        ScrollView scroll = new ScrollView(this);
        results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(results);
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 3));

        setContentView(root);
        render();
        browser.loadUrl(URLS[0]);
    }

    private void scan() {
        String address = browser.getUrl();
        if (reader.isEmpty()) { status.setText("Errore: modulo di lettura non disponibile."); return; }
        if (address == null || !address.startsWith("https://www.diretta.it/")) {
            status.setText("Apri una pagina di Diretta.it prima di leggere."); return;
        }
        status.setText("Lettura della pagina visualizzata...");
        browser.evaluateJavascript(reader, value -> {
            try {
                String result = (String) new JSONTokener(value).nextValue();
                JSONObject payload = new JSONObject(result);
                JSONArray data = payload.getJSONArray("matches");
                matches.clear();
                for (int i = 0; i < data.length(); i++) matches.add(new Match(data.getJSONObject(i)));
                status.setText(new SimpleDateFormat("HH:mm:ss", Locale.ITALY).format(new java.util.Date()) +
                    " • Righe: " + payload.optInt("totalNodes") +
                    " • Visibili: " + payload.optInt("visibleRows") +
                    " • Quote: " + matches.size() + " • " + payload.optString("note"));
                render();
            } catch (Exception ex) {
                status.setText("Nessuna lettura disponibile: il sito può essere incompatibile con questa prova.");
            }
        });
    }

    private boolean excluded(Match m) {
        String input = prefs.getString("excluded_" + category, "");
        for (String line : input.split("[,;\\n]")) {
            String name = line.trim();
            if (name.isEmpty()) continue;
            if (m.home.equalsIgnoreCase(name) || m.away.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    private void render() {
        results.removeAllViews();
        TextView header = new TextView(this);
        String rule = category == 1 ? "1 ≤ 3,00 e 2 ≤ 3,00"
          : category == 2 ? "Sfavorita > 4,00 e < 7,50" : "1 e 2 tra 2,80 e 4,00 inclusi";
        header.setText("Categoria " + category + " • " + rule);
        header.setTextColor(Color.BLACK);
        header.setTextSize(15);
        results.addView(header);
        int selected = 0;
        for (Match m : matches) {
            if (!m.passes(category) || excluded(m)) continue;
            selected++;
            TextView matchView = new TextView(this);
            matchView.setText("⭐ " + m.home + " - " + m.away + "\n1: " +
                String.format(Locale.ITALY, "%.2f", m.one) + "     2: " +
                String.format(Locale.ITALY, "%.2f", m.two));
            matchView.setTextSize(15);
            matchView.setTextColor(Color.rgb(15, 51, 82));
            matchView.setPadding(dp(6), dp(6), dp(6), dp(6));
            results.addView(matchView);
        }
        if (selected == 0) {
            TextView none = new TextView(this);
            none.setText(matches.isEmpty() ? "Nessuna partita ancora letta: premi «Leggi quote visibili»." :
                "Nessuna partita nella categoria selezionata.");
            results.addView(none);
        }
    }

    private void editExclusions() {
        EditText edit = new EditText(this);
        edit.setMinLines(4);
        edit.setGravity(Gravity.TOP);
        edit.setHint("Una squadra per riga");
        edit.setText(prefs.getString("excluded_" + category, ""));
        new AlertDialog.Builder(this).setTitle("Squadre escluse - Categoria " + category)
            .setView(edit).setNegativeButton("Annulla", null)
            .setPositiveButton("Salva", (dialog, id) -> {
                prefs.edit().putString("excluded_" + category, edit.getText().toString()).apply();
                render();
            }).show();
    }

    @Override public void onBackPressed() {
        if (browser != null && browser.canGoBack()) browser.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (browser != null) {
            browser.stopLoading();
            browser.destroy();
            browser = null;
        }
        super.onDestroy();
    }
}
