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

package dev.cmosher01.genealogy.xy.genealogy;

import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.xobject.PdfFormXObject;
import dev.cmosher01.genealogy.xy.DocumentModel;
import dev.cmosher01.geom.*;
import dev.cmosher01.pdf.*;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Path;
import java.util.*;

@Slf4j
@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public class IoPdf {
    public static void export(final @NonNull DocumentModel model, final @NonNull PageSize paper, final float scale, final float margin, final float overlap, final @NonNull FontPalette palette, final @NonNull Path path) throws IOException {
        val bnd = model.bounds();

        val bbox = new PdfArray();
        bbox.add(new PdfNumber(bnd.getMinX()));
        bbox.add(new PdfNumber(-bnd.getMinY()));
        bbox.add(new PdfNumber(bnd.getMaxX()));
        bbox.add(new PdfNumber(-bnd.getMaxY()));
        log.info("pdf bbox: l:{} t:{} r:{} b:{}", bnd.getMinX(), -bnd.getMinY(), bnd.getMaxX(), -bnd.getMaxY());

        val stream = new PdfStream();
        stream.put(PdfName.Type, PdfName.XObject);
        stream.put(PdfName.FormType, new PdfNumber(1));
        stream.put(PdfName.BBox, bbox);

        val form = new PdfFormXObject(stream);
        form.getResources();

        val doc = new PdfDocument(new PdfWriter(path.toFile()));
        val pc = new PdfCanvas(form, doc);
        {
            pc.saveState();
            drawFamis(model.model().famis(), pc);
            pc.restoreState();

            pc.saveState();
            drawIndis(model.model().indis(), palette, pc);
            pc.restoreState();

            pc.release();
        }

        val pag = new Tiler(doc, palette.getMeta(), scale, margin, overlap, paper, palette.getPp());
        pag.paginate(form);

        doc.close();
    }


    private static void drawFamis(final @NonNull List<@NonNull Fami> famis, final @NonNull PdfCanvas pc) {
        pc.setStrokeColor(ColorConstants.BLACK);
        pc.setLineWidth(1.0F);
        for (val fami : famis) {
            drawFami(fami, pc);
        }
    }

    private static void drawFami(final @NonNull Fami fami, final @NonNull PdfCanvas pc) {
        drawBars(fami.getBarParents(), pc);
        drawLine(fami.getDescentBarParent(), pc);
        drawLine(fami.getDescentBarChilds(), pc);
        drawLine(fami.getDescentBarMiddle(), pc);
        drawLine(fami.getBarChildren(), pc);
        for (val bar : fami.getRBarChild()) {
            drawLine(Optional.of(bar), pc);
        }
    }

    private static void drawBars(final @NonNull Optional<Bars> bars, final @NonNull PdfCanvas pc) {
        if (bars.isPresent()) {
            val b = bars.get();
            drawBar(b.one(true), pc);
            drawBar(b.one(false), pc);
        }
    }

    private static void drawBar(final @NonNull Line line, final @NonNull PdfCanvas pc) {
        val a = line.a();
        pc.moveTo(a.x().u(), -a.y().u());
        val b = line.b();
        pc.lineTo(b.x().u(), -b.y().u());
        pc.stroke();
    }

    private static void drawLine(final @NonNull Optional<OrthogonalLine> line, final @NonNull PdfCanvas pc) {
        if (line.isPresent()) {
            val l = line.get();
            final double p = l.pos().u();
            final double a = l.a().u();
            final double b = l.b().u();

            if (l.or() == OrthogonalLine.Orient.H) {
                pc.moveTo(a, -p);
                pc.lineTo(b, -p);
            } else {
                pc.moveTo(p, -a);
                pc.lineTo(p, -b);
            }

            pc.stroke();
        }
    }


    private static void drawIndis(final @NonNull List<@NonNull Indi> indis, final @NonNull FontPalette palette, final @NonNull PdfCanvas pc) {
        for (val indi : indis) {
            drawIndi(indi, palette, pc);
        }
    }

    private static void drawIndi(final @NonNull Indi indi, final @NonNull FontPalette palette, final @NonNull PdfCanvas pc) {
        pc.saveState();
        pc.setFillColor(ColorConstants.LIGHT_GRAY);
        drawIndiBackground(indi, pc);
        pc.setFillColor(ColorConstants.BLACK);
        drawIndiText(indi, palette, pc);
        pc.restoreState();
    }

    private static void drawIndiBackground(@NonNull Indi indi, @NonNull PdfCanvas pc) {
        val b = indi.bounds();
        val w = b.xMax() - b.xMin();
        val h = b.yMax() - b.yMin();
        pc.rectangle(b.xMin(), -(b.yMin() + h), w, h);
        pc.fill();
    }

    private static void drawIndiText(final @NonNull Indi indi, final @NonNull FontPalette palette, @NonNull PdfCanvas pc) {
        val text = indi.plaque().simpleName();
        val font = palette.getPlain();
        final float sz = palette.getLarge();

        final float w = font.getWidth(text, sz);
        final float h = font.getAscent(text, sz) + font.getDescent(text, sz);

        final double x = indi.point().x().u();
        final double y = -indi.point().y().u();

        pc.beginText()
            .setFontAndSize(font, sz)
            .moveText(x - (w / 2f), y - (h / 2f))
            .showText(text)
            .endText();

        log.info("pdf ind: x:{} y:{} n:{}", x - (w / 2f), y - (h / 2f), text);
    }
}
