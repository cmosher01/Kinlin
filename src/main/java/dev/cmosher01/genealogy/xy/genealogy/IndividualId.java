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

import lombok.NonNull;
import nu.mine.mosher.collection.TreeNode;
import nu.mine.mosher.gedcom.GedcomLine;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public class IndividualId {
    private final @Nullable TreeNode<GedcomLine> node;

    private final @NonNull String pkidPerson;
    private @NonNull String pkidFact;



    public IndividualId(final @NonNull TreeNode<GedcomLine> node) {
        this.pkidPerson = "";
        this.pkidFact = "";
        this.node = node;
    }

    public IndividualId(final @NonNull String pkidPerson, final @Nullable String pkidFact) {
        this.pkidPerson = pkidPerson.strip();
        if (this.pkidPerson.isBlank()) {
            throw new IllegalStateException("SQLite ID cannot be blank string.");
        }
        this.pkidFact = Objects.isNull(pkidFact) ? "" : pkidFact.strip();
        this.node = null;
    }



    public boolean isFtm() {
        return !pkidPerson().isBlank();
    }

    public @NonNull String pkidPerson() {
        return Objects.requireNonNull(this.pkidPerson);
    }

    public boolean hasFact() {
        return !pkidFact().isBlank();
    }

    public @NonNull String pkidFact() {
        return Objects.requireNonNull(this.pkidFact);
    }

    public @NonNull TreeNode<GedcomLine> node() {
        return Objects.requireNonNull(this.node);
    }



    public @NonNull String key() {
        return isFtm() ? Objects.requireNonNull(this.pkidPerson) : Objects.requireNonNull(node).getObject().getID();
    }

    public void setFact(final @NonNull String pkidFact) {
        this.pkidFact = pkidFact.strip();
    }
}
