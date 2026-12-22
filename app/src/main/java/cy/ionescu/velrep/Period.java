package cy.ionescu.velrep;

import java.time.LocalDate;

/** Time window of a report. */
public enum Period {
    DAYS_30("Last 30 days", "30 days", 30),
    MONTHS_3("Last 3 months", "3 months", 91),
    MONTHS_6("Last 6 months", "6 months", 182),
    YEAR_1("Last 12 months", "12 months", 365),
    ALL("All time", "All time", 0);

    public final String label;
    /** Short name for the period chips. */
    public final String chip;
    private final int days;

    Period(String label, String chip, int days) {
        this.label = label;
        this.chip = chip;
        this.days = days;
    }

    /** First day of the window (inclusive), as an ISO date. */
    public String from(LocalDate today) {
        return days == 0 ? "0000-01-01" : today.minusDays(days - 1).toString();
    }

    /** Last day of the window (inclusive), as an ISO date. */
    public String to(LocalDate today) {
        return days == 0 ? "9999-12-31" : today.toString();
    }

    @Override
    public String toString() {
        return label;
    }
}
