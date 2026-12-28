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
import dev.cmosher01.math.doubles.DoubleUtil;
import lombok.*;

import java.util.Objects;

import static dev.cmosher01.math.doubles.DoubleUtil.clearAtInt;

@RequiredArgsConstructor
public class Tiler {
    private static final double TILT = 0d;
    private static final double SLANT = 0d;

    private final @NonNull PdfDocument doc;
    private final @NonNull PdfFont font;
    private final double scale;
    private final float m; // margin on each edge
    private final float v; // overlap for each dimension
    private final @NonNull PageSize dimPage;
    private final float pp; // font size for page numbers (row/col)



    public void paginate(final @NonNull PdfFormXObject form) {
        if (this.scale <= 0) {
            throw new IllegalArgumentException("Scale must be greater than zero.");
        }

        val bbox = form.getBBox();

        if (Objects.isNull(bbox) || bbox.size() != 4) {
            throw new IllegalArgumentException("Artwork must have a four-coordinate BBox");
        }

        val lArt = bbox.getAsNumber(0).doubleValue();
        val tArt = bbox.getAsNumber(1).doubleValue();
        val rArt = bbox.getAsNumber(2).doubleValue();
        val bArt = bbox.getAsNumber(3).doubleValue();

        if (!Double.isFinite(lArt) || !Double.isFinite(tArt) || !Double.isFinite(rArt) || !Double.isFinite(bArt) ||
            rArt <= lArt || bArt >= tArt) {
            throw new IllegalArgumentException("Invalid artwork bounding box");
        }

        val wScl = this.scale * (rArt - lArt);
        val hScl = this.scale * (tArt - bArt);

        if (wScl <= 0D || hScl <= 0D) {
            // no visible graphics
            return;
        }

        val wUse = this.dimPage.getWidth() - 2D*this.m;
        val hUse = this.dimPage.getHeight() - 2D*this.m;

        if (wUse <= 0 || hUse <= 0) {
            throw new IllegalArgumentException("Invalid margin");
        }

        if (this.v < 0 || Math.min(wUse, hUse) <= this.v) {
            throw new IllegalArgumentException("Invalid overlap");
        }

        val wVis = wUse - this.v;
        val hVis = hUse - this.v;

        val nc = Math.max(1, DoubleUtil.ceil((wScl-this.v) / wVis));
        val nr = Math.max(1, DoubleUtil.ceil((hScl-this.v) / hVis));

        val dxCtr = (wVis*(nc-1) + wUse - wScl) / 2D;
        val dyCtr = (hVis*(nr-1) + hUse - hScl) / 2D;

        val dxBas = this.m + dxCtr - this.scale*lArt;
        val dyBas = this.m + dyCtr - this.scale*bArt;





        if (1000D <= (double)nr*(double)nc) {
            System.err.printf("Trying to generate %d (1000+) pages. Aborting", nr*nc);
            // todo warn user? prevent? print subset?
            return;
        }

        val marks = new MarginMarks(this.dimPage.getWidth(), this.dimPage.getHeight(), m, v, nr, nc);

        for (var ir = nr-1; 0 <= ir; --ir) {
            val dy = dyBas - ir*hVis;
            for (var ic = 0; ic < nc; ++ic) {
                val dx = dxBas - ic*wVis;
                addTile(form, wUse, hUse, dx, dy, marks, nr-ir, ic+1);
            }
        }
    }



    private void addTile(final @NonNull PdfFormXObject form, final double wUse, final double hUse, final double dx, final double dy, final @NonNull MarginMarks marks, final int r, final int c) {
        val pc = new PdfCanvas(this.doc.addNewPage(this.dimPage));

        pc.saveState();
        {
            pc.rectangle(this.m, this.m, wUse, hUse);
            pc.clip();
            pc.endPath();

            pc.concatMatrix(this.scale, TILT, SLANT, this.scale, dx, dy);
            pc.addXObject(form);
        }
        pc.restoreState();

        pc.saveState();
        {
            pc.setStrokeColor(ColorConstants.LIGHT_GRAY);
            pc.setLineWidth(0.25F);
            pc.setFontAndSize(font, pp);
            pc.setFillColor(ColorConstants.LIGHT_GRAY);
            marks.draw(pc, r, c);
        }
        pc.restoreState();

        pc.release();
    }
}
