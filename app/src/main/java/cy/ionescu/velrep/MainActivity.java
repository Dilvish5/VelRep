package cy.ionescu.velrep;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.PopupMenu;
import android.widget.Toast;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

/** The one main screen: three tabs (Log, History, Reports) and the overflow menu. */
public class MainActivity extends Activity {
    static final int REQ_PICK_EXERCISE = 1;
    static final int REQ_SAVE_PDF = 2;
    static final int REQ_SAVE_TXT = 3;
    static final int REQ_SAVE_CSV = 4;

    private static final String KEY_TAB = "tab";
    private static final String KEY_DAY = "day";

    private static final int MENU_EXERCISES = 1;
    private static final int MENU_UNIT = 2;
    private static final int MENU_STEP = 3;
    private static final int MENU_CSV = 4;
    private static final int MENU_PRIVACY = 5;

    private Db db;
    private final View[] pages = new View[3];
    private final View[] tabs = new View[3];
    private int tab;

    private LogPage logPage;
    private HistoryPage historyPage;
    private ReportsPage reportsPage;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_main);
        db = Db.get(this);

        pages[0] = findViewById(R.id.page_log);
        pages[1] = findViewById(R.id.page_history);
        pages[2] = findViewById(R.id.page_reports);
        tabs[0] = findViewById(R.id.nav_log);
        tabs[1] = findViewById(R.id.nav_history);
        tabs[2] = findViewById(R.id.nav_reports);

        logPage = new LogPage(this, pages[0]);
        historyPage = new HistoryPage(this, pages[1]);
        reportsPage = new ReportsPage(this, pages[2], state);

        for (int i = 0; i < tabs.length; i++) {
            final int index = i;
            tabs[i].setOnClickListener(v -> showTab(index));
        }
        findViewById(R.id.btn_menu).setOnClickListener(this::showMenu);

        if (state != null) {
            tab = Math.max(0, Math.min(2, state.getInt(KEY_TAB, 0)));
            String day = state.getString(KEY_DAY);
            if (day != null) logPage.setDayQuietly(LocalDate.parse(day));
        }
        applyTab();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshCurrent();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt(KEY_TAB, tab);
        out.putString(KEY_DAY, logPage.day().toString());
        reportsPage.saveState(out);
    }

    // --------------------------------------------------------------------- tabs

    void showTab(int index) {
        tab = index;
        applyTab();
        refreshCurrent();
    }

    private void applyTab() {
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisibility(i == tab ? View.VISIBLE : View.GONE);
            tabs[i].setSelected(i == tab);
        }
    }

    private void refreshCurrent() {
        if (tab == 0) logPage.refresh();
        else if (tab == 1) historyPage.refresh();
        else reportsPage.refresh();
    }

    /** Opens the Log tab on a given day (used by the History tab). */
    void openDay(LocalDate day) {
        logPage.setDayQuietly(day);
        showTab(0);
    }

    // --------------------------------------------------------------- navigation

    void pickExercise() {
        startActivityForResult(new Intent(this, ExercisePickerActivity.class), REQ_PICK_EXERCISE);
    }

    void openLog(long exerciseId) {
        Intent i = new Intent(this, LogExerciseActivity.class);
        i.putExtra(LogExerciseActivity.EXTRA_EXERCISE_ID, exerciseId);
        i.putExtra(LogExerciseActivity.EXTRA_DAY, logPage.day().toString());
        startActivity(i);
    }

    /** Asks the system file picker where to save a new document. */
    void createDocument(String mime, String fileName, int requestCode) {
        Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType(mime);
        i.putExtra(Intent.EXTRA_TITLE, fileName);
        try {
            startActivityForResult(i, requestCode);
        } catch (ActivityNotFoundException e) {
            toast(getString(R.string.err_no_file_picker));
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null) return;
        switch (requestCode) {
            case REQ_PICK_EXERCISE: {
                long id = data.getLongExtra(ExercisePickerActivity.EXTRA_EXERCISE_ID, -1);
                if (id >= 0) openLog(id);
                break;
            }
            case REQ_SAVE_PDF:
            case REQ_SAVE_TXT:
                if (data.getData() != null) reportsPage.save(data.getData(), requestCode == REQ_SAVE_PDF);
                break;
            case REQ_SAVE_CSV:
                if (data.getData() != null) saveCsv(data.getData());
                break;
            default:
                break;
        }
    }

    // --------------------------------------------------------------------- menu

    private void showMenu(View anchor) {
        String unit = Prefs.unit(this);
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, MENU_EXERCISES, 0, getString(R.string.menu_exercises));
        menu.getMenu().add(0, MENU_UNIT, 1, getString(R.string.menu_unit, unit));
        menu.getMenu().add(0, MENU_STEP, 2, getString(R.string.menu_step, Fmt.num(Prefs.step(this)), unit));
        menu.getMenu().add(0, MENU_CSV, 3, getString(R.string.menu_csv));
        menu.getMenu().add(0, MENU_PRIVACY, 4, getString(R.string.menu_privacy));
        menu.setOnMenuItemClickListener(item -> {
            switch (item.getItemId()) {
                case MENU_EXERCISES: {
                    Intent i = new Intent(this, ExercisePickerActivity.class);
                    i.putExtra(ExercisePickerActivity.EXTRA_MANAGE, true);
                    startActivity(i);
                    return true;
                }
                case MENU_UNIT:
                    chooseUnit();
                    return true;
                case MENU_STEP:
                    chooseStep();
                    return true;
                case MENU_CSV:
                    createDocument("text/csv", "velrep-data-" + LocalDate.now() + ".csv", REQ_SAVE_CSV);
                    return true;
                case MENU_PRIVACY:
                    new AlertDialog.Builder(this)
                            .setTitle(R.string.menu_privacy)
                            .setMessage(R.string.privacy_text)
                            .setPositiveButton(android.R.string.ok, null)
                            .show();
                    return true;
                default:
                    return false;
            }
        });
        menu.show();
    }

    private void chooseUnit() {
        String unit = Prefs.unit(this);
        int current = 0;
        for (int i = 0; i < Prefs.UNITS.length; i++) {
            if (Prefs.UNITS[i].equals(unit)) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.unit_title)
                .setSingleChoiceItems(Prefs.UNITS, current, (dialog, which) -> {
                    Prefs.setUnit(this, Prefs.UNITS[which]);
                    dialog.dismiss();
                    toast(getString(R.string.unit_changed));
                    refreshCurrent();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void chooseStep() {
        String unit = Prefs.unit(this);
        float step = Prefs.step(this);
        String[] labels = new String[Prefs.STEPS.length];
        int current = -1;
        for (int i = 0; i < labels.length; i++) {
            labels[i] = Fmt.num(Prefs.STEPS[i]) + " " + unit;
            if (Prefs.STEPS[i] == step) current = i;
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.step_title)
                .setSingleChoiceItems(labels, current, (dialog, which) -> {
                    Prefs.setStep(this, Prefs.STEPS[which]);
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------ exports

    private void saveCsv(final Uri uri) {
        final String unit = Prefs.unit(this);
        new Thread(() -> {
            String error = null;
            try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IOException("Could not open the file");
                out.write(db.csv(unit).getBytes(StandardCharsets.UTF_8));
            } catch (Exception e) {
                error = String.valueOf(e.getMessage());
            }
            final String result = error;
            runOnUiThread(() -> onFileSaved(uri, "text/csv", result));
        }).start();
    }

    /** Called on the main thread when an export finished; {@code error} is null on success. */
    void onFileSaved(final Uri uri, final String mime, String error) {
        if (isFinishing() || isDestroyed()) return;
        if (error != null) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.export_failed)
                    .setMessage(error)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        new AlertDialog.Builder(this)
                .setMessage(R.string.file_saved)
                .setPositiveButton(R.string.open, (dialog, which) -> openFile(uri, mime))
                .setNegativeButton(R.string.close, null)
                .show();
    }

    private void openFile(Uri uri, String mime) {
        Intent i = new Intent(Intent.ACTION_VIEW);
        i.setDataAndType(uri, mime);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(i);
        } catch (ActivityNotFoundException | SecurityException e) {
            toast(getString(R.string.err_no_viewer));
        }
    }

    void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show();
    }
}
