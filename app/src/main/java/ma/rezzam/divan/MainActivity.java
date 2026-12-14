package ma.rezzam.divan;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.io.FileOutputStream;
import java.io.InputStream;

public class MainActivity extends Activity {

    private static final int PICK = 7;
    private static final int GOLD = Color.parseColor("#F5D16B");
    private static final int TEXT = Color.parseColor("#F3ECFF");
    private static final int MUTED = Color.parseColor("#BFAEDD");

    private SharedPreferences p;
    private TextView status;
    private Button activate;
    private GridLayout grid;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        p = Stickers.prefs(this);

        ScrollView scroll = new ScrollView(this);
        GradientDrawable bg = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{Color.parseColor("#1B0F2E"), Color.parseColor("#3A1D63"), Color.parseColor("#14233F")});
        scroll.setBackground(bg);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20), dp(24), dp(20), dp(32));
        scroll.addView(root);

        TextView title = text("Divan", 34, GOLD, true);
        title.setTypeface(Typeface.create(Typeface.SERIF, Typeface.BOLD));
        root.addView(title);
        root.addView(text("Un sticker psychanalytique à côté de votre batterie.", 15, MUTED, false));

        // Carte : activation
        LinearLayout c1 = card(root, "1. Activer le service");
        status = text("", 15, TEXT, true);
        c1.addView(status);
        activate = button("Ouvrir l'Accessibilité");
        activate.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        c1.addView(activate);
        c1.addView(text("Dans Accessibilité, ouvrez « Applications installées » puis « Divan » et activez-le.\n\n"
                + "Si Samsung affiche « Paramètre restreint » : revenez ici, touchez le bouton ci-dessous, "
                + "puis menu ⋮ en haut à droite > « Autoriser les paramètres restreints ». Ensuite réessayez.", 13, MUTED, false));
        Button info = button("Infos de l'application (⋮)");
        info.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:" + getPackageName()))));
        c1.addView(info);

        // Carte : choix du sticker
        LinearLayout c2 = card(root, "2. Choisir le sticker");
        grid = new GridLayout(this);
        grid.setColumnCount(3);
        c2.addView(grid);
        Button mine = button("Utiliser ma propre image");
        mine.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("image/*");
            startActivityForResult(i, PICK);
        });
        c2.addView(mine);
        c2.addView(text("Astuce : une image PNG à fond transparent donne le meilleur rendu.", 13, MUTED, false));
        buildGrid();

        // Carte : réglages
        LinearLayout c3 = card(root, "3. Ajuster");
        c3.addView(toggle("Afficher le sticker", Stickers.K_ON, true));
        c3.addView(slider("Taille", Stickers.K_SIZE, 22, 12, 60, " dp"));
        c3.addView(slider("Position (distance depuis la droite)", Stickers.K_X, 95, 0, 420, " dp"));
        c3.addView(slider("Hauteur", Stickers.K_Y, 0, -15, 15, ""));
        c3.addView(text("Déplacez le curseur « Position » jusqu'à placer le sticker juste à gauche de votre batterie. "
                + "Le changement est visible tout de suite en haut de l'écran.", 13, MUTED, false));
        c3.addView(toggle("Afficher le % de batterie à côté", Stickers.K_PCT, false));
        c3.addView(toggle("Petite animation", Stickers.K_ANIM, true));
        c3.addView(toggle("Cacher en plein écran (expérimental)", Stickers.K_FULL, false));

        root.addView(text("\nDivan ne lit pas votre écran et ne collecte aucune donnée. "
                + "Il sert uniquement à dessiner le sticker.", 12, MUTED, false));

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean on = isServiceEnabled();
        status.setText(on ? "✓ Service actif" : "✗ Service inactif");
        status.setTextColor(on ? Color.parseColor("#8EF0B0") : Color.parseColor("#FF9A8A"));
        activate.setText(on ? "Réglages d'accessibilité" : "Ouvrir l'Accessibilité");
    }

    private boolean isServiceEnabled() {
        String s = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        return s != null && s.contains(getPackageName() + "/");
    }

    private void buildGrid() {
        grid.removeAllViews();
        String cur = p.getString(Stickers.K_STICKER, "psi");
        int n = Stickers.IDS.length + (Stickers.customFile(this).exists() ? 1 : 0);
        int w = (getResources().getDisplayMetrics().widthPixels - dp(40 + 32)) / 3;
        for (int i = 0; i < n; i++) {
            final String id = i < Stickers.IDS.length ? Stickers.IDS[i] : Stickers.CUSTOM;
            String name = i < Stickers.IDS.length ? Stickers.NAMES[i] : "Mon image";

            LinearLayout cell = new LinearLayout(this);
            cell.setOrientation(LinearLayout.VERTICAL);
            cell.setGravity(Gravity.CENTER);
            cell.setPadding(dp(6), dp(8), dp(6), dp(8));
            GradientDrawable g = new GradientDrawable();
            g.setCornerRadius(dp(16));
            boolean sel = id.equals(cur);
            g.setColor(sel ? Color.parseColor("#5A3592") : Color.parseColor("#26FFFFFF"));
            if (sel) g.setStroke(dp(2), GOLD);
            cell.setBackground(g);

            ImageView iv = new ImageView(this);
            iv.setImageDrawable(Stickers.drawable(this, id));
            cell.addView(iv, new LinearLayout.LayoutParams(dp(54), dp(54)));
            TextView t = text(name, 12, sel ? GOLD : TEXT, sel);
            t.setGravity(Gravity.CENTER);
            cell.addView(t);

            GridLayout.LayoutParams lp = new GridLayout.LayoutParams();
            lp.width = w;
            lp.setMargins(dp(4), dp(4), dp(4), dp(4));
            cell.setOnClickListener(v -> {
                p.edit().putString(Stickers.K_STICKER, id).apply();
                buildGrid();
            });
            grid.addView(cell, lp);
        }
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req != PICK || res != RESULT_OK || data == null || data.getData() == null) return;
        try (InputStream in = getContentResolver().openInputStream(data.getData())) {
            Bitmap src = BitmapFactory.decodeStream(in);
            if (src == null) throw new Exception();
            int max = Math.max(src.getWidth(), src.getHeight());
            float k = 256f / max;
            Bitmap sc = Bitmap.createScaledBitmap(src, Math.max(1, Math.round(src.getWidth() * k)),
                    Math.max(1, Math.round(src.getHeight() * k)), true);
            try (FileOutputStream out = new FileOutputStream(Stickers.customFile(this))) {
                sc.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            p.edit().putString(Stickers.K_STICKER, Stickers.CUSTOM)
                    .putInt(Stickers.K_CUSTOM_VER, p.getInt(Stickers.K_CUSTOM_VER, 0) + 1).apply();
            buildGrid();
        } catch (Exception e) {
            Toast.makeText(this, "Image illisible", Toast.LENGTH_SHORT).show();
        }
    }

    // ---- petits outils d'interface ----

    private int dp(float v) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics()));
    }

    private TextView text(String s, float sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private LinearLayout card(LinearLayout root, String title) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(16));
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(22));
        g.setColor(Color.parseColor("#1FFFFFFF"));
        g.setStroke(dp(1), Color.parseColor("#33F5D16B"));
        c.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = dp(18);
        root.addView(c, lp);
        c.addView(text(title, 18, GOLD, true));
        return c;
    }

    private Button button(String s) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextColor(Color.parseColor("#1B0F2E"));
        b.setTypeface(Typeface.DEFAULT_BOLD);
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(24));
        g.setColor(GOLD);
        b.setBackground(g);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, dp(48));
        lp.topMargin = dp(10);
        lp.bottomMargin = dp(4);
        b.setLayoutParams(lp);
        return b;
    }

    private View toggle(String label, String key, boolean def) {
        Switch s = new Switch(this);
        s.setText(label);
        s.setTextColor(TEXT);
        s.setTextSize(15);
        s.setPadding(0, dp(10), 0, dp(10));
        s.setChecked(p.getBoolean(key, def));
        s.setOnCheckedChangeListener((v, c) -> p.edit().putBoolean(key, c).apply());
        return s;
    }

    private View slider(String label, String key, int def, int min, int max, String unit) {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(0, dp(8), 0, dp(4));
        TextView t = text("", 15, TEXT, false);
        l.addView(t);
        SeekBar sb = new SeekBar(this);
        sb.setMin(min);
        sb.setMax(max);
        int cur = p.getInt(key, def);
        sb.setProgress(cur);
        t.setText(label + " : " + cur + unit);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int v, boolean user) {
                t.setText(label + " : " + v + unit);
                if (user) p.edit().putInt(key, v).apply();
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        l.addView(sb);
        return l;
    }
}
