package cy.ionescu.velrep;

import java.util.List;

/** Renders a report as plain text (for a .txt file or for sharing). */
public final class ReportText {
    private static final String NL = "\n";
    private static final String RULE = "------------------------------------------------------------";

    private ReportText() {
    }

    public static String build(ReportData d) {
        StringBuilder sb = new StringBuilder();
        sb.append("VELREP - PROGRESS REPORT").append(NL);
        sb.append("Period: ").append(d.periodLabel);
        if (d.firstDay != null) {
            sb.append(" (").append(d.firstDay).append(" to ").append(d.lastDay).append(")");
        }
        sb.append(NL);
        sb.append("Generated: ").append(d.generatedDay).append(NL);

        if (d.exercises.isEmpty()) {
            sb.append(NL).append("No workouts logged in this period.").append(NL);
            return sb.toString();
        }

        if (!d.singleExercise) {
            sb.append(NL).append("SUMMARY").append(NL);
            sb.append(pad("Workouts", 12)).append(Fmt.num(d.workouts)).append(NL);
            sb.append(pad("Sets", 12)).append(Fmt.num(d.sets)).append(NL);
            sb.append(pad("Reps", 12)).append(Fmt.num(d.reps)).append(NL);
            sb.append(pad("Volume", 12)).append(Fmt.num(Math.round(d.volume))).append(' ').append(d.unit).append(NL);

            if (!d.muscles.isEmpty()) {
                sb.append(NL).append("SETS BY MUSCLE GROUP").append(NL);
                for (ReportData.MuscleCount m : d.muscles) {
                    sb.append(pad(m.muscle, 12)).append(Fmt.num(m.sets)).append(NL);
                }
            }
        }

        for (ReportData.ExerciseReport e : d.exercises) {
            exercise(sb, e, d);
        }
        return sb.toString();
    }

    private static void exercise(StringBuilder sb, ReportData.ExerciseReport e, ReportData d) {
        List<Session> sessions = e.sessions;
        if (sessions.isEmpty()) return;
        Metric m = Metric.effective(d.metric, sessions);

        sb.append(NL).append(RULE).append(NL);
        sb.append(e.exercise.name).append(" (").append(e.exercise.muscle).append(")").append(NL);
        sb.append(progressLine(sessions, m, d.unit)).append(NL);
        sb.append(bestsLine(sessions, d.unit)).append(NL);
        sb.append(NL);
        sb.append(pad("Date", 12)).append(pad("Top set", 12)).append(padLeft("Volume", 8)).append("  Sets").append(NL);
        for (Session s : sessions) {
            sb.append(pad(s.day, 12));
            sb.append(pad(topSet(s), 12));
            sb.append(padLeft(s.hasWeight() ? Fmt.num(s.volume()) : "-", 8));
            sb.append("  ").append(s.setsCompact()).append(NL);
        }
    }

    /** "80×5" for the heaviest set, or "12 reps" when no weight was logged. */
    public static String topSet(Session s) {
        SetEntry top = s.topSet();
        if (top == null) return "";
        return s.hasWeight() ? Fmt.setCompact(top.weight, top.reps) : top.reps + " reps";
    }

    /** "Max weight: 60 kg → 80 kg (+33.3%) over 12 sessions" */
    public static String progressLine(List<Session> sessions, Metric m, String unit) {
        int n = sessions.size();
        if (n == 0) return "No sessions";
        double first = m.of(sessions.get(0));
        double last = m.of(sessions.get(n - 1));
        if (n == 1) {
            return m.label + ": " + m.format(last, unit) + ", 1 session";
        }
        String change = Fmt.change(first, last);
        return m.label + ": " + m.format(first, unit) + " → " + m.format(last, unit)
                + (change.isEmpty() ? "" : " (" + change + ")") + " over " + Fmt.plural(n, "session");
    }

    /** "Best weight 80 kg (18 Dec 2026), est. 1RM 93.3 kg, session volume 2,480 kg" */
    public static String bestsLine(List<Session> sessions, String unit) {
        double bestWeight = 0;
        double best1Rm = 0;
        double bestVolume = 0;
        int bestReps = 0;
        int bestTotalReps = 0;
        String bestWeightDay = null;
        for (Session s : sessions) {
            if (s.maxWeight() > bestWeight) {
                bestWeight = s.maxWeight();
                bestWeightDay = s.day;
            }
            best1Rm = Math.max(best1Rm, s.best1Rm());
            bestVolume = Math.max(bestVolume, s.volume());
            bestReps = Math.max(bestReps, s.maxReps());
            bestTotalReps = Math.max(bestTotalReps, s.totalReps());
        }
        if (bestWeight > 0) {
            return "Best weight " + Fmt.num(bestWeight) + " " + unit + " (" + Fmt.dayMedium(bestWeightDay) + ")"
                    + ", est. 1RM " + Fmt.num1(best1Rm) + " " + unit
                    + ", session volume " + Fmt.num(bestVolume) + " " + unit;
        }
        return "Most reps in a set " + Fmt.num(bestReps) + ", in a session " + Fmt.num(bestTotalReps);
    }

    private static String pad(String s, int width) {
        StringBuilder sb = new StringBuilder(s);
        while (sb.length() < width) sb.append(' ');
        return sb.toString();
    }

    private static String padLeft(String s, int width) {
        StringBuilder sb = new StringBuilder();
        for (int i = s.length(); i < width; i++) sb.append(' ');
        return sb.append(s).toString();
    }
}
