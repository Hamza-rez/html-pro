package ma.rezzam.divan;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;

import java.io.File;

final class Stickers {
    static final String PREFS = "divan";
    static final String K_ON = "on";
    static final String K_STICKER = "sticker";
    static final String K_SIZE = "size";        // dp
    static final String K_X = "x";              // dp depuis le bord droit
    static final String K_Y = "y";              // dp, décalage vertical (-15..+15)
    static final String K_PCT = "pct";
    static final String K_ANIM = "anim";
    static final String K_FULL = "full";
    static final String K_CUSTOM_VER = "customVer";

    static final String[] IDS = {"psi", "divan", "iceberg", "cigare", "reve", "cle", "oeil", "lapsus"};
    static final String[] NAMES = {"Psi", "Divan", "Iceberg", "Cigare", "Rêve", "Clé des songes", "Œil", "Lapsus"};
    static final int[] RES = {
            R.drawable.sticker_psi, R.drawable.sticker_divan, R.drawable.sticker_iceberg,
            R.drawable.sticker_cigare, R.drawable.sticker_reve, R.drawable.sticker_cle,
            R.drawable.sticker_oeil, R.drawable.sticker_lapsus};

    static final String CUSTOM = "custom";

    private Stickers() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    static File customFile(Context c) {
        return new File(c.getFilesDir(), "custom.png");
    }

    static Drawable drawable(Context c, String id) {
        if (CUSTOM.equals(id)) {
            File f = customFile(c);
            if (f.exists()) {
                Bitmap b = BitmapFactory.decodeFile(f.getAbsolutePath());
                if (b != null) return new BitmapDrawable(c.getResources(), b);
            }
            id = "psi";
        }
        for (int i = 0; i < IDS.length; i++) {
            if (IDS[i].equals(id)) return c.getDrawable(RES[i]);
        }
        return c.getDrawable(R.drawable.sticker_psi);
    }
}
