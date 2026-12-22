package cy.ionescu.velrep;

import android.content.Context;
import android.content.SharedPreferences;

/** The two user settings: the weight unit label and the step of the +/- weight buttons. */
final class Prefs {
    static final String[] UNITS = {"kg", "lb"};
    static final float[] STEPS = {0.5f, 1f, 1.25f, 2.5f, 5f, 10f};

    private static final String KEY_UNIT = "unit";
    private static final String KEY_STEP = "step";

    private Prefs() {
    }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE);
    }

    static String unit(Context c) {
        return prefs(c).getString(KEY_UNIT, "kg");
    }

    static void setUnit(Context c, String unit) {
        prefs(c).edit().putString(KEY_UNIT, unit).apply();
    }

    static float step(Context c) {
        return prefs(c).getFloat(KEY_STEP, 2.5f);
    }

    static void setStep(Context c, float step) {
        prefs(c).edit().putFloat(KEY_STEP, step).apply();
    }
}
