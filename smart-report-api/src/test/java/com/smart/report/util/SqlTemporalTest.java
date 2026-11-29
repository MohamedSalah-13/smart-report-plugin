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

    /**
     * تواريخ قديمة وسنين بعيدة، في أكتر من منطقة زمنية: نفس اللي دوال JDBC بتدّيه. تحويل الملّي ثانية كان بيدّي
     * 1500-01-10 بدل 1500-01-01، و1799-12-31 بدل 1800-01-01 في باريس؛ وقراية النص كانت بتقع لسنة 10000.
     */
    @Test
    void oldDatesAndFarYearsKeepTheirCalendarFields() {
        java.util.TimeZone saved = java.util.TimeZone.getDefault();
        try {
            for (String zone : new String[]{"UTC", "Europe/Paris", "Africa/Cairo", "Asia/Riyadh"}) {
                java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone(zone));
                for (String day : new String[]{"1500-01-01", "1800-01-01", "2026-11-29"}) {
                    java.sql.Date date = java.sql.Date.valueOf(day);
                    assertEquals(date.toLocalDate(), SqlTemporal.of(date), zone + " " + day);
                    assertEquals(LocalDate.parse(day), SqlTemporal.of(date), zone + " " + day);
                }
                // يوم اتشال من التقويم وقت الانتقال للميلادي: JDBC بيدّي 1582-10-20، وإحنا زيه.
                java.sql.Date skipped = java.sql.Date.valueOf("1582-10-10");
                assertEquals(skipped.toLocalDate(), SqlTemporal.of(skipped), zone);
                java.sql.Timestamp far = java.sql.Timestamp.valueOf(LocalDateTime.of(10000, 1, 1, 0, 0));
                assertEquals(far.toLocalDateTime(), SqlTemporal.of(far), zone);
                java.sql.Timestamp sentinel = new java.sql.Timestamp(Long.MAX_VALUE);
                assertEquals(sentinel.toLocalDateTime(), SqlTemporal.of(sentinel), zone + " far-future sentinel");
                java.sql.Timestamp old = java.sql.Timestamp.valueOf("1800-01-01 12:30:15.5");
                assertEquals(old.toLocalDateTime(), SqlTemporal.of(old), zone);
                java.sql.Time time = java.sql.Time.valueOf("23:59:58");
                assertEquals(time.toLocalTime(), SqlTemporal.of(time), zone);
            }
        } finally {
            java.util.TimeZone.setDefault(saved);
        }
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
