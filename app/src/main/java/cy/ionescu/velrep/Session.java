package cy.ionescu.velrep;

import java.util.ArrayList;
import java.util.List;

/** All sets of one exercise on one day. */
public final class Session {
    public final String day;
    public final List<SetEntry> sets = new ArrayList<>();

    public Session(String day) {
        this.day = day;
    }

    /** Epley estimate of the one-repetition maximum. */
    public static double estimate1Rm(double weight, int reps) {
        if (weight <= 0 || reps <= 0) return 0;
        if (reps == 1) return weight;
        return weight * (1 + reps / 30.0);
    }

    public double maxWeight() {
        double max = 0;
        for (SetEntry s : sets) max = Math.max(max, s.weight);
        return max;
    }

    public double best1Rm() {
        double max = 0;
        for (SetEntry s : sets) max = Math.max(max, estimate1Rm(s.weight, s.reps));
        return max;
    }

    public double volume() {
        double sum = 0;
        for (SetEntry s : sets) sum += s.weight * s.reps;
        return sum;
    }

    public int totalReps() {
        int sum = 0;
        for (SetEntry s : sets) sum += s.reps;
        return sum;
    }

    public int maxReps() {
        int max = 0;
        for (SetEntry s : sets) max = Math.max(max, s.reps);
        return max;
    }

    public boolean hasWeight() {
        return maxWeight() > 0;
    }

    /** Heaviest set; ties go to the one with more reps. */
    public SetEntry topSet() {
        SetEntry top = null;
        for (SetEntry s : sets) {
            if (top == null || s.weight > top.weight || (s.weight == top.weight && s.reps > top.reps)) {
                top = s;
            }
        }
        return top;
    }

    /** "60×10, 60×10, 62.5×8", or "12, 10, 8 reps" when no weight was logged. */
    public String setsCompact() {
        boolean weighted = hasWeight();
        StringBuilder sb = new StringBuilder();
        for (SetEntry s : sets) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(weighted ? Fmt.setCompact(s.weight, s.reps) : String.valueOf(s.reps));
        }
        if (!weighted && sb.length() > 0) sb.append(" reps");
        return sb.toString();
    }
}
