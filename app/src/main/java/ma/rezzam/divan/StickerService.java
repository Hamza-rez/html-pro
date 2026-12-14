package ma.rezzam.divan;

import android.accessibilityservice.AccessibilityService;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.BatteryManager;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class StickerService extends AccessibilityService
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    static volatile boolean running = false;

    private WindowManager wm;
    private LinearLayout box;
    private ImageView image;
    private TextView badge;
    private WindowManager.LayoutParams lp;
    private ObjectAnimator bob;
    private boolean attached = false;
    private boolean fullscreen = false;
    private int level = -1;
    private boolean charging = false;

    private final BroadcastReceiver battery = new BroadcastReceiver() {
        @Override
        public void onReceive(Context c, Intent i) {
            int l = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int s = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
            if (l >= 0 && s > 0) level = Math.round(l * 100f / s);
            int st = i.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
            charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL;
            updateBadge();
        }
    };

    @Override
    protected void onServiceConnected() {
        super.onServiceConnected();
        running = true;
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        build();
        Stickers.prefs(this).registerOnSharedPreferenceChangeListener(this);
        Intent sticky = registerReceiver(battery, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (sticky != null) battery.onReceive(this, sticky);
        apply();
    }

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : dp(24);
    }

    private void build() {
        box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER_VERTICAL);

        image = new ImageView(this);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        box.addView(image);

        badge = new TextView(this);
        badge.setTextColor(Color.WHITE);
        badge.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.parseColor("#6A3FB0"));
        g.setCornerRadius(dp(8));
        g.setStroke(dp(1), Color.parseColor("#F5D16B"));
        badge.setBackground(g);
        badge.setPadding(dp(4), 0, dp(4), 0);
        LinearLayout.LayoutParams bl = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        bl.leftMargin = dp(2);
        box.addView(badge, bl);

        lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                        | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.END;
        if (Build.VERSION.SDK_INT >= 28) {
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        }

        // Masquage en plein écran (vidéos, jeux) : expérimental, dépend du téléphone.
        if (Build.VERSION.SDK_INT >= 30) {
            box.setOnApplyWindowInsetsListener((v, insets) -> {
                boolean visible = insets.isVisible(WindowInsets.Type.statusBars());
                boolean fs = !visible;
                if (fs != fullscreen) {
                    fullscreen = fs;
                    v.post(this::updateVisibility);
                }
                return insets;
            });
        }
    }

    private void apply() {
        if (box == null) return;
        SharedPreferences p = Stickers.prefs(this);
        int size = p.getInt(Stickers.K_SIZE, 22);
        int x = p.getInt(Stickers.K_X, 95);
        int y = p.getInt(Stickers.K_Y, 0);

        int px = dp(size);
        image.setImageDrawable(Stickers.drawable(this, p.getString(Stickers.K_STICKER, "psi")));
        image.setLayoutParams(new LinearLayout.LayoutParams(px, px));
        badge.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(dp(9), px * 0.42f));
        badge.setVisibility(p.getBoolean(Stickers.K_PCT, false) ? View.VISIBLE : View.GONE);
        updateBadge();

        lp.x = dp(x);
        lp.y = (statusBarHeight() - px) / 2 + dp(y);

        if (p.getBoolean(Stickers.K_ANIM, true)) {
            if (bob == null) {
                bob = ObjectAnimator.ofFloat(image, View.TRANSLATION_Y, -dp(1.5f), dp(1.5f));
                bob.setDuration(1400);
                bob.setRepeatMode(ValueAnimator.REVERSE);
                bob.setRepeatCount(ValueAnimator.INFINITE);
                bob.start();
            }
        } else if (bob != null) {
            bob.cancel();
            bob = null;
            image.setTranslationY(0);
        }

        updateVisibility();
        if (attached) {
            try { wm.updateViewLayout(box, lp); } catch (Exception ignored) {}
        }
    }

    private void updateVisibility() {
        SharedPreferences p = Stickers.prefs(this);
        boolean show = p.getBoolean(Stickers.K_ON, true);
        if (show && !attached) {
            try { wm.addView(box, lp); attached = true; } catch (Exception ignored) {}
        } else if (!show && attached) {
            try { wm.removeView(box); } catch (Exception ignored) {}
            attached = false;
        }
        if (attached) {
            boolean hide = fullscreen && p.getBoolean(Stickers.K_FULL, false);
            box.setAlpha(hide ? 0f : 1f);
        }
    }

    private void updateBadge() {
        if (badge == null || level < 0) return;
        badge.setText(charging ? level + "%⚡" : level + "%");
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences p, String key) {
        if (box != null) box.post(this::apply);
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {}

    @Override
    public void onInterrupt() {}

    @Override
    public void onDestroy() {
        running = false;
        try { unregisterReceiver(battery); } catch (Exception ignored) {}
        Stickers.prefs(this).unregisterOnSharedPreferenceChangeListener(this);
        if (attached) {
            try { wm.removeView(box); } catch (Exception ignored) {}
        }
        super.onDestroy();
    }
}
