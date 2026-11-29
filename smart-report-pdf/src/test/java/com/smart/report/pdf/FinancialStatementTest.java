package com.smart.report.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** القائمة المالية بسطور: عنوان قسم، وسطر، وإجمالي فرعي، ونتيجة. */
class FinancialStatementTest {

    static FinancialStatement incomeStatement(boolean arabic) {
        return FinancialStatement.builder(arabic)
                .letterhead(arabic ? "مؤسسة النور للتجارة" : "Al Nour Trading")
                .title(arabic ? "قائمة الدخل" : "Income statement")
                .subtitle(arabic ? "من 2026-01-01 إلى 2026-11-30" : "From 2026-01-01 to 2026-11-30")
                .columns(arabic ? "البيان" : "Item", arabic ? "هذه الفترة" : "This period",
                        arabic ? "الفترة السابقة" : "Last period")
                .heading(arabic ? "الإيرادات" : "Revenue")
                .row(arabic ? "المبيعات" : "Sales", "120,000.00", "98,000.00")
                .row(arabic ? "مردودات المبيعات" : "Sales returns", "-2,000.00", "-1,500.00")
                .subtotal(arabic ? "صافي المبيعات" : "Net sales", "118,000.00", "96,500.00")
                .heading(arabic ? "المصروفات" : "Expenses")
                .row(arabic ? "الإيجار" : "Rent", "12,000.00", "12,000.00")
                .row(arabic ? "الرواتب" : "Salaries", "110,000.00", "70,000.00")
                .subtotal(arabic ? "إجمالي المصروفات" : "Total expenses", "122,000.00", "82,000.00")
                .result(arabic ? "صافي الربح" : "Net profit", "-4,000.00", "14,500.00")
                .build();
    }

    @Test
    void theStatementIsDrawnAsRecorded() throws Exception {
        for (boolean arabic : new boolean[]{true, false}) {
            String lang = arabic ? "rtl" : "ltr";
            LayoutSnapshot.assertMatches("ready-financial-a4-" + lang,
                    LayoutSnapshot.full(incomeStatement(arabic).toPdf(Paper.A4).toBytes()));
            LayoutSnapshot.assertMatches("ready-financial-inksaver-a5-" + lang, LayoutSnapshot.full(
                    ReportLook.DEFAULT.withInkSaver(true).withColorSet(ColorSet.GREEN)
                            .applyTo(incomeStatement(arabic).toPdf(Paper.A5), null).toBytes()));
        }
    }

    /** كل مبلغ تحت عموده، والعنوان قبل سطوره، والنتيجة آخر سطر. */
    @Test
    void everyAmountSitsUnderItsColumn() throws Exception {
        Glyphs glyphs = Glyphs.of(incomeStatement(false).toPdf(Paper.A4).toBytes());
        Glyphs.Glyph thisPeriod = glyphs.first("This");
        Glyphs.Glyph lastPeriod = glyphs.first("Last");
        assertTrue(thisPeriod.x() < lastPeriod.x());
        assertTrue(glyphs.last("120,000.00").x() < lastPeriod.x(), "الفترة دي تحت عمودها");
        assertTrue(glyphs.last("98,000.00").x() > glyphs.last("120,000.00").x());
        assertEquals(glyphs.last("120,000.00").x() + glyphs.last("120,000.00").width(),
                glyphs.last("118,000.00").x() + glyphs.last("118,000.00").width(), 0.6f, "محاذاة لآخر العمود");
        float revenue = glyphs.first("Revenue").y();
        assertTrue(revenue < glyphs.first("Sales").y() && glyphs.first("Sales").y() < glyphs.first("Net").y());
        assertTrue(glyphs.first("Expenses").y() < glyphs.first("Rent").y());
        assertTrue(glyphs.first("profit").y() > glyphs.first("Total").y(), "النتيجة في الآخر");
    }

    /** السالب بالأحمر في السطور وفي النتيجة، وعلامته قدام الرقم في الصفحة العربية. */
    @Test
    void aNegativeAmountIsRedWithItsSignInFront() throws Exception {
        byte[] pdf = incomeStatement(true).toPdf(Paper.A4).toBytes();
        Glyphs glyphs = Glyphs.of(pdf);
        Glyphs.Glyph negative = glyphs.first("-4,000.00");
        Glyphs.Glyph positive = glyphs.first("14,500.00");
        assertEquals(positive.y(), negative.y(), 0.5f, "النتيجة: الرقمين في سطر واحد");
        BufferedImage page;
        try (PDDocument document = Loader.loadPDF(pdf)) {
            page = new PDFRenderer(document).renderImageWithDPI(0, 144, ImageType.RGB);
        }
        assertTrue(red(page, negative) > 20, "الخسارة بالأحمر");
        assertEquals(0, red(page, positive), "الربح مش أحمر");
        assertTrue(red(page, glyphs.first("-2,000.00")) > 20, "وسطر عادي سالب");
    }

    /** عدد البكسلات الحمراء في مكان الكلمة. */
    private static int red(BufferedImage page, Glyphs.Glyph word) {
        int count = 0;
        float scale = 144f / 72f;
        for (int x = Math.round(word.x() * scale); x < Math.round((word.x() + 30) * scale); x++) {
            for (int y = Math.round((word.y() - 9) * scale); y < Math.round((word.y() + 2) * scale); y++) {
                Color color = new Color(page.getRGB(x, y));
                if (color.getRed() > 150 && color.getGreen() < 90 && color.getBlue() < 90) {
                    count++;
                }
            }
        }
        return count;
    }

    /** عنوان القسم ما بيفضلش لوحده في آخر صفحة، والإجمالي الفرعي ما بيطلعش لوحده في أول صفحة. */
    @Test
    void headingsAndSubtotalsStayWithTheirLines() throws Exception {
        for (int rows = 38; rows <= 46; rows++) {
            FinancialStatement.Builder builder = FinancialStatement.builder(false).columns("Item", "Amount");
            for (int i = 0; i < rows; i++) {
                builder.row("Line " + i, "1.00");
            }
            builder.heading("SECTION").row("First", "2.00").row("Second", "3.00").subtotal("Subtotal", "5.00");
            Glyphs glyphs = Glyphs.of(builder.build().toPdf(Paper.A4).toBytes());
            assertEquals(glyphs.first("SECTION").page(), glyphs.first("First").page(), rows + " rows: heading");
            assertEquals(glyphs.first("Second").page(), glyphs.first("Subtotal").page(), rows + " rows: subtotal");
        }
    }

    @Test
    void aLineWithTheWrongNumberOfAmountsIsRefused() {
        FinancialStatement.Builder builder = FinancialStatement.builder(false).columns("Item", "This", "Last");
        IllegalArgumentException thrown = assertThrows(IllegalArgumentException.class,
                () -> builder.row("Rent", "12,000.00"));
        assertTrue(thrown.getMessage().contains("Rent") && thrown.getMessage().contains("2 amount column"),
                thrown.getMessage());
        assertThrows(IllegalArgumentException.class, () -> builder.result("Net", "1", "2", "3"));
        assertThrows(IllegalArgumentException.class, () -> FinancialStatement.builder(false).columns("Item"));
        assertThrows(IllegalArgumentException.class,
                () -> FinancialStatement.builder(false).columns("Item", "a", "b", "c", "d"));
        builder.row("Rent", "1", "2");
        assertThrows(IllegalStateException.class, () -> builder.columns("Item", "Late"));
        assertEquals(1, builder.build().size());
    }

    /** من غير columns: عمود مبالغ واحد وبلا صف رأس، وأول سطر ممكن يبقى إجمالي فرعي. */
    @Test
    void withoutColumnsThereIsOneAmountAndNoHeader() throws Exception {
        byte[] pdf = FinancialStatement.builder(false).title("Cash").subtotal("Opening cash", "100.00")
                .row("Received", "50.00").result("Closing cash", "150.00").build().toPdf(Paper.A5).toBytes();
        Glyphs glyphs = Glyphs.of(pdf);
        assertTrue(glyphs.first("Opening").y() < glyphs.first("Received").y());
        assertTrue(glyphs.first("Opening").y() - glyphs.first("Cash").y() < 40, "مفيش صف رأس فاضي فوق أول سطر");
        assertEquals(glyphs.first("Closing").y(), glyphs.first("150.00").y(), 0.5f);
    }
}
