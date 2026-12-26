package es.filtro.rojo;

import android.accessibilityservice.AccessibilityService;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.util.DisplayMetrics;
import android.view.*;
import android.view.accessibility.AccessibilityEvent;
import java.util.Calendar;

public class FilterService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {
    private View view;
    private SharedPreferences p;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable tick = this::update;
    private final BroadcastReceiver screen = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) { update(); }
    };

    @Override protected void onServiceConnected() {
        p = getSharedPreferences("f", MODE_PRIVATE);
        p.registerOnSharedPreferenceChangeListener(this);
        IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON);
        f.addAction(Intent.ACTION_TIME_CHANGED);
        f.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        registerReceiver(screen, f);
        view = new View(this);
        DisplayMetrics m = new DisplayMetrics();
        WindowManager wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        wm.getDefaultDisplay().getRealMetrics(m);
        int side = (int) (Math.max(m.widthPixels, m.heightPixels) * 1.3f);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(side, side,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 28) lp.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        wm.addView(view, lp);
        update();
    }

    /** 0..1: cuánto filtro toca ahora según el horario y la transición. */
    private float factor() {
        if (!p.getBoolean("auto", false)) return 1f;
        Calendar c = Calendar.getInstance();
        int now = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE);
        int start = p.getInt("start", 21 * 60), end = p.getInt("end", 7 * 60);
        int len = (end - start + 1440) % 1440, in = (now - start + 1440) % 1440;
        if (in >= len) return 0f;
        int fade = p.getInt("fade", 30);
        return fade == 0 ? 1f : Math.min(1f, (in + 1) / (float) fade);
    }

    private void update() {
        h.removeCallbacks(tick);
        if (view == null) return;
        float k = p.getBoolean("on", false) ? factor() : 0f;
        float a = k * p.getInt("alpha", 40) / 100f;
        float d = k * p.getInt("dim", 0) / 100f;
        float total = 1 - (1 - a) * (1 - d);
        float s = total > 0 ? a * (1 - d) / total : 0;
        view.setBackgroundColor(Color.argb((int) (Math.min(total, .85f) * 255),
                (int) (p.getInt("r", 255) * s), (int) (p.getInt("g", 40) * s),
                (int) (p.getInt("b", 0) * s)));
        view.setVisibility(total > 0 ? View.VISIBLE : View.GONE);
        // Solo hay temporizador si el horario está activo
        if (p.getBoolean("on", false) && p.getBoolean("auto", false))
            h.postDelayed(tick, 60_000);
    }

    @Override public void onSharedPreferenceChanged(SharedPreferences s, String key) { update(); }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    @Override public boolean onUnbind(Intent i) {
        h.removeCallbacks(tick);
        if (view != null) {
            unregisterReceiver(screen);
            p.unregisterOnSharedPreferenceChangeListener(this);
            ((WindowManager) getSystemService(WINDOW_SERVICE)).removeView(view);
            view = null;
        }
        return false;
    }
}
