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

import dev.cmosher01.geom.*;
import lombok.*;
import org.jspecify.annotations.Nullable;

import java.awt.geom.Point2D;
import java.io.StringReader;
import java.util.*;

// TODO verify if we handle correctly: a missing _XY vs. an _XY with empty value vs. invalid _XY value

@RequiredArgsConstructor
public class XyValue {
    public static final @NonNull String GED_TAG = "_XY";

    private final boolean exists;
    private final @NonNull Coord x;
    private final @NonNull Coord y;
    private final @NonNull String error;

    public static @NonNull XyValue create(final @Nullable String s) {
        if (Objects.isNull(s) || s.isBlank()) {
            return new XyValue(Coord.NULL, Coord.NULL, false, "");
        }

        double x;
        double y;
        boolean exists;
        String error;
        try (val in = new Scanner(new StringReader(s.strip()))) {
            in.useLocale(Locale.US);
            if (in.hasNextDouble()) {
                x = in.nextDouble();
                if (in.hasNextDouble()) {
                    y = in.nextDouble();
                    exists = true;
                    error = "";
                } else {
                    x = 0;
                    y = 0;
                    exists = false;
                    error = "Invalid value for y";
                }
            } else {
                x = 0;
                y = 0;
                exists = false;
                error = "Invalid value for x";
            }
        } catch (final Exception e) {
            x = 0;
            y = 0;
            exists = false;
            error = e.toString();
        }
        if (!validCoord(x) || !validCoord(y)) {
            x = 0;
            y = 0;
            exists = false;
            error = "Invalid _XY coordinates: "+x+" "+y;
        }
        return new XyValue(new Coord(x), new Coord(y), exists, error);
    }

    private XyValue(final @NonNull Coord x, final @NonNull Coord y, final boolean exists, final @NonNull String error) {
        this.x = x;
        this.y = y;
        this.exists = exists;
        this.error = error;
    }

    @Override
    public @NonNull String toString() {
        final String ret;
        if (this.exists) {
            ret = this.x+" "+this.y;
        } else {
            ret = "";
        }
        return ret;
    }

    public @NonNull String error() {
        return this.error;
    }

    public boolean isPresent() {
        return this.exists;
    }

    public @NonNull Optional<Point> get() {
        final Optional<Point> ret;
        if (this.exists) {
            ret = Optional.of(new Point(this.x, this.y));
        } else {
            ret = Optional.empty();
        }
        return ret;
    }



    public static @NonNull String convertToXY(final @NonNull Point pt) {
        return String.format("%.2f %.2f", pt.x().u(), pt.y().u());
    }

    private static boolean validCoord(final @NonNull Double u) {
        if (Double.isNaN(u)) {
            return false;
        }
        if (Double.isInfinite(u)) {
            return false;
        }
        if (u < -1e8D || 1e8D < u) {
            return false;
        }
        return true;
    }
}
