package cy.ionescu.velrep;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Number, date and set formatting shared by the screens and the reports. */
public final class Fmt {
    private static final DecimalFormatSymbols US = new DecimalFormatSymbols(Locale.US);
    private static final DecimalFormat NUM = new DecimalFormat("#,##0.##", US);
    private static final DecimalFormat NUM1 = new DecimalFormat("#,##0.#", US);
    private static final DecimalFormat PLAIN = new DecimalFormat("0.##", US);

    private static final DateTimeFormatter DAY_LONG = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_MEDIUM = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_SHORT = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH);
    private static final DateTimeFormatter WEEKDAY = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH);
    private static final DateTimeFormatter WEEKDAY_SHORT = DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_TITLE = DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_TITLE_YEAR = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_BRIEF = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH);
    private static final DateTimeFormatter DAY_BRIEF_YEAR = DateTimeFormatter.ofPattern("EEE d MMM yyyy", Locale.ENGLISH);

    private Fmt() {
    }

    /** "1,680" or "62.5": grouping separators, at most two decimals. */
    public static synchronized String num(double v) {
        return NUM.format(v);
    }

    /** Like {@link #num} with at most one decimal. */
    public static synchronized String num1(double v) {
        return NUM1.format(v);
    }

    /** No grouping separators, for putting a number back into an input field. */
    public static synchronized String plain(double v) {
        return PLAIN.format(v);
    }

    /** "1,284", "12.9K", "4.2M". */
    public static String compact(double v) {
        double a = Math.abs(v);
        if (a < 10000) return num(Math.round(v));
        if (a < 1000000) return num1(v / 1000) + "K";
        return num1(v / 1000000) + "M";
    }

    /** "Tue, 22 Dec 2026" */
    public static String dayLong(String iso) {
        return LocalDate.parse(iso).format(DAY_LONG);
    }

    /** "22 Dec 2026" */
    public static String dayMedium(String iso) {
        return LocalDate.parse(iso).format(DAY_MEDIUM);
    }

    /** "22 Dec" */
    public static String dayShort(LocalDate d) {
        return d.format(DAY_SHORT);
    }

    /** "Dec 2026" */
    public static String monthYear(LocalDate d) {
        return d.format(MONTH_YEAR);
    }

    private static boolean thisYear(LocalDate d) {
        return d.getYear() == LocalDate.now().getYear();
    }

    /** "Tuesday, 22 December"; the year is added when it is not the current one. */
    public static String dayTitle(String iso) {
        LocalDate d = LocalDate.parse(iso);
        return d.format(thisYear(d) ? DAY_TITLE : DAY_TITLE_YEAR);
    }

    /** "Fri 18 Dec"; the year is added when it is not the current one. */
    public static String dayBrief(String iso) {
        LocalDate d = LocalDate.parse(iso);
        return d.format(thisYear(d) ? DAY_BRIEF : DAY_BRIEF_YEAR);
    }

    /** "Tuesday" */
    public static String weekday(LocalDate d) {
        return d.format(WEEKDAY);
    }

    /** "Tue" */
    public static String weekdayShort(LocalDate d) {
        return d.format(WEEKDAY_SHORT);
    }

    /** "Dec", or "Dec 2025" when it is not the current year. */
    public static String monthLabel(LocalDate d) {
        return d.format(thisYear(d) ? MONTH : MONTH_YEAR);
    }

    /** "60 kg × 10", or "10 reps" when there is no weight. */
    public static String set(double weight, int reps, String unit) {
        return weight > 0 ? num(weight) + " " + unit + " × " + reps : reps + " reps";
    }

    /** "60×10" */
    public static String setCompact(double weight, int reps) {
        return num(weight) + "×" + reps;
    }

    /** "3 sets", "1 set". */
    public static String plural(int n, String noun) {
        return num(n) + " " + noun + (n == 1 ? "" : "s");
    }

    /** "+33.3%", "−5%", or "" when there is no baseline to compare with. */
    public static String change(double from, double to) {
        if (from <= 0) return "";
        double pct = (to - from) / from * 100;
        String sign = pct > 0.05 ? "+" : pct < -0.05 ? "−" : "";
        return sign + num1(Math.abs(pct)) + "%";
    }

    /** @return the weight, 0 for an empty field (bodyweight), or -1 if it is not a valid number */
    public static double parseWeight(String s) {
        String t = s == null ? "" : s.trim().replace(',', '.');
        if (t.isEmpty()) return 0;
        try {
            double v = Double.parseDouble(t);
            return v >= 0 && v < 100000 ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    /** @return the number of reps, or -1 if the text is not a whole number above zero */
    public static int parseReps(String s) {
        String t = s == null ? "" : s.trim();
        try {
            int v = Integer.parseInt(t);
            return v > 0 && v < 100000 ? v : -1;
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
