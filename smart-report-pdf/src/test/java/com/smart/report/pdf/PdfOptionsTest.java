package com.smart.report.pdf;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** خيارات كتابة المستند ({@link PdfOptions}): منفصلة عن محتواه، ومجموعة واحدة تنفع لكل مستندات البرنامج. */
class PdfOptionsTest {

    @Test
    void theDefaultsAreTheLibrarysOwn() {
        PdfOptions options = PdfOptions.DEFAULT;
        assertEquals(Optional.empty(), options.style(), "شكل الورقة");
        assertEquals(Optional.empty(), options.font(), "الخط العام");
        assertTrue(options.failOnMissingGlyphs(), "الحرف الناقص بيوقف المستند من 3.0.0");
        assertEquals(Optional.empty(), options.printedOn());
        assertEquals(Optional.empty(), options.printedBy());
        assertEquals(PageNumberStyle.WORDS, options.pageNumberStyle());
        assertEquals(PageNumbers.WHEN_SEVERAL, options.pageNumbers());
        assertFalse(options.prePrinted());
        assertEquals(0f, options.prePrintedTopMm());
        assertEquals(0f, options.totalsFontSize());
        assertEquals(1f, options.textScale());
        assertFalse(options.compactRows());
        assertFalse(options.letterheadOnEveryPage());
        assertTrue(options.letterheadShown());
        assertTrue(options.titleShown());
        assertTrue(options.subtitleShown());
        assertFalse(options.arabicIndicDigits());
        assertEquals(0, options.printerDpi());
        assertFalse(options.pdfA3());
        assertSame(PdfOptions.DEFAULT, PdfDocument.rtl(Paper.A4).options(), "المستند الجديد على الافتراضي");
    }

    @Test
    void eachWithMakesANewSetAndLeavesTheOldOneAsItIs() {
        PdfOptions shop = PdfOptions.DEFAULT.withPrinterDpi(203).withArabicIndicDigits(true);
        PdfOptions statement = shop.withCompactRows(true).withLetterheadOnEveryPage(true);

        assertEquals(203, shop.printerDpi());
        assertTrue(shop.arabicIndicDigits());
        assertFalse(shop.compactRows(), "الأصل ما اتغيرش");
        assertFalse(PdfOptions.DEFAULT.arabicIndicDigits());
        assertEquals(203, statement.printerDpi(), "النسخة الجديدة شايلة القديم");
        assertTrue(statement.compactRows());
        assertTrue(statement.letterheadOnEveryPage());

        assertEquals(shop, PdfOptions.DEFAULT.withArabicIndicDigits(true).withPrinterDpi(203), "الترتيب ما بيفرقش");
        assertEquals(shop.hashCode(), PdfOptions.DEFAULT.withArabicIndicDigits(true).withPrinterDpi(203).hashCode());
        assertNotEquals(shop, statement);
    }

    @Test
    void everyOptionIsKeptAsGiven() {
        PdfStyle style = PdfStyle.forPaper(Paper.A5).withGrid(false);
        LocalDateTime when = LocalDateTime.of(2026, 12, 2, 10, 30, 45);
        PdfOptions options = PdfOptions.DEFAULT.withStyle(style).withFailOnMissingGlyphs(false)
                .withPrintedOn(when).withPrintedBy("  أحمد ").withPageNumberStyle(PageNumberStyle.SLASH)
                .withPageNumbers(PageNumbers.ALWAYS).withPrePrinted(40).withTotalsFontSize(11).withTextScale(1.2f)
                .withLetterheadShown(false).withTitleShown(false).withSubtitleShown(false).withPdfA3(true);

        assertEquals(Optional.of(style), options.style());
        assertFalse(options.failOnMissingGlyphs());
        assertEquals(Optional.of(LocalDateTime.of(2026, 12, 2, 10, 30)), options.printedOn(), "لأقرب دقيقة");
        assertEquals(Optional.of("أحمد"), options.printedBy());
        assertEquals(PageNumberStyle.SLASH, options.pageNumberStyle());
        assertEquals(PageNumbers.ALWAYS, options.pageNumbers());
        assertTrue(options.prePrinted());
        assertEquals(40f, options.prePrintedTopMm());
        assertEquals(11f, options.totalsFontSize());
        assertEquals(1.2f, options.textScale());
        assertFalse(options.letterheadShown());
        assertFalse(options.titleShown());
        assertFalse(options.subtitleShown());
        assertTrue(options.pdfA3());

        assertFalse(options.withPlainPaper().prePrinted(), "الورق العادي بيلغي المطبوع");
        assertEquals(Optional.empty(), options.withPrintedBy(" ").printedBy(), "اسم فاضي = من غير اسم");
        assertEquals(Optional.empty(), options.withStyle(null).style(), "null = شكل الورقة تاني");
    }

    @Test
    void aValueOutOfRangeIsRefused() {
        PdfOptions options = PdfOptions.DEFAULT;
        assertThrows(IllegalArgumentException.class, () -> options.withPrinterDpi(71));
        assertThrows(IllegalArgumentException.class, () -> options.withPrinterDpi(2401));
        assertEquals(0, options.withPrinterDpi(203).withPrinterDpi(0).printerDpi(), "صفر = من غير دقة");
        assertThrows(IllegalArgumentException.class, () -> options.withTotalsFontSize(3));
        assertThrows(IllegalArgumentException.class, () -> options.withTotalsFontSize(73));
        assertThrows(IllegalArgumentException.class, () -> options.withTextScale(ReportLook.MIN_TEXT_SCALE - 0.01f));
        assertThrows(IllegalArgumentException.class, () -> options.withTextScale(ReportLook.MAX_TEXT_SCALE + 0.01f));
        assertThrows(IllegalArgumentException.class, () -> options.withPrePrinted(-1));
        assertThrows(IllegalArgumentException.class, () -> options.withPrePrinted(Float.POSITIVE_INFINITY));
        assertThrows(NullPointerException.class, () -> options.withPageNumbers(null));
        assertThrows(NullPointerException.class, () -> options.withPageNumberStyle(null));
    }

    @Test
    void aDocumentReplacesItsOptionsOrChangesSomeOfThem() {
        PdfOptions shop = PdfOptions.DEFAULT.withPrinterDpi(203).withArabicIndicDigits(true);
        PdfDocument document = PdfDocument.rtl(Paper.ROLL_80).options(shop);
        assertSame(shop, document.options());

        document.options(o -> o.withCompactRows(true));
        assertEquals(shop.withCompactRows(true), document.options(), "خيار زيادة، والباقي زي ما هو");

        document.options(PdfOptions.DEFAULT);
        assertEquals(PdfOptions.DEFAULT, document.options(), "options(PdfOptions) بيحط مكانهم");
        assertThrows(NullPointerException.class, () -> document.options((PdfOptions) null));
    }

    @Test
    void oneSetServesSeveralDocuments() throws Exception {
        PdfOptions shop = PdfOptions.DEFAULT.withArabicIndicDigits(true).withPageNumbers(PageNumbers.NONE);
        PdfDocument first = PdfDocument.rtl(Paper.A5).options(shop).title("فاتورة 12");
        PdfDocument second = PdfDocument.rtl(Paper.A5).options(shop).title("فاتورة 13");
        second.options(o -> o.withCompactRows(true));

        assertSame(shop, first.options(), "تغيير مستند ما بيغيرش التاني");
        assertTrue(Glyphs.of(first.toBytes()).drawn("١٢", 1), "الأرقام العربية من الخيارات المشتركة");
        assertTrue(Glyphs.of(second.toBytes()).drawn("١٣", 1));
    }

    @Test
    void theStyleOfThePaperIsUsedWithoutOne() {
        PdfDocument document = PdfDocument.ltr(Paper.A5);
        assertEquals(PdfStyle.forPaper(Paper.A5), document.resolvedStyle());
        PdfStyle own = PdfStyle.forPaper(Paper.A4).withStripes(true);
        document.options(o -> o.withStyle(own).withTextScale(1f));
        assertEquals(own, document.resolvedStyle());
        document.options(o -> o.withStyle(null));
        assertEquals(PdfStyle.forPaper(Paper.A5), document.resolvedStyle(), "رجع لشكل الورقة");
    }

    @Test
    void theLookOfTheShopKeepsTheOptionsThatAreNotItsOwn() {
        PdfDocument document = PdfDocument.rtl(Paper.ROLL_80)
                .options(o -> o.withPrinterDpi(203).withPdfA3(true).withArabicIndicDigits(true)
                        .withLetterheadOnEveryPage(true).withFailOnMissingGlyphs(false));
        ReportLook look = ReportLook.DEFAULT.withTextScale(1.2f).withCompactRows(true).withPrePrinted(30)
                .withPageNumbers(PageNumberStyle.SLASH).withPrintedLine(false, true);

        look.applyTo(document, "أحمد");

        PdfOptions options = document.options();
        assertEquals(203, options.printerDpi(), "دقة الطابعة من البرنامج");
        assertTrue(options.pdfA3());
        assertTrue(options.arabicIndicDigits());
        assertTrue(options.letterheadOnEveryPage());
        assertFalse(options.failOnMissingGlyphs());
        assertEquals(1.2f, options.textScale(), "والشكل من المحل");
        assertTrue(options.compactRows());
        assertEquals(30f, options.prePrintedTopMm());
        assertEquals(PageNumberStyle.SLASH, options.pageNumberStyle());
        assertEquals(Optional.of("أحمد"), options.printedBy());
        assertEquals(Optional.empty(), options.printedOn());
        assertTrue(options.style().isPresent(), "شكل بألوان المحل");

        look.withReportParts(false, true, false).applyToReport(document, null);
        assertFalse(document.options().letterheadShown());
        assertTrue(document.options().titleShown());
        assertFalse(document.options().subtitleShown());
        assertEquals(203, document.options().printerDpi(), "والتقرير كمان ما بيلمسش دقة الطابعة");
    }
}
