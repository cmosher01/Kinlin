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

import com.itextpdf.io.font.*;
import com.itextpdf.kernel.font.*;
import lombok.*;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;
import java.nio.file.Path;

import static dev.cmosher01.genealogy.xy.FontPalette.PLAQUE_MAX;

@Slf4j
public class Fonts {
    @Deprecated
    private Fonts() {
        throw new UnsupportedOperationException();
    }

    @SneakyThrows
    public static @NonNull PdfFont getFontOrDefault(final @NonNull Path path) {
        try {
            return getFontRes(path);
        } catch (final Exception ignore) {
            return PdfFontFactory.createFont();
        }
    }

    private static @NonNull PdfFont getFontRes(final @NonNull Path path) throws IOException {
        val f = dev.cmosher01.font.Fonts.loadRawBytes(path);
        val fp = FontProgramFactory.createFont(f);
        return PdfFontFactory.createFont(fp);
    }

    @SneakyThrows
    public static @NonNull PdfFont createFont(final @NonNull String nameStandard) {
        return PdfFontFactory.createFont(nameStandard);
    }

    public static double maxWidth(final @NonNull PdfFont boldFont, final float fontSize) {
        return boldFont.getWidth(PLAQUE_MAX, fontSize);
    }
}
