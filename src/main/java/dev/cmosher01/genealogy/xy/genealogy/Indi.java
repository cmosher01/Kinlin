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
import dev.cmosher01.geom.*;
import dev.cmosher01.geom.Point;
import lombok.*;
import lombok.extern.slf4j.Slf4j;
import nu.mine.mosher.collection.TreeNode;
import nu.mine.mosher.gedcom.GedcomLine;

import java.awt.geom.*;
import java.sql.*;
import java.util.*;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
public class Indi {
    private final @NonNull IndividualId id;

    @Getter private final int sex;
    @Getter private final long birth;

    private final @NonNull ArrayList<@NonNull Fami> rFamiChildIn = new ArrayList<>(1);
    private final @NonNull ArrayList<@NonNull Fami> rFamiParentIn = new ArrayList<>(1);

    private final @NonNull Plaque plaque;

    private final @NonNull MovablePoint pt;
    private boolean selected;
    private FontModel cachedFonts;


    public void addAsChildIn(final @NonNull Fami fami) {
        this.rFamiChildIn.add(fami);
    }

    public void addAsParentIn(final @NonNull Fami fami) {
        this.rFamiParentIn.add(fami);
    }


    @Override
    public @NonNull String toString() {
        return this.simpleName();
    }

    public @NonNull String key() {
        return this.id.key();
    }

    public void refresh(final @NonNull FontModel fonts) {
        this.plaque.refresh(fonts);
        this.cachedFonts = fonts;
    }


    public @NonNull Rect bounds() {
        return new Rect(this.plaque.dim(), this.pt.get());
    }

    @NonNull Plaque plaque() {
        return this.plaque;
    }

    @NonNull MovablePoint getMovablePoint() {
        return this.pt;
    }

    public @NonNull Point point() {
        return this.pt.get();
    }

    public double xOffsetForParent(final @NonNull Fami parent) {
        return this.pt.get().x().u()+offset(this.rFamiChildIn.indexOf(parent));
    }

    public double yOffsetForParent(final @NonNull Fami parent) {
        val h = new MoveTerm(this.plaque().dim().h().half().n());
        return (this.pt.get().y()-h).u()-offset(this.rFamiChildIn.indexOf(parent));
    }

    private static final double PARENT_OFFSET = 3D;

    private static double offset(final int i) {
        return i * PARENT_OFFSET;
    }


    public void layOut(final @NonNull Point at) {
        this.pt.layoutMoveTo(at);
    }

    public void move(final @NonNull Point2D.Double d, final @NonNull Grid grid) {
        this.pt.move(new Xlation(new MoveTerm(d.getX()), new MoveTerm(d.getY())), grid);
        refreshFamis(this.cachedFonts);
    }

    public void moveTo(final @NonNull Point pt) {
        this.pt.userMoveTo(pt);
        this.pt.anchor();
        refreshFamis(this.cachedFonts);
    }

    private void refreshFamis(final @NonNull FontModel fonts) {
        this.rFamiParentIn.forEach(f -> f.refresh(fonts));
        this.rFamiChildIn.forEach(f -> f.refresh(fonts));
    }

    public boolean isModified() {
        return this.pt.dirty();
    }
    public void anchor() {
        this.pt.anchor();
    }
    public void flip() {
        this.pt.flip();
    }

    public boolean selected() {
        return this.selected;
    }
    public void select(final boolean selected) {
        this.selected = selected;

        this.rFamiChildIn.forEach(f -> f.select(selected));
        this.rFamiParentIn.forEach(f -> f.select(selected));
    }

    public boolean intersects(final @NonNull Rectangle2D.Double r) {
        return Rect.intersect(bounds(), Awts.rect(r));
    }

    public @NonNull String simpleName() {
        return this.plaque.simpleName();
    }

    public boolean hadOriginalXY() {
        return this.pt.hasOriginal();
    }

    public @NonNull List<@NonNull Fami> famis() {
        val ret = new ArrayList<Fami>();
        ret.addAll(this.rFamiChildIn);
        ret.addAll(this.rFamiParentIn);
        return ret;
    }

    public void saveXyToTree() {
        if (!isModified) {
            return;
        }

        val xy = XyValue.convertToXY(this.pt.get());
        val existingXyNode = findChild(this.id.node(), XyValue.GED_TAG);
        val newNode = new TreeNode<>(this.id.node().getObject().createChild(XyValue.GED_TAG, xy));
        if (existingXyNode.isPresent()) {
            val oldNode = existingXyNode.get();
            if (this.pt.hasOriginal()) {
                oldNode.setObject(oldNode.getObject().replaceValue(xy));
            } else {
                // This is the case where there was an original _XY record in the GEDCOM
                // file, but it had an invalid format.
                // Leave the existing _XY intact, and add a new _XY record before it
                // (in order to mask the old one without destroying it).
                this.id.node().addChildBefore(newNode, oldNode);
            }
        } else {
            this.id.node().addChild(newNode);
        }
    }



    public void saveXyToFtm(final Connection conn, final long pkidFactTypeXy) throws SQLException {
        val syncVersion = IoFtm.readSyncVersion(conn);
        val xy = XyValue.convertToXY(this.pt.get());
        val idPerson = Long.parseLong(this.id.pkidPerson());
        if (!this.id.hasFact()) {
            log.debug("INSERT INTO Fact(LinkID, LinkTableID, FactTypeID, Preferred, Text, SyncVersion) VALUES ({},{},{},{},'{}',{})",
                idPerson, 5L, pkidFactTypeXy, 1L, xy, syncVersion) ;
            val sql = "INSERT INTO Fact(LinkID, LinkTableID, FactTypeID, Preferred, Text, SyncVersion) VALUES (?,?,?,?,?,?)";
            try (val insert = conn.prepareStatement(sql)) {
                insert.setLong(1, idPerson);
                insert.setLong(2, 5L);
                insert.setLong(3, pkidFactTypeXy);
                insert.setLong(4, 1L);
                insert.setString(5, xy);
                insert.setLong(6, syncVersion);
                insert.executeUpdate();

                val generatedKeys = insert.getGeneratedKeys();
                if (!generatedKeys.next()) {
                    throw new SQLException("Fact row inserted, but could not get its ID; aborting.");
                }
                this.id.setFact(generatedKeys.getString(1));
                if (generatedKeys.next()) {
                    log.warn("Database returned multiple IDs when we only expected one.");
                }
            }
        } else {
            val idFact = Long.parseLong(this.id.pkidFact());
            log.debug("UPDATE Fact SET Text = '{}', SyncVersion = {} WHERE ID = {}",
                xy, syncVersion, idFact);
            val sql = "UPDATE Fact SET Text = ?, SyncVersion = ? WHERE ID = ?";
            try (val update = conn.prepareStatement(sql)) {
                update.setString(1, xy);
                update.setLong(2, syncVersion);
                update.setLong(3, idFact);
                update.executeUpdate();
                log.debug("updated {} Fact row(s)", update.getUpdateCount());
            }
        }
        log.debug("UPDATE Person SET SyncVersion = {} WHERE ID = {}",
            syncVersion, idPerson);
        val sql = "UPDATE Person SET SyncVersion = ? WHERE ID = ?";
        try (val update = conn.prepareStatement(sql)) {
            update.setLong(1, syncVersion);
            update.setLong(2, idPerson);
            update.executeUpdate();
            log.debug("updated {} Person row(s)", update.getUpdateCount());
        }
    }





    public @NonNull List<@NonNull Indi> getRelatives() {
        val rindi = new ArrayList<Indi>();

        // parents and siblings
        for (val fami : this.rFamiChildIn) {
            rindi.addAll(fami.getParents());
            rindi.addAll(fami.getChildren());
        }

        // spouses and children
        for (val fami : this.rFamiParentIn) {
            rindi.addAll(fami.getParents());
            rindi.addAll(fami.getChildren());
        }

        return rindi.stream().filter(s -> s != this).toList();
    }

    public @NonNull Dim distanceFrom(final @NonNull Indi other) {
        return this.point().distance(other.point());
    }






    private static @NonNull Optional<TreeNode<@NonNull GedcomLine>> findChild(final @NonNull TreeNode<@NonNull GedcomLine> parent, final @NonNull String tag) {
        for (val child : parent) {
            if (child.getObject().getTagString().equals(tag)) {
                return Optional.of(child);
            }
        }
        return Optional.empty();
    }

    public @NonNull TreeNode<@NonNull GedcomLine> node() {
        return this.id.node();
    }
}
