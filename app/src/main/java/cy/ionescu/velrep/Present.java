package cy.ionescu.velrep;

import java.util.ArrayList;
import java.util.List;

/**
 * How logged data is worded and arranged on screen. Kept free of Android classes so it can be
 * exercised on a desktop JVM; the screens only bind these results to views.
 */
public final class Present {
    /** How many rep boxes fit on one line (see item_weight_row.xml). */
    public static final int BOXES_PER_ROW = 6;

    private Present() {
    }

    /** One line of the gym shorthand "85 kg × 8 7 6 6": a weight and the reps of each set done with it. */
    public static final class Row {
        /** "85 kg", "BW" for bodyweight sets, or "" when the line continues the previous one. */
        public final String weight;
        public final int[] reps;

        Row(String weight, int[] reps) {
            this.weight = weight;
            this.reps = reps;
        }
    }

    /** "85 kg", or "BW" for a set without external weight. */
    public static String weight(double weight, String unit) {
        return weight > 0 ? Fmt.num(weight) + " " + unit : "BW";
    }

    /**
     * Arranges sets the way lifters write them down: consecutive sets at the same weight share a line,
     * and a line that would need more than {@link #BOXES_PER_ROW} boxes continues on the next one.
     */
    public static List<Row> rows(List<SetEntry> sets, String unit) {
        List<Row> out = new ArrayList<>();
        int i = 0;
        while (i < sets.size()) {
            double weight = sets.get(i).weight;
            int end = i;
            while (end < sets.size() && sets.get(end).weight == weight) end++;
            for (int start = i; start < end; start += BOXES_PER_ROW) {
                int n = Math.min(BOXES_PER_ROW, end - start);
                int[] reps = new int[n];
                for (int k = 0; k < n; k++) reps[k] = sets.get(start + k).reps;
                out.add(new Row(start == i ? weight(weight, unit) : "", reps));
            }
            i = end;
        }
        return out;
    }

    /** "3 exercises, 9 sets, 4,628 kg" */
    public static String daySummary(int exercises, int sets, double volume, String unit) {
        if (sets == 0) return "Nothing logged";
        return Fmt.plural(exercises, "exercise") + ", " + Fmt.plural(sets, "set")
                + (volume > 0 ? ", " + Fmt.num(Math.round(volume)) + " " + unit : "");
    }

    /** The figure beside an exercise: its volume, or its reps when no weight was used. */
    public static String entryTotal(List<SetEntry> sets, String unit) {
        double volume = 0;
        int reps = 0;
        for (SetEntry s : sets) {
            volume += s.weight * s.reps;
            reps += s.reps;
        }
        return volume > 0 ? Fmt.num(volume) + " " + unit : Fmt.plural(reps, "rep");
    }

    /** "9 sets, 67 reps" */
    public static String counts(int sets, int reps) {
        return Fmt.plural(sets, "set") + ", " + Fmt.plural(reps, "rep");
    }

    /** 1, 0 or -1: did the metric rise, hold or fall between the first and the last session? */
    public static int trend(List<Session> sessions, Metric metric) {
        if (sessions.size() < 2) return 0;
        double first = metric.of(sessions.get(0));
        double last = metric.of(sessions.get(sessions.size() - 1));
        return last > first + 1e-9 ? 1 : last < first - 1e-9 ? -1 : 0;
    }

    /** "▲ 25.9% from 67.5 kg over 20 sessions" */
    public static String trendLine(List<Session> sessions, Metric metric, String unit) {
        int n = sessions.size();
        if (n == 0) return "";
        if (n == 1) return "1 session so far";
        double first = metric.of(sessions.get(0));
        double last = metric.of(sessions.get(n - 1));
        int trend = trend(sessions, metric);
        String lead;
        if (trend == 0) {
            lead = "No change ";
        } else {
            String percent = first > 0 ? Fmt.num1(Math.abs((last - first) / first * 100)) + "% " : "";
            lead = (trend > 0 ? "▲ " : "▼ ") + percent;
        }
        return lead + "from " + metric.format(first, unit) + " over " + Fmt.plural(n, "session");
    }
}
