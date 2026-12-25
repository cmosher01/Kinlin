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

import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import lombok.*;
// general case is NRxNC
// TODO: special cases: exactly 1 row/col; exactly 2 rows/cols:
//   1x1 (no marks)
//   2x2
//   1x2
//   2x1
//   1xNC
//  NRx1
//   2xNC
//  NRx2

/*
Draws printers' marks in the margins.

Pages are to be trimmed on the top and left to the margins,
except for the first row and column
(where the extra will serve as visible margin).
Sp, draw horizontal trim lines at the top edge,
except for the first row;
and, draw vertical trim lines at the left edge,
except for the first column.

Pages are to be overlapped towards the top and left,
expect for the last row and column
(where the extra will serve as visible margin).
Sp, draw horizontal alignment lines at the bottom edge,
except for the last row;
and, draw vertical alignment lines at the right edge,
except for the last column.

Alignment lines account for any printed overlap.





+------------------------------+ -- top edge      trim to page
|______________________________| >- margin ______vvvvv    here
|                              | >- overlap \
|                              |            |
|                              |            |_ printable
|                              |            |  area
| ...                      ... |            |.........
|                              | >- overlap /    ^^^^^  next page down
|                              | >- margin            abuts up to here
+------------------------------+ -- bottom edge

and similarly for the orthogonal direction.



+-+------------+
|_|____________| <-trim
| |         :  |
| |            |
| |            |
| |..       .. | <-lower page abuts here
| |         :  |
| |            |
+-+------------+
 ^-trim     ^-right page abuts here




All indexes are 1-origin
*/

@RequiredArgsConstructor
class MarginMarks {
    private final float w; // page width
    private final float h; // page height
    private final float m; // margin at each edge of the page
    private final float v; // total overlap for each direction (horz and vert)
    private final int cr; // total count of rows
    private final int cc; // total count of columns



    public void draw(final PdfCanvas canvas, final int ir, final int ic) {
        if (1 < ic) {
            drawLeftEdge(canvas);
        }
        if (1 < ir) {
            drawTopEdge(canvas);
        }

        if (0 < v) {
            canvas.setLineDash(1F, 4F, 0F);
            if (ic < cc) {
                drawRowOverlap(canvas);
            }
            if (ir < cr) {
                drawColumnOverlap(canvas);
            }
            canvas.setLineDash(0F);
        }

        if (ic < cc) {
            drawCoordsTop(canvas, ir, ic);
        } else if (ir < cr) {
            drawCoordsBottom(canvas, ir, ic);
        }
    }



    private void drawLeftEdge(final PdfCanvas canvas) {
        val x = m;
        canvas.moveTo(x, 0);
        canvas.lineTo(x, h);
        canvas.stroke();
    }

    private void drawTopEdge(final PdfCanvas canvas) {
        val y = h-m;
        canvas.moveTo(0, y);
        canvas.lineTo(w, y);
        canvas.stroke();
    }

    private void drawRowOverlap(final PdfCanvas canvas) {
        val x = w-(m+v-1);
        canvas.moveTo(x, h-m);
        canvas.lineTo(x, h-(m+v));
        canvas.stroke();
        canvas.moveTo(x, m);
        canvas.lineTo(x, m+v);
        canvas.stroke();
    }

    private void drawColumnOverlap(final PdfCanvas canvas) {
        val y = m+v-1;
        canvas.moveTo(w-m, y);
        canvas.lineTo(w-(m+v), y);
        canvas.stroke();
        canvas.moveTo(m, y);
        canvas.lineTo(m+v, y);
        canvas.stroke();
    }

    private void drawCoordsTop(final PdfCanvas canvas, final int ir, final int ic) {
        canvas.beginText();
        canvas.moveText(w-m+3, h-(m+m/2));
        canvas.showText(String.format("r%d c%d", ir, ic));
        canvas.endText();
    }

    private void drawCoordsBottom(final PdfCanvas canvas, final int ir, final int ic) {
        canvas.beginText();
        canvas.moveText(m+3, m-3);
        canvas.showText(String.format("r%d c%d", ir, ic));
        canvas.endText();
    }
}
