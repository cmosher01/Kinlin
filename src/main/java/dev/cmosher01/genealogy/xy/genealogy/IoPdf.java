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

import com.itextpdf.kernel.colors.*;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.geom.Rectangle;
import com.itextpdf.kernel.pdf.*;
import com.itextpdf.kernel.pdf.canvas.PdfCanvas;
import com.itextpdf.kernel.pdf.xobject.PdfFormXObject;
import com.itextpdf.layout.Canvas;
import com.itextpdf.layout.element.*;
import com.itextpdf.layout.layout.*;
import com.itextpdf.layout.properties.*;
import com.itextpdf.layout.renderer.ParagraphRenderer;
import com.itextpdf.layout.splitting.DefaultSplitCharacters;
import dev.cmosher01.genealogy.xy.DocumentModel;
import dev.cmosher01.geom.*;
import dev.cmosher01.pdf.*;
import lombok.*;

import java.awt.geom.Rectangle2D;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;

@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public class IoPdf {
    // todo why do we need these fudge factors, and are they correct with other fonts/sizes
    private static final double DY_FUDGE = 1.4D;
    private static final double H_FUDGE = 1.2D;

    private static final float LINE_WIDTH = 0.25F;
    private static final Color COLOR_BG = ColorConstants.WHITE;
    private static final Color COLOR_TEXT = ColorConstants.BLACK;
    private static final Color COLOR_LINE = ColorConstants.BLACK;

    public static void export(
        final @NonNull DocumentModel model,
        final @NonNull PageSize paper,
        final float scale,
        final float margin,
        final float overlap,
        final @NonNull FontPalette palette,
        final @NonNull Path path)
    throws IOException {
        val form = new PdfFormXObject(buildStream(model.bounds()));
        form.getResources();
        val doc = new PdfDocument(new PdfWriter(path.toFile()));

        drawChart(model.model(), palette, form, doc);
        new Tiler(doc, palette.getMeta(), scale, margin, overlap, paper, palette.getPp()).paginate(form);

        doc.close();
    }



    private static void drawChart(final @NonNull ChartModel model, final @NonNull FontPalette palette, final @NonNull PdfFormXObject form, final @NonNull PdfDocument doc) {
        val pc = new PdfCanvas(form, doc);

        pc.saveState();
        drawFamis(model.famis(), pc);
        pc.restoreState();

        pc.saveState();
        drawIndis(model.indis(), palette, pc);
        pc.restoreState();

        pc.release();
    }

    private static @NonNull PdfStream buildStream(final @NonNull Rectangle2D bnd) {
        val stream = new PdfStream();
        stream.put(PdfName.Type, PdfName.XObject);
        stream.put(PdfName.FormType, new PdfNumber(1));
        stream.put(PdfName.BBox, bbox(bnd));
        return stream;
    }


    private static @NonNull PdfArray bbox(final @NonNull Rectangle2D bnd) {
        val bbox = new PdfArray();
        bbox.add(new PdfNumber(bnd.getMinX()));
        bbox.add(new PdfNumber(-bnd.getMinY()));
        bbox.add(new PdfNumber(bnd.getMaxX()));
        bbox.add(new PdfNumber(-bnd.getMaxY()));
        return bbox;
    }





    private static void drawFamis(final @NonNull List<@NonNull Fami> famis, final @NonNull PdfCanvas pc) {
        pc.setStrokeColor(COLOR_LINE);
        pc.setLineWidth(LINE_WIDTH);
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
        pc.setFillColor(COLOR_BG);
        drawIndiBackground(indi, pc);
        pc.setFillColor(COLOR_TEXT);
        drawIndiText(indi, palette, pc);
        pc.restoreState();
    }

    private static void drawIndiBackground(final @NonNull Indi indi, final @NonNull PdfCanvas pc) {
        val b = indi.bounds();
        val w = b.xMax() - b.xMin();
        val h = b.yMax() - b.yMin();
        pc.rectangle(b.xMin(), -(b.yMin() + h), w, h);
        pc.fill();
    }

    private static void drawIndiText(final @NonNull Indi indi, final @NonNull FontPalette palette, final @NonNull PdfCanvas pc) {
        val p = buildParagraph(indi.plaque(), palette);
        val size = measureParagraph(p, palette.maxWidth());
        val area = calcTextBounds(indi, size);
        try (val canvas = new Canvas(pc, area)) {
            canvas.add(p);
        }
    }

    private static @NonNull Paragraph buildParagraph(final @NonNull Plaque plaque, final @NonNull FontPalette palette) {
        val p = new Paragraph();
        p.setTextAlignment(TextAlignment.CENTER);
        p.setMargin(0);
        p.setProperty(Property.TEXT_RISE, 0F);
        p.setProperty(Property.SPLIT_CHARACTERS, new DefaultSplitCharacters());
        p.setFontKerning(FontKerning.YES);
        p.setMultipliedLeading(0.88F);

        val fontRegular = palette.getPlain();
        val fontBold = palette.getBold();
        val fsLarge = palette.getLarge();
        val fsSmall = palette.getSmall();

        val name = plaque.getName();
        final var tokens = name.tokenized();
        for (final var token : tokens) {
            switch (token) {
                case NULL ->
                    {}
                case SPACE ->
                    p.add(new Text(" ")
                        .setFont(fontRegular).setFontSize(fsLarge));
                case UNKNOWN ->
                    p.add(new Text("?")
                        .setFont(fontRegular).setFontSize(fsLarge));
                case GIVEN0 ->
                    p.add(new Text(name.given0())
                        .setFont(fontBold).setFontSize(fsLarge));
                case SUR ->
                    p.add(new Text(name.sur())
                        .setFont(fontRegular).setFontSize(fsLarge));
                case GIVEN1 ->
                    p.add(new Text(name.given1())
                        .setFont(fontRegular).setFontSize(fsLarge));
            }
        }
        val dates = plaque.getLifespan();
        if (!dates.isBlank()) {
            p.add(new Text("\n"+dates).setFont(fontRegular).setFontSize(fsSmall));
        }
        val tagLine = plaque.getPlace();
        if (!tagLine.isBlank()) {
            p.add(new Text("\n"+tagLine).setFont(fontRegular).setFontSize(fsSmall));
        }

        return p;
    }

    private static @NonNull RectDim measureParagraph(final @NonNull Paragraph p, final @NonNull Dim maxWidth) {
        val renderer = (ParagraphRenderer)p.createRendererSubTree().setParent(new ParagraphRenderer(p));

        val ctx = new LayoutContext(new LayoutArea(1, new Rectangle(0, 0, (float) maxWidth.n().doubleValue(), 1e6F)));
        val height = (double)renderer.layout(ctx).getOccupiedArea().getBBox().getHeight();

        double width = 0D;
        for (val line : renderer.getLines()) {
            width = Math.max(width, line.getOccupiedArea().getBBox().getWidth());
        }

        return new RectDim(new Dim(width), new Dim(height));
    }

    private static @NonNull Rectangle calcTextBounds(final @NonNull Indi indi, final @NonNull RectDim size) {
        return new Rectangle(
            (float) (+indi.point().x().u() - size.w().n()/2D),
            (float) (-indi.point().y().u() - size.h().n()/2D*DY_FUDGE),
            (float) (size.w().n().doubleValue()),
            (float) (size.h().n()*H_FUDGE));
    }
}
