package cy.ionescu.velrep;

import java.time.LocalDate;
import java.util.List;

/**
 * Draws a single-series line chart of one value per session over time.
 * Used on screen (ChartView) and in the PDF report, so it only talks to {@link Gfx}.
 */
public final class ChartRenderer {

    public static final class Point {
        public final long epochDay;
        public final double value;

        public Point(long epochDay, double value) {
            this.epochDay = epochDay;
            this.value = value;
        }
    }

    public static final class Style {
        public int series = 0xFF257DE0;
        public int surface = 0xFFFFFFFF;
        public int grid = 0xFFEBEBEB;
        public int text = 0xFF191919;
        public int text2 = 0xFF666666;
        /** Size of one dp (screen) or one point (PDF) in canvas units. */
        public float unit = 1f;
        /** Label size, in dp or points. */
        public float textSize = 11f;
        /** True when the values are counts (reps), so the axis never shows fractions. */
        public boolean wholeNumbers;
    }

    /** Where the points ended up, so a view can map a touch to the nearest session. */
    public static final class Layout {
        public float[] xs;
        public float[] ys;
    }

    private ChartRenderer() {
    }

    /**
     * @param valueSuffix appended to values in the end label and the readout, e.g. " kg"
     * @param selected    index of the point to highlight with a crosshair and a readout, or -1
     */
    public static Layout draw(Gfx g, float l, float t, float r, float b,
                              List<Point> points, Style st, String valueSuffix, int selected) {
        final float u = st.unit;
        final float ts = st.textSize * u;
        final int n = points.size();
        if (n == 0) {
            g.text("No data for this period", (l + r) / 2, (t + b) / 2, ts, st.text2, false, Gfx.CENTER);
            return null;
        }

        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        long x0 = Long.MAX_VALUE;
        long x1 = Long.MIN_VALUE;
        for (Point p : points) {
            min = Math.min(min, p.value);
            max = Math.max(max, p.value);
            x0 = Math.min(x0, p.epochDay);
            x1 = Math.max(x1, p.epochDay);
        }

        // Value axis: clean round ticks that enclose the data.
        double lo = min;
        double hi = max;
        if (hi - lo < 1e-9) {
            double pad = Math.max(1, Math.abs(max) * 0.1);
            lo = min - pad;
            hi = max + pad;
        }
        double step = niceStep((hi - lo) / 4);
        if (st.wholeNumbers) {
            if (step < 1) step = 1;
            else if (step == 2.5) step = 5;
        }
        double axisLo = Math.floor(lo / step + 1e-9) * step;
        double axisHi = Math.ceil(hi / step - 1e-9) * step;
        if (min >= 0 && axisLo < 0) axisLo = 0;
        if (axisHi - axisLo < step) axisHi = axisLo + step;
        int ticks = (int) Math.round((axisHi - axisLo) / step);

        String[] labels = new String[ticks + 1];
        float gutter = 0;
        for (int i = 0; i <= ticks; i++) {
            labels[i] = tickLabel(axisLo + i * step, axisHi);
            gutter = Math.max(gutter, g.textWidth(labels[i], ts, false));
        }

        final float plotL = l + gutter + 8 * u;
        final float plotR = r - 12 * u;
        final float plotT = t + ts + 14 * u;   // head-room for the end label or the readout
        final float plotB = b - ts - 10 * u;   // room for the dates
        final float hair = Math.max(1f, 0.75f * u);

        for (int i = 0; i <= ticks; i++) {
            float y = plotB - (float) (i * step / (axisHi - axisLo)) * (plotB - plotT);
            g.line(plotL, y, plotR, y, st.grid, hair);
            g.text(labels[i], plotL - 8 * u, y + ts * 0.35f, ts, st.text2, false, Gfx.RIGHT);
        }

        Layout out = new Layout();
        out.xs = new float[n];
        out.ys = new float[n];
        for (int i = 0; i < n; i++) {
            Point p = points.get(i);
            out.xs[i] = x1 == x0
                    ? (plotL + plotR) / 2
                    : plotL + (float) ((p.epochDay - x0) / (double) (x1 - x0)) * (plotR - plotL);
            out.ys[i] = plotB - (float) ((p.value - axisLo) / (axisHi - axisLo)) * (plotB - plotT);
        }

        // Time axis: first and last date, plus the midpoint when there is room.
        LocalDate d0 = LocalDate.ofEpochDay(x0);
        LocalDate d1 = LocalDate.ofEpochDay(x1);
        boolean sameYear = d0.getYear() == d1.getYear();
        String first = dateLabel(d0, sameYear);
        String last = dateLabel(d1, sameYear);
        float base = b - 2 * u;
        if (x0 == x1) {
            g.text(first, (plotL + plotR) / 2, base, ts, st.text2, false, Gfx.CENTER);
        } else {
            g.text(first, plotL, base, ts, st.text2, false, Gfx.LEFT);
            g.text(last, plotR, base, ts, st.text2, false, Gfx.RIGHT);
            String mid = dateLabel(LocalDate.ofEpochDay((x0 + x1) / 2), sameYear);
            float needed = g.textWidth(first, ts, false) + g.textWidth(last, ts, false)
                    + g.textWidth(mid, ts, false) + 48 * u;
            if (x1 - x0 >= 4 && plotR - plotL > needed) {
                g.text(mid, (plotL + plotR) / 2, base, ts, st.text2, false, Gfx.CENTER);
            }
        }

        boolean hasSelection = selected >= 0 && selected < n;
        if (hasSelection) {
            g.line(out.xs[selected], plotT, out.xs[selected], plotB, st.text2, hair);
        }

        g.polyline(out.xs, out.ys, n, st.series, 2 * u);
        boolean allMarkers = n <= 24;
        for (int i = 0; i < n; i++) {
            if (allMarkers || i == n - 1) marker(g, out.xs[i], out.ys[i], 4 * u, st);
        }

        if (hasSelection) {
            // Readout above the plot: the value leads, the date follows.
            Point p = points.get(selected);
            marker(g, out.xs[selected], out.ys[selected], 5.5f * u, st);
            String value = Fmt.num(p.value) + valueSuffix;
            String date = "   " + Fmt.dayMedium(LocalDate.ofEpochDay(p.epochDay).toString());
            float vw = g.textWidth(value, ts, true);
            float w = vw + g.textWidth(date, ts, false);
            float x = Math.max(l, Math.min(out.xs[selected] - w / 2, r - w));
            g.text(value, x, t + ts, ts, st.text, true, Gfx.LEFT);
            g.text(date, x + vw, t + ts, ts, st.text2, false, Gfx.LEFT);
        } else {
            // Direct label on the latest value only.
            float ex = out.xs[n - 1];
            float ey = out.ys[n - 1];
            String value = Fmt.num(points.get(n - 1).value) + valueSuffix;
            float baseline = ey - 10 * u;
            boolean lineComesFromAbove = n > 1 && out.ys[n - 2] < ey;
            if (lineComesFromAbove && ey + ts + 9 * u < plotB) baseline = ey + ts + 9 * u;
            if (x0 == x1) {
                g.text(value, ex, baseline, ts, st.text, true, Gfx.CENTER);
            } else {
                g.text(value, Math.min(r, ex + 10 * u), baseline, ts, st.text, true, Gfx.RIGHT);
            }
        }
        return out;
    }

    private static void marker(Gfx g, float x, float y, float radius, Style st) {
        g.circle(x, y, radius + 2 * st.unit, st.surface);
        g.circle(x, y, radius, st.series);
    }

    private static String dateLabel(LocalDate d, boolean sameYear) {
        return sameYear ? Fmt.dayShort(d) : Fmt.monthYear(d);
    }

    private static String tickLabel(double v, double axisHi) {
        if (axisHi >= 10000) return Fmt.num(v / 1000) + "K";
        return Fmt.num(v);
    }

    /** Rounds a raw step up to 1, 2, 2.5 or 5 times a power of ten. */
    static double niceStep(double raw) {
        double pow = Math.pow(10, Math.floor(Math.log10(raw)));
        double f = raw / pow;
        double nice = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
        return nice * pow;
    }
}
