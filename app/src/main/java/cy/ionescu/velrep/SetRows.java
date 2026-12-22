package cy.ionescu.velrep;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Fills a container with "85 kg × [8][7][6][6]" lines for a list of sets. */
final class SetRows {
    private static final int[] BOXES = {R.id.rep1, R.id.rep2, R.id.rep3, R.id.rep4, R.id.rep5, R.id.rep6};

    private SetRows() {
    }

    /** @param rowLayout R.layout.item_weight_row, or its outlined "ghost" variant for a past session */
    static void fill(LayoutInflater inflater, LinearLayout container, List<SetEntry> sets, String unit, int rowLayout) {
        container.removeAllViews();
        for (Present.Row r : Present.rows(sets, unit)) {
            View row = inflater.inflate(rowLayout, container, false);
            ((TextView) row.findViewById(R.id.row_weight)).setText(r.weight);
            ((TextView) row.findViewById(R.id.row_times)).setText(r.weight.isEmpty() ? "" : "\u00d7");
            for (int i = 0; i < BOXES.length; i++) {
                TextView box = row.findViewById(BOXES[i]);
                if (i < r.reps.length) {
                    box.setText(String.valueOf(r.reps[i]));
                    box.setVisibility(View.VISIBLE);
                } else {
                    box.setVisibility(View.INVISIBLE);
                }
            }
            container.addView(row);
        }
    }
}
