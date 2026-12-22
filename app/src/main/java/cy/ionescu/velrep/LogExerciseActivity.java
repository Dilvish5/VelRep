package cy.ionescu.velrep;

import android.app.Activity;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** Logs the sets of one exercise on one day: add a set, tap a set to change or delete it. */
public class LogExerciseActivity extends Activity {
    public static final String EXTRA_EXERCISE_ID = "exercise_id";
    public static final String EXTRA_DAY = "day";

    private static final String KEY_EDITING = "editing";

    private Db db;
    private Exercise exercise;
    private String day;
    private String unit;
    private float step;

    private List<SetEntry> sets = new ArrayList<>();
    /** Id of the set being edited, or -1 when the form adds a new set. */
    private long editingId = -1;

    private LinearLayout setsList;
    private TextView txtNoSets;
    private TextView txtSetsLabel;
    private View lastCard;
    private TextView txtLastDay;
    private LinearLayout lastRows;
    private TextView txtBest;
    private EditText edWeight;
    private EditText edReps;
    private Button btnAdd;
    private Button btnDelete;
    private Button btnCancel;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_log_exercise);
        db = Db.get(this);

        day = getIntent().getStringExtra(EXTRA_DAY);
        exercise = db.exercise(getIntent().getLongExtra(EXTRA_EXERCISE_ID, -1));
        if (exercise == null || day == null) {
            finish();
            return;
        }
        unit = Prefs.unit(this);
        step = Prefs.step(this);

        setsList = findViewById(R.id.sets_list);
        txtNoSets = findViewById(R.id.txt_no_sets);
        txtSetsLabel = findViewById(R.id.txt_sets_label);
        lastCard = findViewById(R.id.last_card);
        txtLastDay = findViewById(R.id.txt_last_day);
        lastRows = findViewById(R.id.last_rows);
        txtBest = findViewById(R.id.txt_best);
        edWeight = findViewById(R.id.ed_weight);
        edReps = findViewById(R.id.ed_reps);
        btnAdd = findViewById(R.id.btn_add);
        btnDelete = findViewById(R.id.btn_delete);
        btnCancel = findViewById(R.id.btn_cancel);

        ((TextView) findViewById(R.id.txt_title)).setText(exercise.name);
        ((TextView) findViewById(R.id.txt_subtitle)).setText(exercise.muscle + ", " + Fmt.dayTitle(day));
        ((TextView) findViewById(R.id.lbl_weight)).setText(getString(R.string.weight_label, unit));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_weight_minus).setOnClickListener(v -> stepWeight(-step));
        findViewById(R.id.btn_weight_plus).setOnClickListener(v -> stepWeight(step));
        findViewById(R.id.btn_reps_minus).setOnClickListener(v -> stepReps(-1));
        findViewById(R.id.btn_reps_plus).setOnClickListener(v -> stepReps(1));
        btnAdd.setOnClickListener(v -> addOrSave());
        btnDelete.setOnClickListener(v -> deleteEditing());
        btnCancel.setOnClickListener(v -> stopEditing());
        // "Done" on the keyboard logs the set, so several sets can be entered without leaving the keyboard.
        edReps.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_DONE) return false;
            addOrSave();
            return true;
        });

        if (state != null) editingId = state.getLong(KEY_EDITING, -1);
        refresh();
        if (state == null) prefill();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putLong(KEY_EDITING, editingId);
    }

    // ------------------------------------------------------------------ display

    private void refresh() {
        sets = db.sets(exercise.id, day);

        boolean stillThere = false;
        for (SetEntry s : sets) {
            if (s.id == editingId) stillThere = true;
        }
        if (!stillThere) editingId = -1;

        SetEntry best = db.bestSet(exercise.id);
        boolean hasBest = best != null && best.weight > 0;

        LayoutInflater inflater = LayoutInflater.from(this);
        setsList.removeAllViews();
        int number = 1;
        for (final SetEntry s : sets) {
            View row = inflater.inflate(R.layout.item_set, setsList, false);
            ((TextView) row.findViewById(R.id.set_number)).setText(String.valueOf(number++));
            ((TextView) row.findViewById(R.id.set_weight)).setText(Present.weight(s.weight, unit));
            ((TextView) row.findViewById(R.id.set_reps)).setText(String.valueOf(s.reps));
            double oneRm = Session.estimate1Rm(s.weight, s.reps);
            ((TextView) row.findViewById(R.id.set_extra)).setText(
                    oneRm > 0 && s.reps > 1 ? getString(R.string.est_1rm, Fmt.num1(oneRm), unit) : "");
            // The heaviest set ever logged for this exercise carries the PR mark.
            row.findViewById(R.id.set_pr).setVisibility(hasBest && best.id == s.id ? View.VISIBLE : View.GONE);
            row.setSelected(s.id == editingId);
            row.setOnClickListener(v -> startEditing(s));
            setsList.addView(row);
        }
        txtNoSets.setVisibility(sets.isEmpty() ? View.VISIBLE : View.GONE);
        txtSetsLabel.setText(sets.isEmpty()
                ? getString(R.string.sets_today)
                : getString(R.string.sets_today) + ", " + Fmt.plural(sets.size(), "set"));

        String previous = db.previousDay(exercise.id, day);
        if (previous == null) {
            lastCard.setVisibility(View.GONE);
        } else {
            lastCard.setVisibility(View.VISIBLE);
            txtLastDay.setText(getString(R.string.last_time, Fmt.dayBrief(previous)));
            SetRows.fill(inflater, lastRows, db.sets(exercise.id, previous), unit, R.layout.item_weight_row_ghost);
        }

        if (hasBest) {
            txtBest.setVisibility(View.VISIBLE);
            txtBest.setText(getString(R.string.personal_best,
                    Fmt.set(best.weight, best.reps, unit), Fmt.dayMedium(best.day)));
        } else {
            txtBest.setVisibility(View.GONE);
        }

        boolean editing = editingId >= 0;
        btnAdd.setText(editing ? R.string.save : R.string.add_set);
        btnDelete.setVisibility(editing ? View.VISIBLE : View.GONE);
        btnCancel.setVisibility(editing ? View.VISIBLE : View.GONE);
    }

    /** Starts the form with the most likely next set: today's last one, else the first one of last time. */
    private void prefill() {
        if (!sets.isEmpty()) {
            SetEntry s = sets.get(sets.size() - 1);
            setInputs(s.weight, s.reps);
            return;
        }
        String previous = db.previousDay(exercise.id, day);
        if (previous == null) return;
        List<SetEntry> last = db.sets(exercise.id, previous);
        if (!last.isEmpty()) setInputs(last.get(0).weight, last.get(0).reps);
    }

    private void setInputs(double weight, int reps) {
        edWeight.setText(weight > 0 ? Fmt.plain(weight) : "");
        edReps.setText(reps > 0 ? String.valueOf(reps) : "");
    }

    // ------------------------------------------------------------------ actions

    private void stepWeight(float delta) {
        double current = Math.max(0, Fmt.parseWeight(edWeight.getText().toString()));
        double next = Math.max(0, current + delta);
        edWeight.setText(next > 0 ? Fmt.plain(next) : "");
        edWeight.setSelection(edWeight.length());
    }

    private void stepReps(int delta) {
        int current = Math.max(0, Fmt.parseReps(edReps.getText().toString()));
        int next = Math.max(1, current + delta);
        edReps.setText(String.valueOf(next));
        edReps.setSelection(edReps.length());
    }

    private void addOrSave() {
        double weight = Fmt.parseWeight(edWeight.getText().toString());
        int reps = Fmt.parseReps(edReps.getText().toString());
        if (weight < 0) {
            edWeight.setError(getString(R.string.err_weight));
            return;
        }
        if (reps <= 0) {
            edReps.setError(getString(R.string.err_reps));
            return;
        }
        if (editingId >= 0) {
            db.updateSet(editingId, weight, reps);
            editingId = -1;
        } else {
            SetEntry best = db.bestSet(exercise.id);
            db.addSet(exercise.id, day, weight, reps);
            if (best != null && best.weight > 0 && weight > best.weight) {
                Toast.makeText(this, getString(R.string.new_best, Fmt.num(weight), unit),
                        Toast.LENGTH_SHORT).show();
            }
        }
        refresh();
    }

    private void startEditing(SetEntry s) {
        editingId = s.id;
        setInputs(s.weight, s.reps);
        refresh();
    }

    private void stopEditing() {
        editingId = -1;
        refresh();
    }

    private void deleteEditing() {
        if (editingId >= 0) db.deleteSet(editingId);
        editingId = -1;
        refresh();
    }
}
