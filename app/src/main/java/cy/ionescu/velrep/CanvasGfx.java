package cy.ionescu.velrep;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Typeface;

/** {@link Gfx} on top of an Android Canvas (a view's canvas or a PDF page's canvas). */
final class CanvasGfx implements Gfx {
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private Canvas canvas;

    CanvasGfx() {
    }

    CanvasGfx(Canvas canvas) {
        this.canvas = canvas;
    }

    void setCanvas(Canvas canvas) {
        this.canvas = canvas;
    }

    private void stroke(int color, float width) {
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setStrokeJoin(Paint.Join.ROUND);
        paint.setStrokeWidth(width);
        paint.setColor(color);
    }

    private void fill(int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
    }

    private void font(float size, boolean bold) {
        paint.setTypeface(bold ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        paint.setTextSize(size);
    }

    @Override
    public void line(float x1, float y1, float x2, float y2, int color, float width) {
        stroke(color, width);
        canvas.drawLine(x1, y1, x2, y2, paint);
    }

    @Override
    public void polyline(float[] xs, float[] ys, int count, int color, float width) {
        if (count < 2) return;
        stroke(color, width);
        path.rewind();
        path.moveTo(xs[0], ys[0]);
        for (int i = 1; i < count; i++) {
            path.lineTo(xs[i], ys[i]);
        }
        canvas.drawPath(path, paint);
    }

    @Override
    public void circle(float cx, float cy, float radius, int color) {
        fill(color);
        canvas.drawCircle(cx, cy, radius, paint);
    }

    @Override
    public void rect(float left, float top, float right, float bottom, float radius, int color) {
        fill(color);
        if (radius > 0) {
            canvas.drawRoundRect(left, top, right, bottom, radius, radius, paint);
        } else {
            canvas.drawRect(left, top, right, bottom, paint);
        }
    }

    @Override
    public void text(String s, float x, float baseline, float size, int color, boolean bold, int align) {
        fill(color);
        font(size, bold);
        paint.setTextAlign(align == CENTER ? Paint.Align.CENTER
                : align == RIGHT ? Paint.Align.RIGHT : Paint.Align.LEFT);
        canvas.drawText(s, x, baseline, paint);
    }

    @Override
    public float textWidth(String s, float size, boolean bold) {
        font(size, bold);
        return paint.measureText(s);
    }
}
