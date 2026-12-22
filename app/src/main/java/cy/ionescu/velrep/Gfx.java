package cy.ionescu.velrep;

/**
 * The few drawing operations the chart and the PDF layout need.
 * On the device this is backed by an android.graphics.Canvas (see CanvasGfx); keeping the layout code
 * behind this interface means it has no Android dependencies and can be rendered and tested on a desktop JVM.
 * Colours are ARGB ints, text is positioned by its baseline.
 */
public interface Gfx {
    int LEFT = 0;
    int CENTER = 1;
    int RIGHT = 2;

    void line(float x1, float y1, float x2, float y2, int color, float width);

    void polyline(float[] xs, float[] ys, int count, int color, float width);

    void circle(float cx, float cy, float radius, int color);

    /** Filled rectangle; radius 0 for square corners. */
    void rect(float left, float top, float right, float bottom, float radius, int color);

    void text(String s, float x, float baseline, float size, int color, boolean bold, int align);

    float textWidth(String s, float size, boolean bold);
}
