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

package dev.cmosher01.genealogy.xy;

import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.*;
import dev.cmosher01.geom.*;
import dev.cmosher01.math.doubles.DoubleUtil;
import dev.cmosher01.pdf.PageSizes;
import lombok.*;

import java.util.*;

@SuppressWarnings({"OptionalUsedAsFieldOrParameterType", "WrapperTypeMayBePrimitive"})
public class PageModel {
    // todo save page settings as user prefs
    @Setter @Getter private double scale = 1F/4F;
    @Setter @Getter private float m = 36F; // margin on each edge
    // empty page denotes: one big page
    @Setter @Getter private @NonNull Optional<PageSize> optPage = Optional.of(PageSizes.getFactoryDefault());
    @Setter @Getter private float v = 12F; // overlap for each dimension
    @Setter @Getter private boolean showMarks = true;

    @Setter @Getter private boolean showPageBreaksOnScreen = true;



    // calculated values (set by refresh() method)
    @Getter private Double lArt;
    @Getter private Double tArt; // inverted Y scale (yPDF = -yJAVA)
    @Getter private Double rArt;
    @Getter private Double bArt; // inverted Y scale
    @Getter private Double wArt;
    @Getter private Double hArt;
    @Getter private PdfArray bbox;
    @Getter private PageSize paper;
    @Getter private Double wUse;
    @Getter private Double hUse;
    @Getter private Double wVis;
    @Getter private Double hVis;
    @Getter private int cc;
    @Getter private int cr;
    @Getter private Double dxBas;
    @Getter private Double dyBas; // inverted Y scale


    public void refresh(final @NonNull Rect boundsChart) {
        if (this.scale <= 0) {
            throw new IllegalArgumentException("Scale must be greater than zero.");
        }

        if (this.m < 0) {
            throw new IllegalArgumentException("Margin cannot be negative.");
        }

        if (this.v < 0) {
            throw new IllegalArgumentException("Overflow cannot be negative.");
        }

        // negate Y value to convert Java coordinates (origin at top left)
        // to PDF coordinates (origin at bottom left)
        this.lArt =  boundsChart.xMin();
        this.tArt = -boundsChart.yMin(); // inverted Y scale
        this.rArt =  boundsChart.xMax();
        this.bArt = -boundsChart.yMax(); // inverted Y scale

        if (!Double.isFinite(lArt) || !Double.isFinite(tArt) || !Double.isFinite(rArt) || !Double.isFinite(bArt) ||
            rArt <= lArt || tArt <= bArt) {
            throw new IllegalArgumentException("Invalid artwork bounding box");
        }
        this.bbox = box(lArt, tArt, rArt, bArt);

        this.wArt = rArt - lArt;
        this.hArt = tArt - bArt;

        final Double wScl = this.scale * wArt;
        final Double hScl = this.scale * hArt;

        if (wScl <= 0D || hScl <= 0D) {
            // no visible graphics
            return;
        }

        if (this.optPage.isEmpty()) {
            this.v = 0;
        }
        this.paper = this.optPage.orElse(new PageSize(
            (float)(wScl + 2F*this.m),
            (float)(hScl + 2F*this.m)));

        this.wUse = this.paper.getWidth()  - 2D*this.m;
        this.hUse = this.paper.getHeight() - 2D*this.m;

        if (wUse <= 0 || hUse <= 0) {
            throw new IllegalArgumentException("Invalid margin, too big.");
        }

        this.wVis = wUse - this.v;
        this.hVis = hUse - this.v;

        if (this.wVis <= 0 || this.hVis <= 0) {
            throw new IllegalArgumentException("Invalid overlap, too big.");
        }

        this.cc = Math.max(1, DoubleUtil.ceil((wScl-this.v) / this.wVis));
        this.cr = Math.max(1, DoubleUtil.ceil((hScl-this.v) / this.hVis));

        final Double dxCtr = (this.cc*this.wVis + this.v - wScl) / 2D;
        final Double dyCtr = (this.cr*this.hVis + this.v - hScl) / 2D;

        this.dxBas = this.m + dxCtr - this.scale*lArt;
        this.dyBas = this.m + dyCtr - this.scale*bArt; // inverted Y scale
    }

    private static @NonNull PdfArray box(final @NonNull Double l, final @NonNull Double t, final @NonNull Double r, final @NonNull Double b) {
        val box = new PdfArray();
        box.add(new PdfNumber(l));
        box.add(new PdfNumber(t));
        box.add(new PdfNumber(r));
        box.add(new PdfNumber(b));
        return box;
    }
}
