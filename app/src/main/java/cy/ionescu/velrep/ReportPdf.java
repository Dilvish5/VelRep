package cy.ionescu.velrep;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Lays the progress report out on A4 pages: summary, sets per muscle group, then for every exercise
 * a progress chart and a table of sessions. Draws through {@link Gfx} only (see PdfExporter for the
 * Android side), so the layout can also be rendered on a desktop JVM.
 */
public final class ReportPdf {

    /** Supplies a fresh page whenever the layout runs out of room. */
    public interface Pages {
        Gfx newPage();
    }

    /** A4 in PostScript points. */
    public static final float W = 595f;
    public static final float H = 842f;

    private static final float M = 42f;
    private static final float BOTTOM = H - 46f;

    private static final int INK = 0xFF191919;
    private static final int INK2 = 0xFF666666;
    private static final int RULE = 0xFFDDDDDD;
    private static final int TILE = 0xFFF3F3F3;
    private static final int SERIES = 0xFF257DE0;

    private static final float COL_DATE = M;
    private static final float COL_TOP = M + 82;
    private static final float COL_VOLUME_RIGHT = M + 212;
    private static final float COL_SETS = M + 230;

    private final ReportData d;
    private final Pages pages;
    private Gfx g;
    private float y;
    private int page;

    private ReportPdf(ReportData d, Pages pages) {
        this.d = d;
        this.pages = pages;
    }

    /** @return the number of pages produced */
    public static int render(ReportData d, Pages pages) {
        ReportPdf r = new ReportPdf(d, pages);
        r.run();
        return r.page;
    }

    private void run() {
        newPage();
        header();
        if (d.exercises.isEmpty()) {
            y += 24;
            g.text("No workouts logged in this period.", M, y, 11, INK2, false, Gfx.LEFT);
            return;
        }
        if (!d.singleExercise) {
            tiles();
            muscles();
        }
        for (ReportData.ExerciseReport e : d.exercises) {
            exercise(e);
        }
    }

    private void newPage() {
        g = pages.newPage();
        page++;
        g.text("VelRep", M, H - 26, 8, INK2, false, Gfx.LEFT);
        g.text("Page " + page, W - M, H - 26, 8, INK2, false, Gfx.RIGHT);
        y = M;
    }

    private void need(float height) {
        if (y + height > BOTTOM) newPage();
    }

    private void header() {
        y = M + 16;
        g.text("Progress report", M, y, 22, INK, true, Gfx.LEFT);
        y += 18;
        String range = d.firstDay == null
                ? ""
                : "   ·   " + Fmt.dayMedium(d.firstDay) + " – " + Fmt.dayMedium(d.lastDay);
        g.text(d.periodLabel + range, M, y, 10, INK2, false, Gfx.LEFT);
        g.text("Generated " + Fmt.dayMedium(d.generatedDay), W - M, y, 10, INK2, false, Gfx.RIGHT);
        y += 6;
    }

    private void tiles() {
        String[] labels = {"Workouts", "Sets", "Reps", "Volume (" + d.unit + ")"};
        String[] values = {Fmt.num(d.workouts), Fmt.num(d.sets), Fmt.num(d.reps), Fmt.compact(d.volume)};
        float gap = 10;
        float w = (W - 2 * M - 3 * gap) / 4;
        float h = 48;
        y += 12;
        for (int i = 0; i < 4; i++) {
            float x = M + i * (w + gap);
            g.rect(x, y, x + w, y + h, 6, TILE);
            g.text(labels[i], x + 10, y + 17, 8.5f, INK2, false, Gfx.LEFT);
            g.text(values[i], x + 10, y + 37, 16, INK, true, Gfx.LEFT);
        }
        y += h;
    }

    private void muscles() {
        if (d.muscles.isEmpty()) return;
        need(30 + 15 * d.muscles.size());
        y += 26;
        g.text("Sets by muscle group", M, y, 12, INK, true, Gfx.LEFT);
        y += 6;

        int max = 1;
        float labelWidth = 0;
        for (ReportData.MuscleCount m : d.muscles) {
            max = Math.max(max, m.sets);
            labelWidth = Math.max(labelWidth, g.textWidth(m.muscle, 9.5f, false));
        }
        float barX = M + labelWidth + 12;
        float barMax = W - M - barX - 40;
        for (ReportData.MuscleCount m : d.muscles) {
            y += 15;
            g.text(m.muscle, M, y, 9.5f, INK, false, Gfx.LEFT);
            float bw = Math.max(3, barMax * m.sets / max);
            float top = y - 8;
            g.rect(barX, top, barX + bw, y, 3, SERIES);
            g.rect(barX, top, barX + Math.min(bw, 3), y, 0, SERIES);   // square at the baseline
            g.text(Fmt.num(m.sets), barX + bw + 5, y - 0.5f, 9, INK, false, Gfx.LEFT);
        }
    }

    private void exercise(ReportData.ExerciseReport e) {
        List<Session> sessions = e.sessions;
        int n = sessions.size();
        if (n == 0) return;
        Metric m = Metric.effective(d.metric, sessions);
        boolean chart = n >= 2;

        // Keep the heading, the chart and the first rows of the table together.
        need(64 + (chart ? 166 : 0) + 24 + 2 * 14);

        y += 16;
        g.line(M, y, W - M, y, RULE, 0.75f);
        y += 22;
        g.text(e.exercise.name, M, y, 13.5f, INK, true, Gfx.LEFT);
        g.text(e.exercise.muscle, W - M, y, 9.5f, INK2, false, Gfx.RIGHT);
        y += 15;
        g.text(ReportText.progressLine(sessions, m, d.unit), M, y, 9.5f, INK, false, Gfx.LEFT);
        y += 12;
        g.text(ReportText.bestsLine(sessions, d.unit), M, y, 9.5f, INK2, false, Gfx.LEFT);

        if (chart) {
            y += 20;
            g.text(m.label + " per session", M, y, 8.5f, INK2, false, Gfx.LEFT);
            y += 6;
            List<ChartRenderer.Point> points = new ArrayList<>();
            for (Session s : sessions) {
                points.add(new ChartRenderer.Point(LocalDate.parse(s.day).toEpochDay(), m.of(s)));
            }
            ChartRenderer.Style st = new ChartRenderer.Style();
            st.unit = 1f;
            st.textSize = 8.5f;
            st.series = SERIES;
            st.wholeNumbers = !m.usesWeight;
            ChartRenderer.draw(g, M, y, W - M, y + 140, points, st, m.suffix(d.unit), -1);
            y += 140;
        }

        tableHeader();
        for (Session s : sessions) {
            row(e, s);
        }
    }

    private void tableHeader() {
        y += 20;
        g.text("Date", COL_DATE, y, 8.5f, INK2, true, Gfx.LEFT);
        g.text("Top set", COL_TOP, y, 8.5f, INK2, true, Gfx.LEFT);
        g.text("Volume", COL_VOLUME_RIGHT, y, 8.5f, INK2, true, Gfx.RIGHT);
        g.text("Sets", COL_SETS, y, 8.5f, INK2, true, Gfx.LEFT);
        y += 5;
        g.line(M, y, W - M, y, RULE, 0.75f);
    }

    private void row(ReportData.ExerciseReport e, Session s) {
        List<String> lines = wrap(s.setsCompact(), W - M - COL_SETS, 9);
        float height = 14 + (lines.size() - 1) * 11;
        if (y + height > BOTTOM) {
            newPage();
            y += 12;
            g.text(e.exercise.name + " (continued)", M, y, 10, INK, true, Gfx.LEFT);
            tableHeader();
        }
        y += 14;
        g.text(Fmt.dayMedium(s.day), COL_DATE, y, 9, INK, false, Gfx.LEFT);
        g.text(ReportText.topSet(s), COL_TOP, y, 9, INK, false, Gfx.LEFT);
        g.text(s.hasWeight() ? Fmt.num(s.volume()) : "–", COL_VOLUME_RIGHT, y, 9, INK, false, Gfx.RIGHT);
        for (int i = 0; i < lines.size(); i++) {
            g.text(lines.get(i), COL_SETS, y + i * 11, 9, INK, false, Gfx.LEFT);
        }
        y += (lines.size() - 1) * 11;
    }

    /** Breaks a comma-separated list of sets into lines that fit the column. */
    private List<String> wrap(String text, float width, float size) {
        List<String> out = new ArrayList<>();
        String current = "";
        for (String part : text.split(", ")) {
            String candidate = current.isEmpty() ? part : current + ", " + part;
            if (!current.isEmpty() && g.textWidth(candidate, size, false) > width) {
                out.add(current + ",");
                current = part;
            } else {
                current = candidate;
            }
        }
        if (!current.isEmpty()) out.add(current);
        if (out.isEmpty()) out.add("");
        return out;
    }
}
