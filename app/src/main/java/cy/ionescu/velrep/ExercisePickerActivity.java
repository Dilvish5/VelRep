package cy.ionescu.velrep;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.PopupMenu;
import android.widget.Spinner;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The exercise catalogue. Opened from "Add exercise" it returns the chosen exercise; opened from the
 * menu ("manage" mode) a tap edits instead. Either way: search, filter by muscle group, add a new
 * exercise, long-press to rename or delete one.
 */
public class ExercisePickerActivity extends Activity {
    public static final String EXTRA_MANAGE = "manage";
    public static final String EXTRA_EXERCISE_ID = "exercise_id";

    private static final int ROW_HEADER = 0;
    private static final int ROW_EXERCISE = 1;
    private static final int ROW_CREATE = 2;

    private static final int MENU_EDIT = 1;
    private static final int MENU_DELETE = 2;

    private static final class Row {
        final int type;
        final String text;
        final Exercise exercise;

        Row(int type, String text, Exercise exercise) {
            this.type = type;
            this.text = text;
            this.exercise = exercise;
        }
    }

    private Db db;
    private boolean manage;
    private List<Exercise> all = new ArrayList<>();
    private List<Exercise> frequent = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final RowAdapter adapter = new RowAdapter();
    private String query = "";
    /** Selected muscle group filter, or null for all. */
    private String muscle;

    private EditText edSearch;
    private LinearLayout chips;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_exercise_picker);
        db = Db.get(this);
        manage = getIntent().getBooleanExtra(EXTRA_MANAGE, false);

        ((TextView) findViewById(R.id.txt_title)).setText(manage ? R.string.manage_title : R.string.pick_title);
        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_new).setOnClickListener(v -> editDialog(null, query));

        edSearch = findViewById(R.id.ed_search);
        edSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString().trim();
                rebuild();
            }
        });

        chips = findViewById(R.id.muscle_chips);
        LayoutInflater inflater = LayoutInflater.from(this);
        addChip(inflater, getString(R.string.all), null);
        for (String m : SeedExercises.MUSCLES) addChip(inflater, m, m);

        ListView list = findViewById(R.id.list);
        list.setEmptyView(findViewById(R.id.txt_empty_list));
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) -> onRowClick(rows.get(position)));
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            Row row = rows.get(position);
            if (row.type != ROW_EXERCISE) return false;
            rowMenu(view, row.exercise);
            return true;
        });

        query = edSearch.getText().toString().trim();
        reload();
    }

    private void addChip(LayoutInflater inflater, String label, final String value) {
        TextView chip = (TextView) inflater.inflate(R.layout.item_chip, chips, false);
        chip.setText(label);
        chip.setTag(value);
        chip.setSelected(value == null);
        chip.setOnClickListener(v -> {
            muscle = value;
            for (int i = 0; i < chips.getChildCount(); i++) {
                View c = chips.getChildAt(i);
                Object tag = c.getTag();
                c.setSelected(value == null ? tag == null : value.equals(tag));
            }
            rebuild();
        });
        chips.addView(chip);
    }

    /** Re-reads the catalogue from the database. */
    private void reload() {
        all = db.exercises();
        frequent = manage ? new ArrayList<Exercise>() : db.frequentExercises(8);
        rebuild();
    }

    /** Applies the search text and the muscle filter. */
    private void rebuild() {
        rows.clear();
        String q = query.toLowerCase(Locale.ROOT);
        String[] words = q.isEmpty() ? new String[0] : q.split("\\s+");
        boolean filtering = !q.isEmpty() || muscle != null;

        if (!filtering && !frequent.isEmpty()) {
            rows.add(new Row(ROW_HEADER, getString(R.string.frequently_used), null));
            for (Exercise e : frequent) rows.add(new Row(ROW_EXERCISE, null, e));
            rows.add(new Row(ROW_HEADER, getString(R.string.all_exercises), null));
        }

        boolean exactMatch = false;
        for (Exercise e : all) {
            String name = e.name.toLowerCase(Locale.ROOT);
            if (name.equals(q)) exactMatch = true;
            if (muscle != null && !muscle.equals(e.muscle)) continue;
            boolean matches = true;
            for (String w : words) {
                if (!name.contains(w)) {
                    matches = false;
                    break;
                }
            }
            if (matches) rows.add(new Row(ROW_EXERCISE, null, e));
        }

        // Typed something that is not in the list yet: offer to add it in one tap.
        if (!q.isEmpty() && !exactMatch) rows.add(new Row(ROW_CREATE, query, null));
        adapter.notifyDataSetChanged();
    }

    private void onRowClick(Row row) {
        if (row.type == ROW_CREATE) {
            editDialog(null, row.text);
        } else if (row.type == ROW_EXERCISE) {
            if (manage) editDialog(row.exercise, null);
            else choose(row.exercise.id);
        }
    }

    private void choose(long exerciseId) {
        setResult(RESULT_OK, new Intent().putExtra(EXTRA_EXERCISE_ID, exerciseId));
        finish();
    }

    private void rowMenu(View anchor, final Exercise e) {
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add(0, MENU_EDIT, 0, getString(R.string.edit));
        menu.getMenu().add(0, MENU_DELETE, 1, getString(R.string.delete));
        menu.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_EDIT) editDialog(e, null);
            else confirmDelete(e);
            return true;
        });
        menu.show();
    }

    // ----------------------------------------------------------- add / edit / delete

    /** @param existing the exercise to edit, or null to create one named {@code suggestedName} */
    private void editDialog(final Exercise existing, String suggestedName) {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        View content = LayoutInflater.from(builder.getContext()).inflate(R.layout.dialog_exercise, null);
        final EditText edName = content.findViewById(R.id.ed_name);
        final Spinner spMuscle = content.findViewById(R.id.sp_muscle);

        ArrayAdapter<String> muscles = new ArrayAdapter<>(builder.getContext(),
                android.R.layout.simple_spinner_item, SeedExercises.MUSCLES);
        muscles.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spMuscle.setAdapter(muscles);

        String group = existing != null ? existing.muscle : muscle != null ? muscle : "Other";
        int groupIndex = SeedExercises.MUSCLES.length - 1;
        for (int i = 0; i < SeedExercises.MUSCLES.length; i++) {
            if (SeedExercises.MUSCLES[i].equals(group)) groupIndex = i;
        }
        spMuscle.setSelection(groupIndex);

        edName.setText(existing != null ? existing.name : suggestedName == null ? "" : suggestedName);
        edName.setSelection(edName.length());

        final AlertDialog dialog = builder
                .setTitle(existing == null ? R.string.new_exercise : R.string.edit_exercise)
                .setView(content)
                .setPositiveButton(R.string.save, null)
                .setNegativeButton(android.R.string.cancel, null)
                .create();
        // The Save button is wired after show() so a validation error keeps the dialog open.
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String name = edName.getText().toString().trim();
            String chosen = (String) spMuscle.getSelectedItem();
            if (name.isEmpty()) {
                edName.setError(getString(R.string.err_name));
                return;
            }
            if (existing == null) {
                long id = db.addExercise(name, chosen);
                if (id < 0) {
                    edName.setError(getString(R.string.err_duplicate));
                    return;
                }
                dialog.dismiss();
                if (manage) reload();
                else choose(id);
            } else {
                if (!db.updateExercise(existing.id, name, chosen)) {
                    edName.setError(getString(R.string.err_duplicate));
                    return;
                }
                dialog.dismiss();
                reload();
            }
        }));
        if (dialog.getWindow() != null) {
            dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
        }
        dialog.show();
        edName.requestFocus();
    }

    private void confirmDelete(final Exercise e) {
        int logged = db.countSets(e.id);
        String message = logged > 0
                ? getString(R.string.delete_exercise_with_sets, e.name, logged)
                : getString(R.string.delete_exercise_msg, e.name);
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_exercise)
                .setMessage(message)
                .setPositiveButton(R.string.delete, (d, which) -> {
                    db.deleteExercise(e.id);
                    reload();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    // ------------------------------------------------------------------ adapter

    private final class RowAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return rows.size();
        }

        @Override
        public Object getItem(int position) {
            return rows.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public int getViewTypeCount() {
            return 2;
        }

        @Override
        public int getItemViewType(int position) {
            return rows.get(position).type == ROW_HEADER ? 0 : 1;
        }

        @Override
        public boolean areAllItemsEnabled() {
            return false;
        }

        @Override
        public boolean isEnabled(int position) {
            return rows.get(position).type != ROW_HEADER;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            Row row = rows.get(position);
            LayoutInflater inflater = LayoutInflater.from(ExercisePickerActivity.this);
            if (row.type == ROW_HEADER) {
                TextView v = (TextView) (convertView != null
                        ? convertView
                        : inflater.inflate(R.layout.item_section, parent, false));
                v.setText(row.text);
                return v;
            }
            View v = convertView != null ? convertView : inflater.inflate(R.layout.item_exercise, parent, false);
            TextView name = v.findViewById(R.id.txt_name);
            TextView sub = v.findViewById(R.id.txt_muscle);
            if (row.type == ROW_CREATE) {
                name.setText(getString(R.string.create_named, row.text));
                sub.setText(R.string.create_hint);
            } else {
                name.setText(row.exercise.name);
                sub.setText(row.exercise.custom
                        ? getString(R.string.custom_exercise, row.exercise.muscle)
                        : row.exercise.muscle);
            }
            return v;
        }
    }
}
