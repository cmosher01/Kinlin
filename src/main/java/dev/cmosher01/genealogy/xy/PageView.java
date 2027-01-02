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

import lombok.*;

import java.awt.*;
import java.awt.geom.Line2D;

import static dev.cmosher01.genealogy.xy.Solarized.*;

@RequiredArgsConstructor
public class PageView {
    private static final @NonNull Color COLOR = YELLOW;
    private static final @NonNull Stroke STROKE = Swings.simpleStroke();

    private final @NonNull PageModel model;

    public void paint(final @NonNull Graphics2D g) {
        if (!this.model.isShowPageBreaksOnScreen()) {
            return;
        }

        if (this.model.getOptPage().isEmpty()) {
            // no page size -> one big page -> no page breaks to show
            return;
        }



        g.setStroke(STROKE);
        g.setColor(COLOR);



        /*
        Scale for printing shrinks or expands the drawing.
        To handle this here, we do the opposite: instead
        of shrinking or expanding the drawing, we expand
        or shrink the page size accordingly.
        That is, shrinking the drawing is equivalent to
        expanding the page size by the same proportion,
        and vice versa.
         */
        val k = this.model.getScale();
        val v = this.model.getV()/k;



        // columns: x values of vertical page breaks
        val wVis = this.model.getWVis()/k;
        val lArt = this.model.getLArt();
        val wArt = this.model.getWArt();
        val cc = this.model.getCc();

        val x0 = lArt - ((cc*wVis+v)-wArt)/2D;
        val xn = x0 + cc*wVis+v;



        // rows: y values of horizontal page breaks
        val hVis = this.model.getHVis()/k;
        val tArt = -this.model.getTArt(); // NOTE: y coordinate is inverted
        val hArt = this.model.getHArt();
        val cr = this.model.getCr();

        val y0 = tArt - ((cr*hVis+v)-hArt)/2D;
        val yn = y0 + cr*hVis+v;



        var x = x0;
        for (var ic = 0; ic < cc; ++ic) {
            g.draw(new Line2D.Double(x, y0, x, yn));
            x += wVis;
        }
        x += v;
        g.draw(new Line2D.Double(x, y0, x, yn));

        var y = y0;
        for (var ir = 0; ir < cr; ++ir) {
            g.draw(new Line2D.Double(x0, y, xn, y));
            y += hVis;
        }
        y += v;
        g.draw(new Line2D.Double(x0, y, xn, y));
    }
}
