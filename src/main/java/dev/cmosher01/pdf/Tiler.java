/*
 *     Copyright 2026, Christopher Alan Mosher, New York, New York, USA, <cmosher01@gmail.com>.
 *
 *     This program is free software: you can redistribute it and/or modify
 *     it under the terms of the GNU General Public License as published by
 *     the Free Software Foundation, either version 3 of the License, or
 *     (at your option) any later version.
 *
 *     This program is distributed in the hope that it will be useful,
 *     but WITHOUT ANY WARRANTY; without even the implied warranty of
 *     MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *     GNU General Public License for more details.
 *
 *     You should have received a copy of the GNU General Public License
 *     along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package dev.cmosher01.pdf;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.font.PdfFont;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.xobject.PdfFormXObject;
import dev.cmosher01.genealogy.xy.PageModel;
import dev.cmosher01.math.doubles.DoubleUtil;
import lombok.*;

import java.util.*;

import static dev.cmosher01.math.doubles.DoubleUtil.clearAtInt;

@RequiredArgsConstructor
public class Tiler {
    private static final double NO_TILT = 0D;
    private static final double NO_SLANT = 0D;

    private final @NonNull PdfDocument doc;
    private final @NonNull PageModel modelPage;
    private final @NonNull PdfFont font;
    private final float pp; // font size for page numbers (row/col)



    public void paginate(final @NonNull PdfFormXObject form) {
        val nr = this.modelPage.getCr();
        val nc = this.modelPage.getCc();
        val paper = this.modelPage.getPaper();
        val dxBas = this.modelPage.getDxBas();
        val dyBas = this.modelPage.getDyBas();
        val wVis = this.modelPage.getWVis();
        val hVis = this.modelPage.getHVis();


        if (1000D <= (double)nr*(double)nc) {
            System.err.printf("Trying to generate %d (1000+) pages. Aborting", nr*nc);
            // todo warn user? prevent? print subset?
            return;
        }

        val marks = new MarginMarks(paper.getWidth(), paper.getHeight(), this.modelPage.getM(), this.modelPage.getV(), nr, nc);

        for (var ir = nr-1; 0 <= ir; --ir) {
            val dy = dyBas - ir*hVis;
            for (var ic = 0; ic < nc; ++ic) {
                val dx = dxBas - ic*wVis;
                addTile(form, dx, dy, marks, nr-ir, ic+1);
            }
        }
    }



    private void addTile(final @NonNull PdfFormXObject form, final double dx, final double dy, final @NonNull MarginMarks marks, final int r, final int c) {
        val pc = new PdfCanvas(this.doc.addNewPage(this.modelPage.getPaper()));

        pc.saveState();
        {
            pc.rectangle(this.modelPage.getM(), this.modelPage.getM(), this.modelPage.getWUse(), this.modelPage.getHUse());
            pc.clip();
            pc.endPath();

            final double scale = this.modelPage.getScale();
            pc.concatMatrix(
                scale,    NO_TILT,  /* 0 */
                NO_SLANT, scale,    /* 0 */
                dx,       dy);      /* 1 */
            pc.addXObject(form);
        }
        pc.restoreState();

        if (this.modelPage.isShowMarks()) {
            pc.saveState();
            {
                pc.setStrokeColor(ColorConstants.LIGHT_GRAY);
                pc.setLineWidth(0.25F);
                pc.setFontAndSize(this.font, this.pp);
                pc.setFillColor(ColorConstants.LIGHT_GRAY);
                marks.draw(pc, r, c);
            }
            pc.restoreState();
        }

        pc.release();
    }
}
