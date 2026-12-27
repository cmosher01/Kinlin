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

import static dev.cmosher01.math.doubles.DoubleUtil.clearAtInt;

@RequiredArgsConstructor
public class Tiler {
    private static final double TILT = 0d;
    private static final double SLANT = 0d;

    private final PdfDocument doc;
    private final PdfFont font;
    private final double scale;
    private final float m; // margin on each edge
    private final float v; // overlap for each dimension
    private final PageSize dimPage;
    private final float pp; // font size for page numbers (row/col)

    public void paginate(final PdfFormXObject form) {
        if (this.scale <= 0) {
            throw new IllegalArgumentException("Scale must be greater than zero.");
        }

        val bbox = form.getBBox();

        if (bbox == null || bbox.size() != 4) {
            throw new IllegalArgumentException("Artwork must have a four-coordinate BBox");
        }

        val lArt = bbox.getAsNumber(0).doubleValue();
        val tArt = bbox.getAsNumber(1).doubleValue();
        val rArt = bbox.getAsNumber(2).doubleValue();
        val bArt = bbox.getAsNumber(3).doubleValue();

        if (!Double.isFinite(lArt) || !Double.isFinite(tArt)
            || !Double.isFinite(rArt) || !Double.isFinite(bArt)
            || rArt <= lArt || bArt >= tArt) {
            throw new IllegalArgumentException("Invalid artwork bounding box");
        }

        val wArt = rArt - lArt;
        val hArt = tArt - bArt;

        if (wArt <= 0D || hArt <= 0D) {
            return;
        }

        val wUsePage = this.dimPage.getWidth() - 2D*this.m;
        val hUsePage = this.dimPage.getHeight() - 2D*this.m;

        if (wUsePage <= 0 || hUsePage <= 0) {
            throw new IllegalArgumentException("Invalid margin");
        }

        if (this.v < 0 || Math.min(wUsePage, hUsePage) <= this.v) {
            throw new IllegalArgumentException("Invalid overlap");
        }

        val wScaled = this.scale * wArt;
        val hScaled = this.scale * hArt;

        val dx = wUsePage-this.v;
        val dy = hUsePage-this.v;

        val nc = DoubleUtil.ceil((wScaled-this.v) / dx);
        val nr = DoubleUtil.ceil((hScaled-this.v) / dy);

        double dxCtr = (dx*(nc-1) + wUsePage - wScaled) / 2D;
        double dyCtr = (dy*(nr-1) + hUsePage - hScaled) / 2D;

        System.out.printf("wPage: %.1f, hPage: %.1f, m: %.1f, v: %.1f\n", this.dimPage.getWidth(), this.dimPage.getHeight(), this.m, this.v);
        System.out.printf("l: %.1f, r: %.1f, t: %.1f, b: %.1f, w: %.1f, h: %.1f\n", lArt, rArt, tArt, bArt, wArt, hArt);
        System.out.printf("wUse: %.1f, hUse: %.1f\n", wUsePage, hUsePage);
        System.out.printf("nc: %d, nr: %d\n", nc, nr);
        System.out.printf("nc*dx+v-w: %.1f, nr*dy+v-h: %.1f\n", (nc*dx+this.v-wArt), (nr*dy+this.v-hArt));
        System.out.printf("dx: %.1f, dy: %.1f\n", dx, dy);
        System.out.printf("dxCtr: %.1f, dyCtr: %.1f\n", dxCtr, dyCtr);
        System.out.println();





        val marks = new MarginMarks(dimPage.getWidth(), dimPage.getHeight(), m, v, nr, nc);



        var p = 0;

        for (var ir = nr-1; 0 <= ir; --ir) {
            final double yXlate = this.m + dyCtr - (scale*bArt + ir*dy);

            for (var ic = 0; ic < nc; ++ic) {
                final double xXlate = this.m + dxCtr - (scale*lArt + ic*dx);
                System.out.printf("p: %03d, c: %02d, r: %02d, x: %7.1f, y: %7.1f\n", p, ic, ir, xXlate, yXlate);

                p++;

                val pc = new PdfCanvas(this.doc.addNewPage(this.dimPage));

                pc.saveState();
                {
                    pc.rectangle(this.m, this.m, wUsePage, hUsePage);
                    pc.clip();
                    pc.endPath();

                    pc.concatMatrix(this.scale, TILT, SLANT, this.scale, xXlate, yXlate);
                    pc.addXObject(form);
                }
                pc.restoreState();

                pc.saveState();
                {
                    pc.setStrokeColor(ColorConstants.LIGHT_GRAY);
                    pc.setLineWidth(0.25F);
                    pc.setFontAndSize(font, pp);
                    pc.setFillColor(ColorConstants.DARK_GRAY);
                    marks.draw(pc, nr-ir, ic+1);
                }
                pc.restoreState();

                pc.release();
            }
        }
    }
}
