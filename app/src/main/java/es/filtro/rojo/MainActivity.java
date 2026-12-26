package es.filtro.rojo;

import android.app.*;
import android.content.*;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.*;
import android.widget.*;

public class MainActivity extends Activity {
    private static final int BG = 0xFF0E0E10, CARD = 0xFF1A1A1E, TEXT = 0xFFF2F2F2,
            MUTED = 0xFF8E8E96, ACCENT = 0xFFFF5A4D;
    private SharedPreferences p;
    private LinearLayout page, card;
    private ScrollView scroll;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = getSharedPreferences("f", MODE_PRIVATE);
        if (b == null) p.edit().putBoolean("on", true).apply();
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
    }

    @Override protected void onResume() { super.onResume(); build(); FilterService.sync(this); }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void build() {
        int y = scroll == null ? 0 : scroll.getScrollY();
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(32), dp(20), dp(32));
        scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFitsSystemWindows(true);
        scroll.addView(page);
        setContentView(scroll);
        page.addView(label("Filtro Rojo", 28, TEXT));

        if (!hasPermission()) {
            section("PERMISO NECESARIO");
            button(card, "Permitir mostrar sobre otras apps", true,
                    () -> startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            android.net.Uri.parse("package:" + getPackageName()))));
        }

        section("FILTRO");
        toggle("Encendido", "on");
        slider("Intensidad", "alpha", 40, 80, " %");
        slider("Atenuación extra", "dim", 0, 70, " %");

        section("COLOR");
        LinearLayout row = new LinearLayout(this);
        card.addView(row);
        preset(row, "Tarde", 255, 90, 0, 40, 20);
        preset(row, "Noche", 255, 0, 0, 55, 40);
        button(row, "Mío", false, this::loadMine);
        button(card, "Guardar actual como «Mío»", true, this::saveMine);
        slider("Rojo", "r", 255, 255, "");
        slider("Verde", "g", 40, 255, "");
        slider("Azul", "b", 0, 255, "");

        section("HORARIO");
        toggle("Automático", "auto");
        time("Empieza", "start", 20 * 60 + 30);
        time("Termina", "end", 7 * 60);
        slider("Transición", "fade", 60, 120, " min");

        scroll.post(() -> scroll.scrollTo(0, y));
    }

    private boolean hasPermission() { return Settings.canDrawOverlays(this); }

    private TextView label(String text, int size, int color) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        return t;
    }

    private GradientDrawable round(int color) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(16));
        return g;
    }

    private void section(String title) {
        TextView t = label(title, 12, MUTED);
        t.setPadding(dp(4), dp(24), 0, dp(8));
        page.addView(t);
        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(8), dp(16), dp(8));
        card.setBackground(round(CARD));
        page.addView(card);
    }

    private void button(LinearLayout parent, String text, boolean wide, Runnable r) {
        TextView b = label(text, 14, TEXT);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(8), dp(12), dp(8), dp(12));
        b.setBackground(round(0xFF2A2A30));
        b.setOnClickListener(v -> r.run());
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(wide ? -1 : 0, -2, wide ? 0 : 1);
        lp.setMargins(dp(4), dp(8), dp(4), dp(8));
        parent.addView(b, lp);
    }

    private void toggle(String text, String key) {
        Switch s = new Switch(this);
        s.setText(text);
        s.setTextSize(16);
        s.setTextColor(TEXT);
        s.setPadding(0, dp(12), 0, dp(12));
        s.setThumbTintList(ColorStateList.valueOf(ACCENT));
        s.setChecked(p.getBoolean(key, false));
        s.setOnCheckedChangeListener((v, on) -> {
            p.edit().putBoolean(key, on).apply();
            FilterService.sync(this);
        });
        card.addView(s);
    }

    private void slider(String text, String key, int def, int max, String unit) {
        SeekBar s = new SeekBar(this);
        s.setMax(max);
        s.setProgress(p.getInt(key, def));
        s.setProgressTintList(ColorStateList.valueOf(ACCENT));
        s.setThumbTintList(ColorStateList.valueOf(ACCENT));
        s.setPadding(dp(8), dp(8), dp(8), dp(12));
        TextView t = label(text + "  ·  " + s.getProgress() + unit, 14, TEXT);
        t.setPadding(0, dp(10), 0, 0);
        s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar x, int v, boolean user) {
                t.setText(text + "  ·  " + v + unit);
                if (user) p.edit().putInt(key, v).apply();
            }
            public void onStartTrackingTouch(SeekBar x) { }
            public void onStopTrackingTouch(SeekBar x) { }
        });
        card.addView(t);
        card.addView(s);
    }

    private void preset(LinearLayout row, String name, int r, int g, int b, int alpha, int dim) {
        button(row, name, false, () -> apply(r, g, b, alpha, dim));
    }

    private void apply(int r, int g, int b, int alpha, int dim) {
        p.edit().putInt("r", r).putInt("g", g).putInt("b", b)
                .putInt("alpha", alpha).putInt("dim", dim).apply();
        build();
    }

    private void saveMine() {
        p.edit().putInt("mr", p.getInt("r", 255)).putInt("mg", p.getInt("g", 40))
                .putInt("mb", p.getInt("b", 0)).putInt("ma", p.getInt("alpha", 40))
                .putInt("md", p.getInt("dim", 0)).apply();
        Toast.makeText(this, "Guardado", Toast.LENGTH_SHORT).show();
    }

    private void loadMine() {
        if (!p.contains("mr")) {
            Toast.makeText(this, "Primero guarda un ajuste", Toast.LENGTH_SHORT).show();
            return;
        }
        apply(p.getInt("mr", 255), p.getInt("mg", 0), p.getInt("mb", 0),
                p.getInt("ma", 40), p.getInt("md", 0));
    }

    private void time(String text, String key, int def) {
        int m = p.getInt(key, def);
        button(card, String.format("%s  ·  %02d:%02d", text, m / 60, m % 60), true, () ->
            new TimePickerDialog(this, (v, h, min) -> {
                p.edit().putInt(key, h * 60 + min).apply();
                build();
            }, m / 60, m % 60, true).show());
    }
}
