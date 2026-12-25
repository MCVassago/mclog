package io.github.mcvassago.mclog.common.store;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

/**
 * Reads {@code created_at} the way each backend returns it.
 */
final class Timestamps {

    /**
     * The text SQLite's {@code CURRENT_TIMESTAMP} writes, in UTC.
     */
    private static final DateTimeFormatter SQLITE = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss[.SSS]");

    /**
     * Prevents instantiation: this class is a holder of static helpers.
     */
    private Timestamps() {
    }

    /**
     * Writes a time the way SQLite's {@code CURRENT_TIMESTAMP} does, so both compare as text.
     *
     * @param time The time.
     * @return The text, in UTC.
     */
    static String sqlite(Instant time) {
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneOffset.UTC).format(time);
    }

    /**
     * Reads a timestamp column.
     *
     * @param rs     The result set, on a row.
     * @param column The column.
     * @return The instant; the epoch when the value cannot be read.
     * @throws SQLException When the column cannot be read at all.
     */
    static Instant read(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        if (value instanceof Timestamp timestamp) {
            return timestamp.toInstant();
        }
        if (value instanceof Number number) {
            return Instant.ofEpochMilli(number.longValue());
        }
        if (value == null) {
            return Instant.EPOCH;
        }
        String text = value.toString().strip();
        try {
            return LocalDateTime.parse(text, SQLITE).toInstant(ZoneOffset.UTC);
        } catch (DateTimeParseException e) {
            try {
                return Instant.parse(text);
            } catch (DateTimeParseException inner) {
                return Instant.EPOCH;
            }
        }
    }
}
