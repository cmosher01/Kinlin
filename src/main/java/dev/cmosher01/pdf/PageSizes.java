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

import com.itextpdf.kernel.geom.PageSize;
import lombok.*;

import javax.print.attribute.standard.MediaSize;
import java.awt.*;
import java.util.*;

import static com.itextpdf.kernel.geom.PageSize.*;
import static javax.management.Query.eq;


@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
public final class PageSizes {
    @Deprecated
    private PageSizes() {
        throw new UnsupportedOperationException();
    }



    public static final @NonNull Map<@NonNull String, @NonNull PageSize> mapMediatypeToPagesize = buildM2P();
    private static @NonNull Map<@NonNull String, @NonNull PageSize> buildM2P() {
        val m = new HashMap<@NonNull String, @NonNull PageSize>(32, 1);
        m.put("iso-a0", A0);
        m.put("iso-a1", A1);
        m.put("iso-a2", A2);
        m.put("iso-a3", A3);
        m.put("iso-a4", A4);
        m.put("iso-a5", A5);
        m.put("iso-a6", A6);
        m.put("iso-b0", B0);
        m.put("iso-b1", B1);
        m.put("iso-b2", B2);
        m.put("iso-b3", B3);
        m.put("iso-b4", B4);
        m.put("iso-b5", B5);
        m.put("iso-b6", B6);
        m.put("na-legal", LEGAL);
        m.put("na-letter", LETTER);
        m.put("ledger", TABLOID);
        return Collections.unmodifiableMap(m);
    }

    public static final @NonNull Map<@NonNull String, @NonNull PageSize> mapNameToPagesize = buildN2P();
    private static @NonNull Map<@NonNull String, @NonNull PageSize> buildN2P() {
        val m = new HashMap<@NonNull String, @NonNull PageSize>(32, 1);
        m.put("A0", A0);
        m.put("A1", A1);
        m.put("A2", A2);
        m.put("A3", A3);
        m.put("A4", A4);
        m.put("A5", A5);
        m.put("A6", A6);
        m.put("B0", B0);
        m.put("B1", B1);
        m.put("B2", B2);
        m.put("B3", B3);
        m.put("B4", B4);
        m.put("B5", B5);
        m.put("B6", B6);
        m.put("Legal", LEGAL);
        m.put("Letter", LETTER);
        m.put("Tabloid", TABLOID);
        return Collections.unmodifiableMap(m);
    }

    public static final @NonNull Map<@NonNull PageSize, @NonNull String> mapPagesizeToName = buildP2N();
    private static @NonNull Map<@NonNull PageSize, @NonNull String> buildP2N() {
        val m = new HashMap<@NonNull PageSize, @NonNull String>(32, 1);
        m.put(A0, "A0");
        m.put(A1, "A1");
        m.put(A2, "A2");
        m.put(A3, "A3");
        m.put(A4, "A4");
        m.put(A5, "A5");
        m.put(A6, "A6");
        m.put(B0, "B0");
        m.put(B1, "B1");
        m.put(B2, "B2");
        m.put(B3, "B3");
        m.put(B4, "B4");
        m.put(B5, "B5");
        m.put(B6, "B6");
        m.put(LEGAL, "Legal");
        m.put(LETTER, "Letter");
        m.put(TABLOID, "Tabloid");
        return Collections.unmodifiableMap(m);
    }

    private static final @NonNull String[] names = {
        "B0", "A0", "B1", "A1", "B2", "A2", "B3",
        "A3", "Ledger", "B4", "Legal", "A4", "Letter",
        "B5", "A5", "B6", "A6",
    };

    public static @NonNull String[] names() {
        return Arrays.copyOf(names, names.length);
    }



    public static @NonNull Optional<PageSize> findMatch(final @NonNull Optional<PageSize> size) {
        if (size.isPresent()) {
            val sz = size.get();
            for (val std : mapPagesizeToName.keySet()) {
                if (isSamePaper(std, sz)) {
                    return Optional.of(std);
                }
            }
        }
        return Optional.empty();
    }

    public static boolean isPortrait(final @NonNull Optional<PageSize> size) {
        if (size.isEmpty()) {
            return true;
        }
        val sz = size.get();
        return le(sz.getWidth(), sz.getHeight());
    }

    public static boolean isSamePaper(final @NonNull PageSize a, final @NonNull PageSize b) {
        return
            (eq(a.getWidth(), b.getWidth() ) && eq(a.getHeight(), b.getHeight())) ||
            (eq(a.getWidth(), b.getHeight()) && eq(a.getHeight(), b.getWidth() ));
    }





    private static final @NonNull PageSize DEFAULT = LETTER.rotate();

    public static @NonNull PageSize getFactoryDefault() {
        val media = new PageAttributes().getMedia();
        if (Objects.isNull(media)) {
            return DEFAULT;
        }
        var size = PageSizes.mapMediatypeToPagesize.get(media.toString());
        if (Objects.isNull(size)) {
            return DEFAULT;
        }
        if (isPortrait(Optional.of(size))) {
            size = size.rotate();
        }
        return size;
    }






    @SuppressWarnings({"NewObjectEquality", "RedundantCast"})
    private static boolean eq(final float a, final float b) {
        return Double.valueOf((double)a) == Double.valueOf((double)b);
    }

    @SuppressWarnings({"UnnecessaryBoxing", "RedundantCast"})
    private static boolean le(final float a, final float b) {
        return Double.valueOf((double)a) <= Double.valueOf((double)b);
    }
}
