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

import dev.cmosher01.genealogy.xy.*;
import lombok.*;
import nu.mine.mosher.collection.TreeNode;
import nu.mine.mosher.gedcom.*;
import nu.mine.mosher.gedcom.exception.InvalidLevel;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class IoGedcom {
    @Deprecated
    private IoGedcom() {
        throw new UnsupportedOperationException();
    }





    public static @NonNull ChartModel read(final @NonNull Path path, final @NonNull PageModel modelPage) throws IOException, InvalidLevel {
        val tree = readTree(path);

        val mapIdToIndi = new HashMap<String, Indi>();

        val indis = buildIndis(tree, mapIdToIndi);
        val famis = buildFamis(tree, Collections.unmodifiableMap(mapIdToIndi));

        new Layout(indis, famis).clean();

        return new ChartModel(indis, famis, Optional.of(tree), modelPage);
    }





    private static @NonNull GedcomTree readTree(final @NonNull Path path) throws IOException, InvalidLevel {
        try (val input = new BufferedInputStream(Files.newInputStream(path))) {
            val tree = Gedcom.readFile(input);
            new GedcomConcatenator(tree).concatenate();
            return tree;
        }
    }











    private static @NonNull List<@NonNull Indi> buildIndis(final @NonNull GedcomTree tree, final @NonNull Map<@NonNull String, @NonNull Indi> mapIdToIndi) {
        val indis = new ArrayList<Indi>();
        tree.getRoot().forEach(nodeIndi -> {
            if (nodeIndi.getObject().getTag().equals(GedcomTag.INDI)) {
                val indi = buildIndi(nodeIndi);
                mapIdToIndi.put(indi.key(), indi);
                indis.add(indi);
            }
        });
        return indis;
    }

    private static @NonNull Indi buildIndi(final @NonNull TreeNode<@NonNull GedcomLine> node) {
        val id = new IndividualId(node);

        // sex and birthdate are only used as hints by the automatic layout algorithms
        val sex = toSex(getValue(node, GedcomTag.SEX.toString()));
        val birth = GedcomDateUtil.calcBirthForSort(getEventDate(node, GedcomTag.BIRT.toString()));

        val plaque = buildPlaque(node);

        val pt = new MovablePoint(XyValue.create(getValue(node, XyValue.GED_TAG)).get());

        return new Indi(id, sex, birth, plaque, pt);
    }

    private static @NonNull Plaque buildPlaque(final @NonNull TreeNode<@NonNull GedcomLine> node) {
        val name = GedcomIndiName.create(getValue(node, GedcomTag.NAME.toString()));
        val lifespan = GedcomDateUtil.getLifespan(getEventDate(node, GedcomTag.BIRT.toString()), getEventDate(node, GedcomTag.DEAT.toString()));
        val place = getPlace(node);
        return new Plaque(name, lifespan, place);
    }



    private static @NonNull String getPlace(final @NonNull TreeNode<@NonNull GedcomLine> nodeIndi) {
        val birthplace = getBirthPlace(nodeIndi).strip();
        if (!birthplace.isBlank()) {
            return birthplace;
        }
        return getAnyPlace(nodeIndi).strip();
    }

    private static @NonNull String getBirthPlace(final @NonNull TreeNode<@NonNull GedcomLine> node) {
        for (val c : node) {
            if (c.getObject().getTagString().equals(GedcomTag.BIRT.toString())) {
                return getValue(c, GedcomTag.PLAC.toString());
            }
        }
        return "";
    }

    private static @NonNull String getAnyPlace(final @NonNull TreeNode<@NonNull GedcomLine> node) {
        for (val c : node) {
            val p = getValue(c, GedcomTag.PLAC.toString());
            if (!p.isBlank()) {
                return p;
            }
        }
        return "";
    }



    private static @NonNull String getEventDate(final @NonNull TreeNode<@NonNull GedcomLine> node, final @NonNull String tag) {
        for (val c : node) {
            if (c.getObject().getTagString().equals(tag)) {
                return getValue(c, GedcomTag.DATE.toString());
            }
        }
        return "";
    }



    private static @NonNull String getValue(final @NonNull TreeNode<@NonNull GedcomLine> node, final @NonNull String tag) {
        for (val c : node) {
            if (c.getObject().getTagString().equals(tag)) {
                val p = c.getObject().getValue().strip();
                if (!p.isBlank()) {
                    return p;
                }
            }
        }
        return "";
    }



    private static int toSex(final @NonNull String sex) {
        if (!sex.isEmpty()) {
            val c = sex.toUpperCase().charAt(0);
            if (c == 'M') {
                return 1;
            }
            if (c == 'F') {
                return 2;
            }
        }
        return 0;
    }











    private static @NonNull ArrayList<Fami> buildFamis(final @NonNull GedcomTree tree, final @NonNull Map<@NonNull String, @NonNull Indi> mapIdToIndi) {
        val famis = new ArrayList<Fami>();
        tree.getRoot().forEach(nodeFami -> {
            if (nodeFami.getObject().getTag().equals(GedcomTag.FAM)) {
                val fami = buildFami(nodeFami, mapIdToIndi);
                fami.ifPresent(famis::add);
            }
        });
        return famis;
    }

    private static @NonNull Optional<Fami> buildFami(final @NonNull TreeNode<@NonNull GedcomLine> nodeFami, final @NonNull Map<@NonNull String, @NonNull Indi> mapIdToIndi) {
        val fami = new Fami();
        for (val c : nodeFami) {
            val child = c.getObject();
            val oindi = Optional.ofNullable(mapIdToIndi.get(child.getPointer()));
            if (oindi.isPresent()) {
                val indi = oindi.get();
                switch (child.getTag()) {
                    case HUSB, WIFE -> fami.addParent(indi);
                    case CHIL -> fami.addChild(indi);
                }
            }
        }
        if (fami.isEmpty()) {
            System.err.printf("empty family: %s\n", nodeFami.getObject().toString());
            return Optional.empty();
        }
        return Optional.of(fami);
    }
}
