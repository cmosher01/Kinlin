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

package dev.cmosher01.genealogy.xy;

import dev.cmosher01.genealogy.xy.genealogy.*;
import dev.cmosher01.geom.*;
import dev.cmosher01.io.FileName;
import lombok.*;
import nu.mine.mosher.gedcom.*;
import nu.mine.mosher.gedcom.exception.InvalidLevel;

import java.awt.geom.Rectangle2D;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

@SuppressWarnings("OptionalUsedAsFieldOrParameterType")
@RequiredArgsConstructor
public class DocumentModel {
    @Getter
    private @NonNull Optional<ChartModel> model = Optional.empty();

    private final @NonNull FontModel modelFont;
    private final @NonNull PageModel modelPage;

    private @NonNull Optional<Path> file = Optional.empty();
    private @NonNull FileName filename = FileName.of("");
    private boolean dirty ;



    public boolean isPresent() {
        return this.model.isPresent();
    }

    public boolean isEmpty() {
        return this.model.isEmpty();
    }

    public @NonNull ChartModel model() {
        if (this.model.isEmpty()) {
            throw new IllegalStateException("no chart is loaded");
        }
        return this.model.get();
    }


    public void open(final @NonNull Path file) throws IOException, InvalidLevel, SQLException {
        this.file = Optional.of(file);
        this.filename = FileName.of(file.getFileName().toString());

        if (isFtm()) {
            this.model = Optional.of(IoFtm.read(file, this.modelPage));
        } else {
            this.model = Optional.of(IoGedcom.read(file, this.modelPage));
        }
        if (this.model.isPresent()) {
            this.model.get().calcGrid();
            this.model.get().refresh(this.modelFont);
        }
    }

    public @NonNull String getTitle() {
        String ret = "(no file open)";
        if (isOpen()) {
            ret = this.filename.name();
            if (isModified()) {
                ret += " *";
            }
        }
        return ret;
    }

    public @NonNull Optional<Path> getPath() {
        return this.file;
    }

    public void setPath(final @NonNull Path path) {
        this.file = Optional.of(path);
        this.filename = FileName.of(path.getFileName().toString());
    }

    public @NonNull Path suggestSaveAsPath() {
        if (!isOpen()) {
            // should never happen
            return Path.of(timestamp()+".ged");
        }
        val name = removeTimestamp(this.filename.name());
        return Path.of(name+"-"+timestamp()+this.filename.extensionWithDotOrEmpty());
    }

    public @NonNull Path suggestPdfPath() {
        if (!isOpen()) {
            // should never happen
            return Path.of(timestamp()+".pdf");
        }
        val name = removeTimestamp(this.filename.name());
        return Path.of(name+".pdf");
    }

    public @NonNull Path suggestSkeletonPath() {
        if (!isOpen()) {
            // should never happen
            return Path.of(timestamp()+".skel.ged");
        }
        val name = removeTimestamp(this.filename.name());
        return Path.of(name+".skel.ged");
    }

    public boolean save() throws IOException {
        boolean ok = false;
        if (isFileReadOnly()) {
            this.model().saveXyToTree();
            val tree = this.model().getTree().get();
            tree.timestamp();
            Gedcom.writeFile(tree, new BufferedOutputStream(new FileOutputStream(this.file.get().toFile())));
            ok = true;
        } else {
            IoFtm.save(this.model(), this.file.get());
            ok = true;
        }
        // TODO on error, save exception as "last error", with getter
        return ok; // true = no error; false = error (assume not saved)
    }

    public void onSaved() {
        this.dirty = false;
        this.model.get().flip();
    }


    public boolean isFileReadOnly() {
        return isGedcom();
    }

    public boolean isGedcom() {
        return !isFtm();
    }

    public boolean isFtm() {
        return this.filename.extensionOrEmpty().equalsIgnoreCase("ftm");
    }

    public void refreshModified() {
        this.dirty = this.model.get().isModified();
    }

    public boolean isModified() {
        return this.dirty;
    }

    public void setModified() {
        this.dirty = true;
    }

    public void setUnmodified() {
        this.dirty = false;
    }

    public boolean isOpen() {
        return this.file.isPresent();
    }

    public void close() {
        this.dirty = false;
        this.file = Optional.empty();
        this.model = Optional.empty();
    }

    public void undo() {
        this.model.ifPresent(ChartModel::undo);
        refreshModified();
    }

    public void redo() {
        this.model.ifPresent(ChartModel::redo);
        refreshModified();
    }

    public boolean canUndo() {
        return this.model.isPresent() && this.model.get().canUndo();
    }

    public boolean canRedo() {
        return this.model.isPresent() && this.model.get().canRedo();
    }



    public @NonNull Rectangle2D bounds() {
        return Awts.rect(this.model.get().bounds());
    }

    public @NonNull Rectangle2D boundsOutset() {
        return Awts.rect(this.model.get().boundsOutset());
    }




    private static final @NonNull DateTimeFormatter TS_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmssv");

    private @NonNull String timestamp() {
        return ZonedDateTime.now(ZoneOffset.UTC).format(TS_FORMAT);
    }

    private static final @NonNull String REGEX_TS = "-\\d{8}T\\d{6}Z$";

    private static @NonNull String removeTimestamp(final @NonNull String name) {
        return name.replaceAll(REGEX_TS, "");
    }



    public boolean hasSelected() {
        return this.model.isPresent() && this.model.get().hasSelected();
    }

    public void selectAll() {
        if (this.model.isPresent) {
            this.model.get().selectAll();
        }
    }
}
