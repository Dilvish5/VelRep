package cy.ionescu.velrep;

import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.TextView;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The Reports tab: totals for a period, sets per muscle group, per-exercise progress, and export. */
final class ReportsPage {
    private static final String KEY_PERIOD = "report_period";
    private static final String KEY_METRIC = "report_metric";
    private static final String KEY_EXERCISE = "report_exercise";
    private static final String KEY_EXPORT_ALL = "report_export_all";

    /** Rows shown on screen; exports always contain every session. */
    private static final int MAX_ROWS = 40;
    /** Above this size the text is saved to a file instead of being handed to a share intent. */
    private static final int MAX_SHARE_CHARS = 100000;

    private final MainActivity a;
    private final Db db;
    private final Period[] periods = Period.values();
    private final Metric[] metrics = Metric.values();

    private int periodIndex = 1;
    private int metricIndex = 0;
    private long exerciseId = -1;
    private boolean exportAll = true;
    private List<Exercise> exercises = new ArrayList<>();

    private final LinearLayout periodChips;
    private final LinearLayout metricChips;
    private final Spinner spExercise;
    private final ChartView chart;
    private final TextView stWorkouts;
    private final TextView stSets;
    private final TextView stReps;
    private final TextView stVolume;
    private final TextView lblVolume;
    private final View muscleCard;
    private final LinearLayout muscleBars;
    private final View progressContent;
    private final TextView txtEmpty;
    private final TextView txtMetricNote;
    private final TextView txtHero;
    private final TextView txtDelta;
    private final TextView txtBests;
    private final LinearLayout sessionsTable;
    private final TextView txtMoreRows;
    private final Button btnExport;

    ReportsPage(MainActivity activity, View root, Bundle state) {
        a = activity;
        db = Db.get(activity);
        if (state != null) {
            periodIndex = clamp(state.getInt(KEY_PERIOD, periodIndex), periods.length);
            metricIndex = clamp(state.getInt(KEY_METRIC, metricIndex), metrics.length);
            exerciseId = state.getLong(KEY_EXERCISE, -1);
            exportAll = state.getBoolean(KEY_EXPORT_ALL, true);
        }

        periodChips = root.findViewById(R.id.period_chips);
        metricChips = root.findViewById(R.id.metric_chips);
        spExercise = root.findViewById(R.id.sp_exercise);
        chart = root.findViewById(R.id.chart);
        stWorkouts = root.findViewById(R.id.st_workouts);
        stSets = root.findViewById(R.id.st_sets);
        stReps = root.findViewById(R.id.st_reps);
        stVolume = root.findViewById(R.id.st_volume);
        lblVolume = root.findViewById(R.id.lbl_volume);
        muscleCard = root.findViewById(R.id.muscle_card);
        muscleBars = root.findViewById(R.id.muscle_bars);
        progressContent = root.findViewById(R.id.progress_content);
        txtEmpty = root.findViewById(R.id.txt_reports_empty);
        txtMetricNote = root.findViewById(R.id.txt_metric_note);
        txtHero = root.findViewById(R.id.txt_hero);
        txtDelta = root.findViewById(R.id.txt_delta);
        txtBests = root.findViewById(R.id.txt_bests);
        sessionsTable = root.findViewById(R.id.sessions_table);
        txtMoreRows = root.findViewById(R.id.txt_more_rows);
        btnExport = root.findViewById(R.id.btn_export);

        LayoutInflater inflater = LayoutInflater.from(a);
        for (int i = 0; i < periods.length; i++) {
            final int index = i;
            TextView chip = (TextView) inflater.inflate(R.layout.item_chip, periodChips, false);
            chip.setText(periods[i].chip);
            chip.setOnClickListener(v -> {
                if (index == periodIndex) return;
                periodIndex = index;
                select(periodChips, index);
                refresh();
            });
            periodChips.addView(chip);
        }
        select(periodChips, periodIndex);

        for (int i = 0; i < metrics.length; i++) {
            final int index = i;
            TextView chip = (TextView) inflater.inflate(R.layout.item_chip, metricChips, false);
            chip.setText(metrics[i].chip);
            chip.setOnClickListener(v -> {
                if (index == metricIndex) return;
                metricIndex = index;
                select(metricChips, index);
                refreshExercise();
            });
            metricChips.addView(chip);
        }
        select(metricChips, metricIndex);

        spExercise.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position < exercises.size() && exercises.get(position).id != exerciseId) {
                    exerciseId = exercises.get(position).id;
                    refreshExercise();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });

        btnExport.setOnClickListener(v -> exportDialog());
    }

    /** Marks one chip of a row as the selected one. */
    private static void select(LinearLayout chips, int index) {
        for (int i = 0; i < chips.getChildCount(); i++) {
            chips.getChildAt(i).setSelected(i == index);
        }
    }

    void saveState(Bundle out) {
        out.putInt(KEY_PERIOD, periodIndex);
        out.putInt(KEY_METRIC, metricIndex);
        out.putLong(KEY_EXERCISE, exerciseId);
        out.putBoolean(KEY_EXPORT_ALL, exportAll);
    }

    void refresh() {
        Period period = periods[periodIndex];
        LocalDate today = LocalDate.now();
        String from = period.from(today);
        String to = period.to(today);
        String unit = Prefs.unit(a);

        Db.Totals totals = db.totals(from, to);
        stWorkouts.setText(Fmt.num(totals.workouts));
        stSets.setText(Fmt.num(totals.sets));
        stReps.setText(Fmt.num(totals.reps));
        stVolume.setText(Fmt.compact(totals.volume));
        lblVolume.setText(a.getString(R.string.stat_volume, unit));

        List<ReportData.MuscleCount> muscles = db.muscleCounts(from, to);
        int max = 1;
        for (ReportData.MuscleCount m : muscles) max = Math.max(max, m.sets);
        LayoutInflater inflater = LayoutInflater.from(a);
        muscleBars.removeAllViews();
        for (ReportData.MuscleCount m : muscles) {
            View row = inflater.inflate(R.layout.item_bar_row, muscleBars, false);
            ((TextView) row.findViewById(R.id.bar_label)).setText(m.muscle);
            ((TextView) row.findViewById(R.id.bar_value)).setText(Fmt.num(m.sets));
            setWeight(row.findViewById(R.id.bar_fill), m.sets);
            setWeight(row.findViewById(R.id.bar_rest), max - m.sets);
            muscleBars.addView(row);
        }
        muscleCard.setVisibility(muscles.isEmpty() ? View.GONE : View.VISIBLE);

        exercises = db.exercisesInRange(from, to);
        boolean hasData = !exercises.isEmpty();
        progressContent.setVisibility(hasData ? View.VISIBLE : View.GONE);
        txtEmpty.setVisibility(hasData ? View.GONE : View.VISIBLE);
        btnExport.setEnabled(hasData);
        btnExport.setAlpha(hasData ? 1f : 0.4f);
        if (!hasData) return;

        int index = 0;
        for (int i = 0; i < exercises.size(); i++) {
            if (exercises.get(i).id == exerciseId) index = i;
        }
        exerciseId = exercises.get(index).id;
        ArrayAdapter<Exercise> exerciseAdapter =
                new ArrayAdapter<>(a, android.R.layout.simple_spinner_item, exercises);
        exerciseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spExercise.setAdapter(exerciseAdapter);
        spExercise.setSelection(index);
        refreshExercise();
    }

    private void refreshExercise() {
        Period period = periods[periodIndex];
        LocalDate today = LocalDate.now();
        String unit = Prefs.unit(a);
        List<Session> sessions = db.sessions(exerciseId, period.from(today), period.to(today));

        Metric wanted = metrics[metricIndex];
        Metric metric = Metric.effective(wanted, sessions);
        txtMetricNote.setVisibility(metric == wanted ? View.GONE : View.VISIBLE);

        List<ChartRenderer.Point> points = new ArrayList<>();
        for (Session s : sessions) {
            points.add(new ChartRenderer.Point(LocalDate.parse(s.day).toEpochDay(), metric.of(s)));
        }
        chart.setData(points, metric.suffix(unit), !metric.usesWeight);
        chart.setContentDescription(ReportText.progressLine(sessions, metric, unit));

        // Where the exercise stands now, and how it moved over the period.
        int trend = Present.trend(sessions, metric);
        txtHero.setText(sessions.isEmpty() ? "" : metric.format(metric.of(sessions.get(sessions.size() - 1)), unit));
        txtDelta.setText(Present.trendLine(sessions, metric, unit));
        txtDelta.setTextColor(a.getColor(trend > 0 ? R.color.good : trend < 0 ? R.color.danger : R.color.text2));
        txtBests.setText(sessions.isEmpty() ? "" : ReportText.bestsLine(sessions, unit));

        // The table doubles as the plain-data view of the chart; newest session first.
        LayoutInflater inflater = LayoutInflater.from(a);
        sessionsTable.removeAllViews();
        int shown = 0;
        for (int i = sessions.size() - 1; i >= 0 && shown < MAX_ROWS; i--, shown++) {
            Session s = sessions.get(i);
            View row = inflater.inflate(R.layout.item_session_row, sessionsTable, false);
            ((TextView) row.findViewById(R.id.row_date)).setText(Fmt.dayMedium(s.day));
            ((TextView) row.findViewById(R.id.row_sets)).setText(s.setsCompact());
            ((TextView) row.findViewById(R.id.row_value)).setText(metric.format(metric.of(s), unit));
            sessionsTable.addView(row);
        }
        int hidden = sessions.size() - shown;
        txtMoreRows.setVisibility(hidden > 0 ? View.VISIBLE : View.GONE);
        if (hidden > 0) txtMoreRows.setText(a.getString(R.string.more_sessions, hidden));
    }

    private static void setWeight(View v, float weight) {
        LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) v.getLayoutParams();
        lp.weight = weight;
        v.setLayoutParams(lp);
    }

    private static int clamp(int value, int length) {
        return Math.max(0, Math.min(length - 1, value));
    }

    private Exercise currentExercise() {
        for (Exercise e : exercises) {
            if (e.id == exerciseId) return e;
        }
        return null;
    }

    // ------------------------------------------------------------------- export

    private void exportDialog() {
        Exercise current = currentExercise();
        if (current == null) {
            a.toast(a.getString(R.string.nothing_to_export));
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(a);
        View content = LayoutInflater.from(builder.getContext()).inflate(R.layout.dialog_export, null);
        final RadioButton rbAll = content.findViewById(R.id.rb_all);
        final RadioButton rbOne = content.findViewById(R.id.rb_one);
        rbOne.setText(a.getString(R.string.export_one, current.name));
        if (exportAll) rbAll.setChecked(true);
        else rbOne.setChecked(true);

        builder.setTitle(R.string.export_report)
                .setView(content)
                .setPositiveButton(R.string.export_pdf, (dialog, which) -> {
                    exportAll = rbAll.isChecked();
                    a.createDocument("application/pdf", fileName(".pdf"), MainActivity.REQ_SAVE_PDF);
                })
                .setNegativeButton(R.string.export_txt, (dialog, which) -> {
                    exportAll = rbAll.isChecked();
                    a.createDocument("text/plain", fileName(".txt"), MainActivity.REQ_SAVE_TXT);
                })
                .setNeutralButton(R.string.export_share, (dialog, which) -> {
                    exportAll = rbAll.isChecked();
                    share();
                })
                .show();
    }

    private String fileName(String extension) {
        return "velrep-report-" + LocalDate.now() + extension;
    }

    private ReportData buildReport() {
        return db.report(periods[periodIndex], LocalDate.now(), exportAll ? -1 : exerciseId,
                metrics[metricIndex], Prefs.unit(a));
    }

    private void share() {
        String text = ReportText.build(buildReport());
        if (text.length() > MAX_SHARE_CHARS) {
            a.toast(a.getString(R.string.too_long_to_share));
            return;
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, a.getString(R.string.share_subject));
        send.putExtra(Intent.EXTRA_TEXT, text);
        try {
            a.startActivity(Intent.createChooser(send, a.getString(R.string.export_share)));
        } catch (ActivityNotFoundException e) {
            a.toast(a.getString(R.string.err_no_share_app));
        }
    }

    /** Writes the report to the document the user just created in the system file picker. */
    void save(final Uri uri, final boolean pdf) {
        final Period period = periods[periodIndex];
        final Metric metric = metrics[metricIndex];
        final long only = exportAll ? -1 : exerciseId;
        final String unit = Prefs.unit(a);
        new Thread(() -> {
            String error = null;
            try (OutputStream out = a.getContentResolver().openOutputStream(uri)) {
                if (out == null) throw new IOException("Could not open the file");
                ReportData data = db.report(period, LocalDate.now(), only, metric, unit);
                if (pdf) {
                    PdfExporter.write(data, out);
                } else {
                    out.write(ReportText.build(data).getBytes(StandardCharsets.UTF_8));
                }
            } catch (Exception e) {
                error = String.valueOf(e.getMessage());
            }
            final String result = error;
            a.runOnUiThread(() -> a.onFileSaved(uri, pdf ? "application/pdf" : "text/plain", result));
        }).start();
    }
}
