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
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.sqlite.SQLiteConfig;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.*;
import java.util.*;



// TODO verify handling of each column with respect to NULL values

@Slf4j
public final class IoFtm {
    @Deprecated
    private IoFtm() {
        throw new UnsupportedOperationException();
    }



    public static @NonNull ChartModel read(final @NonNull Path path, final @NonNull PageModel modelPage) throws SQLException, IOException {
        final List<Indi> indis;
        final List<Fami> famis;
        val config = new SQLiteConfig();
        config.setReadOnly(true);
        try (final Connection conn = config.createConnection("jdbc:sqlite:"+path.toString())) {
            val mapIdToIndi = new HashMap<String, Indi>();
            indis = buildIndis(conn, mapIdToIndi);
            famis = buildFamis(conn, Collections.unmodifiableMap(mapIdToIndi));
        }

        new Layout(indis, famis).clean();

        return new ChartModel(indis, famis, Optional.empty(), modelPage);
    }





    private static @NonNull List<Indi> buildIndis(final @NonNull Connection conn, final @NonNull Map<@NonNull String, @NonNull Indi> mapIdToIndi) throws SQLException, IOException {
        val indis = new ArrayList<Indi>();
        try (val select = conn.prepareStatement(getRes("Indi.sql"))) {
            try (val rs = select.executeQuery()) {
                while (rs.next()) {
                    val indi = buildIndi(rs);
                    mapIdToIndi.put(indi.key(), indi);
                    indis.add(indi);
                }
            }
        }
        return indis;
    }

    private static @NonNull Indi buildIndi(final @NonNull ResultSet rs) throws SQLException {
        val id = new IndividualId(rs.getString("pkidPerson"), rs.getString("pkidFact"));

        // sex and birthdate are only used as hints by the automatic layout algorithms
        val sex = rs.getInt("sex");
        val birth = calcBirthForSort(rs.getString("birth"));

        val plaque = buildPlaque(rs);

        val pt = new MovablePoint(XyValue.create(rs.getString("xy")).get());

        return new Indi(id, sex, birth, plaque, pt);
    }

    private static @NonNull Plaque buildPlaque(final @NonNull ResultSet rs) throws SQLException {
        val name = GedcomIndiName.create(rs.getString("name"));
        val lifespan = getLifespan(rs.getString("birth"), rs.getString("death"));
        val place = getPlace(rs);
        return new Plaque(name, lifespan, place);
    }

    private static long calcBirthForSort(final @Nullable String sDateBirth) {
        return FtmDate.fromFtmFactDate(sDateBirth).ym();
    }

    private static @NonNull String getPlace(final @NonNull ResultSet rs) throws SQLException {
        val birthplace = FtmPlace.fromFtmPlace(rs.getString("birthplace"));
        val anyplace = FtmPlace.fromFtmPlace(rs.getString("anyplace"));
        return (birthplace.toString().isBlank() ? anyplace : birthplace).toString();
    }

    private static @NonNull String getLifespan(final @Nullable String sDateBirth, final @Nullable String sDateDeath) {
        val db = FtmDate.fromFtmFactDate(sDateBirth);
        val dd = FtmDate.fromFtmFactDate(sDateDeath);
        if (db.unknown() && dd.unknown()) {
            return "";
        }
        return "("+db+"\u2013"+dd+")";
    }





    private static @NonNull List<Fami> buildFamis(final @NonNull Connection conn, final @NonNull Map<String, Indi> mapIdToIndi) throws IOException, SQLException {
        val famis = new ArrayList<Fami>();
        try (val select = conn.prepareStatement(getRes("Fami.sql"))) {
            try (val rs = select.executeQuery()) {
                int prev = -1;
                Fami fami = null;
                while (rs.next()) {
                    val curr = rs.getInt("ID");
                    Optional<Indi> indi;
                    if (curr != prev) {
                        if (Objects.nonNull(fami)) {
                            famis.add(fami);
                        }
                        fami = new Fami();
                        indi = Optional.ofNullable(mapIdToIndi.get(rs.getString("Person1ID")));
                        if (indi.isPresent()) {
                            fami.addParent(indi.get());
                            indi.get().addAsParentIn(fami);
                        }
                        indi = Optional.ofNullable(mapIdToIndi.get(rs.getString("Person2ID")));
                        if (indi.isPresent()) {
                            fami.addParent(indi.get());
                            indi.get().addAsParentIn(fami);
                        }
                        prev = curr;
                    }
                    indi = Optional.ofNullable(mapIdToIndi.get(rs.getString("PersonID")));
                    if (indi.isPresent()) {
                        fami.addChild(indi.get());
                        indi.get().addAsChildIn(fami);
                    }
                }
                if (Objects.nonNull(fami)) {
                    famis.add(fami);
                }
            }
        }
        return famis;
    }






    public static void save(final @NonNull ChartModel model, final @NonNull Path path) {
        try {
            trySave(model, path);
        } catch (final Throwable e) {
            // todo notify user
            log.error("Error occurred while trying to write _XY Fact to FTM database file", e);
        }
    }

    public static void trySave(final @NonNull ChartModel model, final @NonNull Path path) throws IOException, SQLException {
        log.info("Opening SQLite FTM database file, for update: {}", path.toFile().getCanonicalPath());
        try (val conn = new SQLiteConfig().createConnection("jdbc:sqlite:"+path.toFile().getCanonicalPath())) {
            val pkidFactTypeXy = prepareDatabaseForFactTypeXy(conn);
            for (val indi : model.indis()) {
                if (indi.isModified()) {
                    indi.saveXyToFtm(conn, pkidFactTypeXy);
                }
            }
        }
    }

    private static long prepareDatabaseForFactTypeXy(final Connection conn) throws SQLException {
        if (!hasFactTypeXy(conn)) {
            log.warn("Database does not have a FactType for _XY; will add one now...");
            createFactTypeXy(conn);
        }
        try (val select = conn.prepareStatement(
            "SELECT FactType.ID AS pkidFactTypeXY FROM FactType WHERE FactType.Abbreviation = '_XY'")) {
            try (val rs = select.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("pkidFactTypeXY");
                }
            }
        }
        throw new SQLException("Could not find or create _XY FactType in FTM database tree file.");
    }

    private static void createFactTypeXy(final Connection conn) throws SQLException {
        long maxID = -1L;
        try (val select = conn.prepareStatement(
            "SELECT MAX(FactType.ID) AS maxID FROM FactType")) {
            try (val rs = select.executeQuery()) {
                if (rs.next()) {
                    maxID = rs.getLong("maxID");
                }
            }
        }
        log.debug("Max FactType ID: {}", maxID);

        long seqID = -1L;
        try (val select = conn.prepareStatement(
            "SELECT seq AS seqID FROM sqlite_sequence WHERE name = 'FactType'")) {
            try (val rs = select.executeQuery()) {
                if (rs.next()) {
                    seqID = rs.getLong("seqID");
                }
            }
        }
        log.debug("FactType sequence value: {}", seqID);

        // Sanity check: since we are adding a FactType here, make sure the sequence and the primary key
        // are what we expect them to be. Otherwise, bail out.
        if (maxID < 0L || seqID < 0L || maxID != seqID) {
            log.error("Unexpected values for FactType primary key/sequence: FactType.ID={}, seq={}", maxID, seqID);
            throw new SQLException("Unexpected values for FactType primary key/sequence; will not update database");
        }

        if (maxID < 1000L) {
            // Special logic here, for case where no custom FactTypes at all exist in the database.
            // Note: FTM rigs custom FactTypes so their IDs are greater than or equal to 1001.
            log.warn("No custom FactTypes were found in the database; will update FactType ID sequence to 1000.");
            try (val update = conn.prepareStatement(
                "UPDATE sqlite_sequence SET seq = 1000 WHERE name = 'FactType'")) {
                update.executeUpdate();
            }
        }

        val syncVersion = readSyncVersion(conn);
        try (val insert = conn.prepareStatement(
            "INSERT INTO FactType(Name, ShortName, Abbreviation, FactClass, Tag, SyncVersion) " +
                "VALUES('_XY','_XY','_XY',263,'EVEN',?)")) {
            insert.setLong(1, syncVersion);
            insert.executeUpdate();
        }
    }

    private static boolean hasFactTypeXy(final Connection conn) throws SQLException {
        try (val select = conn.prepareStatement(
            "SELECT COUNT(*) AS count FROM FactType WHERE FactType.Abbreviation = '_XY'")) {
            try (val rs = select.executeQuery()) {
                if (rs.next()) {
                    return 0 < rs.getInt("count");
                }
            }
        }
        return false;
    }

    public static long readSyncVersion(final Connection conn) throws SQLException {
        try (val select = conn.prepareStatement(
            "SELECT StringValue AS SyncVersion FROM Setting WHERE Name = 'SyncVersion'")) {
            try (val rs = select.executeQuery()) {
                if (rs.next()) {
                    return Long.parseLong(rs.getString("SyncVersion"));
                }
            }
        }
        return 2L; // default starting SyncVersion value
    }









    private static @NonNull String getRes(final @NonNull String fileName) throws IOException {
        try (val is = IoFtm.class.getResourceAsStream(fileName)) {
            if (Objects.isNull(is)) {
                throw new IOException("Cannot open resource "+fileName);
            }
            return new String(is.readAllBytes(), StandardCharsets.US_ASCII);
        }
    }
}
