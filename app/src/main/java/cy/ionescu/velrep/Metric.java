package cy.ionescu.velrep;

import java.util.List;

/** What a progress chart plots for each session. */
public enum Metric {
    MAX_WEIGHT("Max weight", "Max weight", true),
    EST_1RM("Estimated 1RM", "Est. 1RM", true),
    VOLUME("Session volume", "Volume", true),
    MAX_REPS("Max reps in a set", "Max reps", false),
    TOTAL_REPS("Total reps", "Total reps", false);

    public final String label;
    /** Short name for the metric chips. */
    public final String chip;
    public final boolean usesWeight;

    Metric(String label, String chip, boolean usesWeight) {
        this.label = label;
        this.chip = chip;
        this.usesWeight = usesWeight;
    }

    public double of(Session s) {
        switch (this) {
            case MAX_WEIGHT:
                return s.maxWeight();
            case EST_1RM:
                return s.best1Rm();
            case VOLUME:
                return s.volume();
            case MAX_REPS:
                return s.maxReps();
            default:
                return s.totalReps();
        }
    }

    /** Suffix for values of this metric, e.g. " kg" or " reps". */
    public String suffix(String unit) {
        return usesWeight ? " " + unit : " reps";
    }

    public String format(double value, String unit) {
        return (this == EST_1RM ? Fmt.num1(value) : Fmt.num(value)) + suffix(unit);
    }

    /** Falls back to a rep metric when the exercise was logged without weights. */
    public static Metric effective(Metric wanted, List<Session> sessions) {
        if (!wanted.usesWeight) return wanted;
        for (Session s : sessions) {
            if (s.hasWeight()) return wanted;
        }
        return MAX_REPS;
    }

    @Override
    public String toString() {
        return label;
    }
}
