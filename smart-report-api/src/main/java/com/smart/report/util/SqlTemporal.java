package com.smart.report.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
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
 * through the calendar fields of {@link Date} itself, which is what their own {@code toLocalDate()},
 * {@code toLocalTime()} and {@code toLocalDateTime()} do.</p>
 */
public final class SqlTemporal {

    private SqlTemporal() {
    }

    /**
     * The value as a {@code LocalDate} (for {@code java.sql.Date}), a {@code LocalTime} ({@code java.sql.Time}) or a
     * {@code LocalDateTime} ({@code java.sql.Timestamp}, with its nanoseconds), in the computer's time zone as JDBC
     * means them; {@code null} for any other value, a plain {@link Date} included.
     */
    @SuppressWarnings("deprecation")
    public static Temporal of(Object value) {
        if (!(value instanceof Date date)) {
            return null;
        }
        // صنف المستخدم ممكن يرث من واحد منهم، فبنطلع في السلسلة. والقراءة بحقول التاريخ نفسها (getYear...)، زي ما
        // toLocalDate() وأخواتها بيعملوا بالظبط: تحويل الملّي ثانية عن طريق Instant بيغيّر التواريخ القديمة (تقويم
        // JDBC غير تقويم java.time قبل 1582، ومناطق زمنية قبل توحيدها)، ونص toString ما بيتقريش لسنة فوق 9999.
        for (Class<?> type = date.getClass(); type != null && type != Date.class; type = type.getSuperclass()) {
            switch (type.getName()) {
                case "java.sql.Date":
                    return LocalDate.of(date.getYear() + 1900, date.getMonth() + 1, date.getDate());
                case "java.sql.Time":
                    return LocalTime.of(date.getHours(), date.getMinutes(), date.getSeconds());
                case "java.sql.Timestamp":
                    return LocalDateTime.of(date.getYear() + 1900, date.getMonth() + 1, date.getDate(),
                            date.getHours(), date.getMinutes(), date.getSeconds(), nanos(date, type));
                default:
                    break;
            }
        }
        return null;
    }

    /**
     * النانو ثانية من {@code Timestamp.getNanos()}، بالانعكاس عشان الصنف ما يتسمّاش في الكود؛ ولو ما اتقريتش، الملّي
     * ثانية اللي {@code getTime()} شايلها.
     */
    private static int nanos(Date timestamp, Class<?> type) {
        try {
            return (Integer) type.getMethod("getNanos").invoke(timestamp);
        } catch (ReflectiveOperationException | RuntimeException unreadable) {
            return (int) Math.floorMod(timestamp.getTime(), 1000L) * 1_000_000;
        }
    }
}
