package cy.ionescu.velrep;

import android.app.AlertDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** The History tab: every day with a workout, newest first. Tap to open it, long-press to delete it. */
final class HistoryPage {
    private final MainActivity a;
    private final Db db;
    private final DayAdapter adapter = new DayAdapter();
    private List<Db.DaySummary> days = new ArrayList<>();

    HistoryPage(MainActivity activity, View root) {
        a = activity;
        db = Db.get(activity);
        ListView list = root.findViewById(R.id.history_list);
        list.setEmptyView(root.findViewById(R.id.txt_empty_history));
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, position, id) ->
                a.openDay(LocalDate.parse(days.get(position).day)));
        list.setOnItemLongClickListener((parent, view, position, id) -> {
            confirmDelete(days.get(position));
            return true;
        });
    }

    void refresh() {
        days = db.history();
        adapter.notifyDataSetChanged();
    }

    private void confirmDelete(final Db.DaySummary d) {
        new AlertDialog.Builder(a)
                .setTitle(R.string.delete_workout)
                .setMessage(a.getString(R.string.delete_workout_msg, Fmt.dayLong(d.day), d.sets))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    db.deleteDay(d.day);
                    refresh();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private final class DayAdapter extends BaseAdapter {
        @Override
        public int getCount() {
            return days.size();
        }

        @Override
        public Object getItem(int position) {
            return days.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            View v = convertView != null
                    ? convertView
                    : LayoutInflater.from(a).inflate(R.layout.item_history, parent, false);
            Db.DaySummary d = days.get(position);
            String unit = Prefs.unit(a);
            LocalDate date = LocalDate.parse(d.day);
            ((TextView) v.findViewById(R.id.txt_daynum)).setText(String.valueOf(date.getDayOfMonth()));
            ((TextView) v.findViewById(R.id.txt_month)).setText(Fmt.monthLabel(date));
            ((TextView) v.findViewById(R.id.txt_weekday)).setText(Fmt.weekday(date));
            ((TextView) v.findViewById(R.id.txt_volume)).setText(
                    d.volume > 0 ? Fmt.num(Math.round(d.volume)) + " " + unit : "");
            ((TextView) v.findViewById(R.id.txt_names)).setText(d.names);
            ((TextView) v.findViewById(R.id.txt_counts)).setText(Present.counts(d.sets, d.reps));
            return v;
        }
    }
}
