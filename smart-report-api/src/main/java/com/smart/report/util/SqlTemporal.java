package com.smart.report.util;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.Temporal;
import java.util.Date;

/**
 * The JDBC date types as {@code java.time} values, without linking to the {@code java.sql} module.
 *
 * <p>{@code java.sql.Date}, {@code Time} and {@code Timestamp} extend {@link Date}, but a date without a time (or
 * a time without a date) is not an instant, and their {@code toInstant()} throws; so a report has to treat them
 * apart. Naming those classes in the code would make every program that runs the library on the module path
 * require {@code java.sql}, even one with no database: a program that never has such a value would fail with
 * {@code NoClassDefFoundError} the first time a cell is formatted. So they are recognised by name, and read
 * through what {@link Date} itself offers.</p>
 */
public final class SqlTemporal {

    private SqlTemporal() {
    }

    /**
     * The value as a {@code LocalDate} (for {@code java.sql.Date}), a {@code LocalTime} ({@code java.sql.Time}) or a
     * {@code LocalDateTime} ({@code java.sql.Timestamp}, with its nanoseconds), in the computer's time zone as JDBC
     * means them; {@code null} for any other value, a plain {@link Date} included.
     */
    public static Temporal of(Object value) {
        if (!(value instanceof Date date)) {
            return null;
        }
        // صنف المستخدم ممكن يرث من واحد منهم، فبنطلع في السلسلة.
        for (Class<?> type = date.getClass(); type != null && type != Date.class; type = type.getSuperclass()) {
            switch (type.getName()) {
                case "java.sql.Date":
                    return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalDate();
                case "java.sql.Time":
                    return Instant.ofEpochMilli(date.getTime()).atZone(ZoneId.systemDefault()).toLocalTime();
                case "java.sql.Timestamp":
                    // Timestamp.toString: «yyyy-mm-dd hh:mm:ss.fffffffff» بتوقيت الجهاز، وفيها النانو ثانية
                    // اللي getTime() بيقصّها لملّي ثانية.
                    return LocalDateTime.parse(date.toString().replace(' ', 'T'));
                default:
                    break;
            }
        }
        return null;
    }
}
