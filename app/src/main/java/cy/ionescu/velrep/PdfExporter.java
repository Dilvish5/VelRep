package cy.ionescu.velrep;

import android.graphics.pdf.PdfDocument;

import java.io.IOException;
import java.io.OutputStream;

/** Writes a report as a PDF using the platform's PdfDocument (no extra libraries). */
final class PdfExporter {

    private PdfExporter() {
    }

    static void write(ReportData data, OutputStream out) throws IOException {
        final PdfDocument doc = new PdfDocument();
        try {
            final PdfDocument.Page[] current = new PdfDocument.Page[1];
            final int[] number = {0};
            ReportPdf.render(data, () -> {
                if (current[0] != null) doc.finishPage(current[0]);
                number[0]++;
                PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(
                        (int) ReportPdf.W, (int) ReportPdf.H, number[0]).create();
                current[0] = doc.startPage(info);
                return new CanvasGfx(current[0].getCanvas());
            });
            if (current[0] != null) doc.finishPage(current[0]);
            doc.writeTo(out);
        } finally {
            doc.close();
        }
    }
}
