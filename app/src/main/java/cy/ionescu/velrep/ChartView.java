package cy.ionescu.velrep;

import android.content.Context;
import android.graphics.Canvas;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/** The progress chart on the Reports tab. Touch or drag across it to read a session's value. */
public final class ChartView extends View {
    private final ChartRenderer.Style style = new ChartRenderer.Style();
    private final CanvasGfx gfx = new CanvasGfx();
    private List<ChartRenderer.Point> points = new ArrayList<>();
    private String suffix = "";
    private int selected = -1;
    private ChartRenderer.Layout layout;

    public ChartView(Context context, AttributeSet attrs) {
        super(context, attrs);
        style.unit = getResources().getDisplayMetrics().density;
        style.textSize = 12f;
        style.series = context.getColor(R.color.data);
        style.surface = context.getColor(R.color.bg);
        style.grid = context.getColor(R.color.grid);
        style.text = context.getColor(R.color.text);
        style.text2 = context.getColor(R.color.text2);
    }

    /** @param wholeNumbers true when the values are rep counts rather than weights */
    public void setData(List<ChartRenderer.Point> points, String valueSuffix, boolean wholeNumbers) {
        this.points = points;
        this.suffix = valueSuffix;
        this.style.wholeNumbers = wholeNumbers;
        this.selected = -1;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        gfx.setCanvas(canvas);
        layout = ChartRenderer.draw(gfx,
                getPaddingLeft(), getPaddingTop(),
                getWidth() - getPaddingRight(), getHeight() - getPaddingBottom(),
                points, style, suffix, selected);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (layout == null || layout.xs == null || layout.xs.length == 0) {
            return super.onTouchEvent(event);
        }
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_MOVE) {
            // The finger only has to be closest to a session horizontally, not on the dot.
            int nearest = 0;
            float best = Float.MAX_VALUE;
            for (int i = 0; i < layout.xs.length; i++) {
                float distance = Math.abs(layout.xs[i] - event.getX());
                if (distance < best) {
                    best = distance;
                    nearest = i;
                }
            }
            if (nearest != selected) {
                selected = nearest;
                invalidate();
            }
            return true;
        }
        return action == MotionEvent.ACTION_UP || super.onTouchEvent(event);
    }
}
