package com.smart.report.pdf;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * تقرير مجموعات في جدول واحد بالصفوف العامة: عنوان كل فاتورة بعرض الجدول، وأصنافها تحته، ومجموعها، والإجمالي العام في
 * الآخر. ده شكل «الفواتير المحددة» في أول برنامج نقل أوراقه للمكتبة.
 */
class GroupRowsTest {

    private static final String LONG_HEADING = "Invoice 101 - 2026-11-21 - Nile Market for Food Stuff and Household Goods, Mansoura";

    private static byte[] invoices() throws Exception {
        PdfTable table = PdfTable.create()
                .column("Item", 3).column("Quantity", 1, Align.END).column("Net", 1, Align.END);
        table.rowAcross(LONG_HEADING, true)
                .row("  Rice", "2", "100.00")
                .row("  Oil", "1", "200.00")
                .subtotal("Invoice total", "", "300.00")
                .rowAcross("Invoice 102 - 2026-11-22 - Delta", true)
                .row("  Sugar", "4", "200.00")
                .subtotal("Invoice total", "", "200.00")
                .grandTotal("Grand total", "", "500.00");
        Set<Integer> headings = Set.of(0, 4);
        table.cellStyle((row, column, text) -> headings.contains(row) ? CellStyle.bold() : CellStyle.PLAIN);
        return PdfDocument.ltr(Paper.A4).title("Selected invoices").table(table).toBytes();
    }

    @Test
    void aGroupsHeadingRunsAcrossTheTableAboveItsRowsAndItsSubtotalUnderThem() throws Exception {
        Glyphs glyphs = Glyphs.of(invoices());

        Glyphs.Glyph heading = glyphs.first("101");
        // The whole heading on one line: wider than the item column, it is not wrapped at that column's width.
        assertEquals(heading.y(), glyphs.first("Mansoura").y(), 0.5f, "the heading is one line across the table");
        assertTrue(glyphs.first("Mansoura").right() > glyphs.first("Quantity").x(),
                "and runs past the first column");

        float rice = glyphs.first("Rice").y();
        float firstTotal = glyphs.first("300.00").y();
        assertTrue(heading.y() < rice, "the heading above its rows");
        assertTrue(rice < glyphs.first("Oil").y() && glyphs.first("Oil").y() < firstTotal,
                "the subtotal under them");
        assertTrue(firstTotal < glyphs.first("102").y(), "the next group after it");
        assertTrue(glyphs.first("Sugar").y() < glyphs.first("500.00").y(), "and the grand total last");
        assertTrue(glyphs.first("Rice").x() > glyphs.first("Invoice").x(), "a row's leading spaces indent it under the heading");
    }

    @Test
    void aSubtotalsFigureEndsWhereItsColumnsDo() throws Exception {
        Glyphs glyphs = Glyphs.of(invoices());
        assertEquals(glyphs.last("200.00").right(), glyphs.last("300.00").right(), 1f,
                "the invoice's total under its column");
        assertEquals(glyphs.last("300.00").right(), glyphs.last("500.00").right(), 1f,
                "and the grand total under it too");
    }
}
