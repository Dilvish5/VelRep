package cy.ionescu.velrep;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Log tab: a week strip to pick the day, that day's workout written as "weight × reps" lines,
 * the exercises done most often one tap away, and the "Add exercise" button.
 */
final class LogPage {
    private final MainActivity a;
    private final Db db;
    private LocalDate day = LocalDate.now();

    private final LinearLayout weekDays;
    private final TextView txtDate;
    private final TextView txtDateSub;
    private final TextView btnToday;
    private final TextView txtEmpty;
    private final View frequentBox;
    private final LinearLayout frequentChips;
    private final LinearLayout dayList;

    LogPage(MainActivity activity, View root) {
        a = activity;
        db = Db.get(activity);
        weekDays = root.findViewById(R.id.week_days);
        txtDate = root.findViewById(R.id.txt_date);
        txtDateSub = root.findViewById(R.id.txt_date_sub);
        btnToday = root.findViewById(R.id.btn_today);
        txtEmpty = root.findViewById(R.id.txt_empty_day);
        frequentBox = root.findViewById(R.id.frequent_box);
        frequentChips = root.findViewById(R.id.frequent_chips);
        dayList = root.findViewById(R.id.day_list);

        root.findViewById(R.id.btn_prev_week).setOnClickListener(v -> setDay(day.minusWeeks(1)));
        root.findViewById(R.id.btn_next_week).setOnClickListener(v -> setDay(day.plusWeeks(1)));
        root.findViewById(R.id.date_box).setOnClickListener(v -> pickDate());
        btnToday.setOnClickListener(v -> setDay(LocalDate.now()));
        root.findViewById(R.id.btn_add_exercise).setOnClickListener(v -> a.pickExercise());
    }

    LocalDate day() {
        return day;
    }

    /** Changes the day without redrawing; the caller refreshes afterwards. */
    void setDayQuietly(LocalDate d) {
        day = d;
    }

    private void setDay(LocalDate d) {
        day = d;
        refresh();
    }

    private void pickDate() {
        new DatePickerDialog(a,
                (picker, year, month, dayOfMonth) -> setDay(LocalDate.of(year, month + 1, dayOfMonth)),
                day.getYear(), day.getMonthValue() - 1, day.getDayOfMonth()).show();
    }

    void refresh() {
        final String iso = day.toString();
        final String unit = Prefs.unit(a);
        LocalDate today = LocalDate.now();
        LayoutInflater inflater = LayoutInflater.from(a);

        // Monday to Sunday around the selected day.
        LocalDate monday = day.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Set<String> logged = db.daysWithSets(monday.toString(), monday.plusDays(6).toString());
        weekDays.removeAllViews();
        for (int i = 0; i < 7; i++) {
            final LocalDate d = monday.plusDays(i);
            View cell = inflater.inflate(R.layout.item_week_day, weekDays, false);
            ((TextView) cell.findViewById(R.id.wd_name)).setText(Fmt.weekdayShort(d));
            TextView number = cell.findViewById(R.id.wd_num);
            number.setText(String.valueOf(d.getDayOfMonth()));
            number.setSelected(d.equals(day));
            number.setActivated(d.equals(today));
            cell.findViewById(R.id.wd_dot).setVisibility(logged.contains(d.toString()) ? View.VISIBLE : View.INVISIBLE);
            cell.setContentDescription(Fmt.dayLong(d.toString()));
            cell.setOnClickListener(v -> setDay(d));
            weekDays.addView(cell);
        }

        List<SetEntry> sets = db.setsOfDay(iso);
        Map<Long, List<SetEntry>> byExercise = new LinkedHashMap<>();
        double volume = 0;
        for (SetEntry s : sets) {
            List<SetEntry> group = byExercise.get(s.exerciseId);
            if (group == null) {
                group = new ArrayList<>();
                byExercise.put(s.exerciseId, group);
            }
            group.add(s);
            volume += s.weight * s.reps;
        }

        txtDate.setText(Fmt.dayTitle(iso));
        txtDateSub.setText(Present.daySummary(byExercise.size(), sets.size(), volume, unit));
        btnToday.setVisibility(day.equals(today) ? View.GONE : View.VISIBLE);

        dayList.removeAllViews();
        for (List<SetEntry> group : byExercise.values()) {
            final long exerciseId = group.get(0).exerciseId;
            final String name = group.get(0).exerciseName;
            View entry = inflater.inflate(R.layout.item_day_exercise, dayList, false);
            ((TextView) entry.findViewById(R.id.txt_name)).setText(name);
            ((TextView) entry.findViewById(R.id.txt_summary)).setText(Present.entryTotal(group, unit));
            LinearLayout rows = entry.findViewById(R.id.rows_box);
            SetRows.fill(inflater, rows, group, unit, R.layout.item_weight_row);
            entry.setOnClickListener(v -> a.openLog(exerciseId));
            entry.setOnLongClickListener(v -> {
                confirmRemove(exerciseId, name, iso);
                return true;
            });
            dayList.addView(entry);
        }
        txtEmpty.setVisibility(byExercise.isEmpty() ? View.VISIBLE : View.GONE);

        List<Exercise> frequent = db.frequentExercises(12);
        frequentBox.setVisibility(frequent.isEmpty() ? View.GONE : View.VISIBLE);
        frequentChips.removeAllViews();
        for (Exercise e : frequent) {
            final long id = e.id;
            TextView chip = (TextView) inflater.inflate(R.layout.item_chip, frequentChips, false);
            chip.setText(e.name);
            chip.setOnClickListener(v -> a.openLog(id));
            frequentChips.addView(chip);
        }
    }

    private void confirmRemove(final long exerciseId, String name, final String iso) {
        new AlertDialog.Builder(a)
                .setTitle(R.string.remove_from_day)
                .setMessage(a.getString(R.string.remove_from_day_msg, name, Fmt.dayLong(iso)))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    db.deleteExerciseDay(exerciseId, iso);
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
