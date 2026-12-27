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

import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.font.*;
import dev.cmosher01.geom.Dim;
import lombok.*;

import java.nio.file.Path;

public class FontPalette {
    // todo allow user to choose font
    private static final @NonNull Path FILENAME_PLAIN = Path.of("NotoSans-Regular.ttf");
    private static final @NonNull Path FILENAME_BOLD = Path.of("NotoSans-Bold.ttf");

    private static final float SMALL_SCALE = 0.8F;



    @Getter private final @NonNull PdfFont plain;
    @Getter private final @NonNull PdfFont bold;
    @Getter private final @NonNull PdfFont meta;
    @Getter private final float large;
    @Getter private final float small;
    @Getter private final float pp;

    public FontPalette(final float size) {
        this.large = size;
        this.small = SMALL_SCALE * size;
        this.pp = 7.0F;

        this.plain = createFont(FILENAME_PLAIN);
        this.bold = createFont(FILENAME_BOLD);
        this.meta = Fonts.createFont(StandardFonts.COURIER);
    }

    private static @NonNull PdfFont createFont(final @NonNull Path path) {
        return Fonts.getFontOrDefault(path);
    }

    public @NonNull Dim maxWidth() {
        return new Dim(Fonts.maxWidth(this.bold, this.large));
    }
}
