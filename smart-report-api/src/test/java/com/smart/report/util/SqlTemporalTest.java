package com.smart.report.util;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** أنواع JDBC بتتعرف بالاسم وبتدّي نفس اللي دوالها هي بتدّيه. */
class SqlTemporalTest {

    @Test
    void theJdbcTypesGiveWhatTheirOwnMethodsGive() {
        java.sql.Date date = java.sql.Date.valueOf(LocalDate.of(2026, 11, 29));
        assertEquals(date.toLocalDate(), SqlTemporal.of(date));
        java.sql.Time time = java.sql.Time.valueOf(LocalTime.of(17, 5, 9));
        assertEquals(time.toLocalTime(), SqlTemporal.of(time));
        java.sql.Timestamp stamp = java.sql.Timestamp.valueOf(LocalDateTime.of(2026, 1, 2, 3, 4, 5, 123_456_789));
        assertEquals(stamp.toLocalDateTime(), SqlTemporal.of(stamp), "بالنانو ثانية");
        assertEquals(LocalDateTime.of(2026, 1, 2, 3, 4, 5),
                SqlTemporal.of(java.sql.Timestamp.valueOf("2026-01-02 03:04:05")));
        assertEquals(LocalDate.of(1999, 12, 31), SqlTemporal.of(java.sql.Date.valueOf("1999-12-31")));
    }

    /** صنف بيرث من نوع JDBC بيتعرف زيه، وأي حاجة تانية null. */
    @Test
    void aSubclassIsRecognisedAndOtherValuesAreNot() {
        java.sql.Date own = new java.sql.Date(java.sql.Date.valueOf("2026-11-29").getTime()) { };
        assertEquals(LocalDate.of(2026, 11, 29), SqlTemporal.of(own));
        assertNull(SqlTemporal.of(new Date()));
        assertNull(SqlTemporal.of("2026-11-29"));
        assertNull(SqlTemporal.of(null));
        assertNull(SqlTemporal.of(LocalDate.now()));
    }
}
