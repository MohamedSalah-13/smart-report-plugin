package com.smart.report.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** شكل التقرير اللي المحل بيختاره مرة ({@link ReportLook}) وأجزاؤه في {@link PdfDocument} و {@link PdfStyle}. */
class ReportLookTest {

    private static final float MM = 72f / 25.4f;
    private static final LocalDateTime WHEN = LocalDateTime.of(2026, 11, 28, 10, 30, 45);

    private static String text(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document).replace(String.valueOf((char) 13), "");
        }
    }

    private static int pages(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return document.getNumberOfPages();
        }
    }

    private static PdfTable table(int rows) {
        PdfTable table = PdfTable.create().column("Item", 3).column("Amount", 2, Align.END);
        for (int i = 0; i < rows; i++) {
            table.row("row" + i, "5.00");
        }
        return table.totals("Total", "99.00");
    }

    @Test
    void aColorSetPaintsTheHeaderBand() throws Exception {
        byte[] pdf = PdfDocument.ltr(Paper.A4).options(o -> o.withStyle(PdfStyle.standard().withColorSet(ColorSet.NAVY)))
                .table(table(3)).toBytes();
        Glyphs.Glyph header = Glyphs.of(pdf).first("Item");
        BufferedImage page;
        try (PDDocument document = Loader.loadPDF(pdf)) {
            page = new PDFRenderer(document).renderImageWithDPI(0, 72, ImageType.RGB);
        }
        Color band = new Color(page.getRGB(Math.round(header.x()) - 3, Math.round(header.y()) - 3));
        assertEquals(new Color(ColorSet.NAVY.headerFill()), band);
        PdfStyle navy = PdfStyle.standard().withColorSet(ColorSet.NAVY);
        assertEquals(ColorSet.NAVY.headerText(), navy.headerText());
        assertEquals(ColorSet.NAVY.totalsFill(), navy.totalsFill());
        assertEquals(PdfStyle.standard().bodySize(), navy.bodySize(), "الأحجام زي ما هي");
        assertEquals(PdfStyle.standard(), PdfStyle.standard().withColorSet(ColorSet.GREY), "الرمادي هو الافتراضي");
    }

    @Test
    void thePrintedLineSitsUnderTheTitle() throws Exception {
        byte[] pdf = PdfDocument.ltr(Paper.A4).title("Invoice").options(o -> o.withPrintedOn(WHEN).withPrintedBy("Ahmed"))
                .table(table(2)).toBytes();
        assertTrue(text(pdf).contains("Printed on 2026-11-28 10:30 by Ahmed"), text(pdf));
        Glyphs glyphs = Glyphs.of(pdf);
        assertTrue(glyphs.first("Printed").y() > glyphs.first("Invoice").y());
        assertTrue(glyphs.first("Printed").y() < glyphs.first("Item").y());

        assertTrue(text(PdfDocument.ltr(Paper.A4).title("x").options(o -> o.withPrintedBy("Mona")).toBytes()).contains("By Mona"));
        assertTrue(text(PdfDocument.ltr(Paper.A4).title("x").options(o -> o.withPrintedOn(WHEN)).toBytes())
                .contains("Printed on 2026-11-28 10:30"));
        String arabic = text(PdfDocument.rtl(Paper.A4).title("فاتورة").options(o -> o.withPrintedOn(WHEN).withPrintedBy("أحمد")).toBytes());
        assertTrue(arabic.contains("بواسطة"), arabic);
        // من غير عنوان السطر في أول المستند.
        byte[] untitled = PdfDocument.ltr(Paper.A4).options(o -> o.withPrintedBy("Mona")).table(table(1)).toBytes();
        assertTrue(Glyphs.of(untitled).first("Mona").y() < Glyphs.of(untitled).first("Item").y());
    }

    @Test
    void pageNumbersAsOneSlashThree() throws Exception {
        String text = text(PdfDocument.ltr(Paper.A5).options(o -> o.withPageNumberStyle(PageNumberStyle.SLASH)).table(table(120))
                .toBytes());
        assertTrue(text.contains("1 / "), text);
        assertFalse(text.contains("Page 1 of"));
        assertTrue(text(PdfDocument.ltr(Paper.A5).table(table(120)).toBytes()).contains("Page 1 of"));
    }

    /** الورق المطبوع: الترويسة ما بتترسمش، والمحتوى بيبدأ تحت المسافة في كل صفحة. */
    @Test
    void prePrintedPaperLeavesTheTopForTheLetterhead() throws Exception {
        byte[] plain = PdfDocument.ltr(Paper.A4).table(table(150)).toBytes();
        byte[] printed = PdfDocument.ltr(Paper.A4).letterhead("Shop name", "Street 1").logo(null)
                .options(o -> o.withPrePrinted(40)).table(table(150)).toBytes();
        String text = text(printed);
        assertFalse(text.contains("Shop name"), text);
        Glyphs before = Glyphs.of(plain);
        Glyphs after = Glyphs.of(printed);
        assertEquals(before.first("Item", 1).y() + 40 * MM, after.first("Item", 1).y(), 0.5f);
        assertEquals(before.first("Item", 2).y() + 40 * MM, after.first("Item", 2).y(), 0.5f, "كل صفحة");
        assertTrue(pages(printed) >= pages(plain));

        byte[] back = PdfDocument.ltr(Paper.A4).letterhead("Shop name").options(o -> o.withPrePrinted(40).withPlainPaper()).title("x").toBytes();
        assertTrue(text(back).contains("Shop name"));
        assertThrows(IllegalArgumentException.class, () -> PdfDocument.ltr(Paper.A4).options(o -> o.withPrePrinted(-1)));
    }

    @Test
    void theTotalsRowHasItsOwnSize() throws Exception {
        Glyphs normal = Glyphs.of(PdfDocument.ltr(Paper.A4).table(table(2)).toBytes());
        Glyphs bigger = Glyphs.of(PdfDocument.ltr(Paper.A4).options(o -> o.withTotalsFontSize(15)).table(table(2)).toBytes());
        float ratio = bigger.first("Total").width() / normal.first("Total").width();
        assertEquals(15f / PdfStyle.standard().bodySize(), ratio, 0.05f);
        assertEquals(normal.first("row0").width(), bigger.first("row0").width(), 0.01f, "الصفوف زي ما هي");
        assertThrows(IllegalArgumentException.class, () -> PdfDocument.ltr(Paper.A4).options(o -> o.withTotalsFontSize(3)));
    }

    /** 300 صف: الصفوف المضغوطة بتاخد صفحات أقل، والمسافة بين صف وصف أصغر، والخط نفسه. */
    @Test
    void compactRowsFitMoreOnAPage() throws Exception {
        byte[] normal = PdfDocument.ltr(Paper.A4).table(table(300)).toBytes();
        byte[] compact = PdfDocument.ltr(Paper.A4).table(table(300)).options(o -> o.withCompactRows(true)).toBytes();
        assertEquals(9, pages(normal));
        assertEquals(7, pages(compact));

        Glyphs before = Glyphs.of(normal);
        Glyphs after = Glyphs.of(compact);
        float pitch = before.first("row1").y() - before.first("row0").y();
        float tighter = after.first("row1").y() - after.first("row0").y();
        float size = PdfStyle.standard().bodySize();
        assertEquals(size * 1.45f + 6, Math.abs(pitch), 0.1f);
        assertEquals(size * 1.3f + 3, Math.abs(tighter), 0.1f);
        assertEquals(before.first("row0").width(), after.first("row0").width(), 0.01f, "الخط زي ما هو");
        assertEquals(pages(compact), pages(ReportLook.DEFAULT.withCompactRows(true)
                .applyTo(PdfDocument.ltr(Paper.A4).table(table(300)), null).toBytes()));
    }

    /** خلية ملفوفة على أكتر من سطر في صف مضغوط: السطور بينها مسافة السطر، والصف التالي تحت آخر سطر. */
    @Test
    void aWrappedCellKeepsItsLinesApartWhenCompact() throws Exception {
        PdfTable table = PdfTable.create().column("Item", 1).column("Amount", 3, Align.END)
                .row("FIRST galvanised steel nails for concrete, the large size LAST", "5.00").row("Hammer", "7.00");
        Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A5).table(table).options(o -> o.withCompactRows(true)).toBytes());
        float first = glyphs.first("FIRST").y();
        float last = glyphs.first("LAST").y();
        float line = PdfStyle.forPaper(Paper.A5).bodySize() * 1.3f;
        float lines = (last - first) / line;
        assertTrue(lines >= 1, "اتلفّت على سطرين على الأقل: " + first + " / " + last);
        assertEquals(Math.rint(lines), lines, 0.02f, "مضاعفات مسافة السطر");
        assertEquals(line + 3, glyphs.first("Hammer").y() - last, 0.1f, "الصف التالي تحت آخر سطر");
    }

    private static PdfDocument report() {
        return PdfDocument.ltr(Paper.A4).letterhead("Shop name", "Address line").title("Sales report")
                .subtitle("From 2026-11-01").table(table(3)).footer("Made by the program");
    }

    /** المحل بيختار اللي التقرير بيعرضه: الجزء المقفول ما بيترسمش مع إن البرنامج ضافه، والجدول بيطلع مكانه. */
    @Test
    void aReportShowsWhatTheShopChose() throws Exception {
        String all = text(ReportLook.DEFAULT.applyToReport(report(), null).toBytes());
        for (String part : new String[]{"Shop name", "Address line", "Sales report", "From 2026-11-01",
                "Made by the program"}) {
            assertTrue(all.contains(part), part);
        }

        ReportLook bare = ReportLook.DEFAULT.withReportParts(false, false, false).withClosingLine(false, "ignored");
        byte[] pdf = bare.applyToReport(report(), null).toBytes();
        String none = text(pdf);
        for (String part : new String[]{"Shop name", "Address line", "Sales report", "From 2026-11-01",
                "Made by the program", "ignored"}) {
            assertFalse(none.contains(part), part);
        }
        assertTrue(none.contains("row0"));
        float full = Glyphs.of(ReportLook.DEFAULT.applyToReport(report(), null).toBytes()).first("Item").y();
        float top = Glyphs.of(pdf).first("Item").y();
        assertTrue(top < full - 40, "الجدول طلع مكان الترويسة والعنوان: " + top + " / " + full);
        try (PDDocument document = Loader.loadPDF(pdf)) {
            assertEquals("Sales report", document.getDocumentInformation().getTitle(), "اسم الملف ومهمة الطباعة");
        }

        String onlyTitle = text(ReportLook.DEFAULT.withReportParts(false, true, false)
                .applyToReport(report(), null).toBytes());
        assertTrue(onlyTitle.contains("Sales report"));
        assertFalse(onlyTitle.contains("Shop name") || onlyTitle.contains("From 2026-11-01"));
    }

    /** جملة المحل بتاخد مكان جملة البرنامج، والفاضية بتسيب جملة البرنامج. */
    @Test
    void theClosingLineIsTheShopsOwn() throws Exception {
        String own = text(ReportLook.DEFAULT.withClosingLine(true, "Thank you;\n come   again")
                .applyToReport(report(), null).toBytes());
        assertTrue(own.contains("Thank you, come again"), own);
        assertFalse(own.contains("Made by the program"));
        assertTrue(text(ReportLook.DEFAULT.withClosingLine(true, "  ").applyToReport(report(), null).toBytes())
                .contains("Made by the program"));
        assertEquals(ReportLook.MAX_CLOSING_TEXT, ReportLook.DEFAULT.withClosingLine(true, "x".repeat(400))
                .closingText().length());
    }

    /** الفاتورة والسند بياخدوا applyTo: مفاتيح التقرير ما بتلمسهمش. والسطر المطبوع بيفضل لو العنوان مخفي. */
    @Test
    void anInvoiceKeepsItsTitleAndLetterhead() throws Exception {
        ReportLook bare = ReportLook.DEFAULT.withReportParts(false, false, false).withClosingLine(false, "")
                .withPrintedLine(false, true);
        String invoice = text(bare.applyTo(report(), "Omar").toBytes());
        for (String part : new String[]{"Shop name", "Sales report", "From 2026-11-01", "Made by the program"}) {
            assertTrue(invoice.contains(part), part);
        }
        String hidden = text(bare.applyToReport(report(), "Omar").toBytes());
        assertTrue(hidden.contains("Omar"), "السطر المطبوع في أول التقرير: " + hidden);
        assertTrue(text(report().options(o -> o.withTitleShown(false).withLetterheadShown(false)).toBytes()).contains("From 2026-11-01"));
    }

    /** عينة التقرير للمعاينة الحية بتتبع اختيارات التقرير، وعينة الفاتورة لأ. */
    @Test
    void theReportSampleFollowsTheReportChoices() throws Exception {
        String all = text(ReportLook.DEFAULT.sampleReport(Paper.A4, false, null).toBytes());
        assertTrue(all.contains("Shop name") && all.contains("Sales report") && all.contains("From 2026-11-01")
                && all.contains("made by the program"), all);
        ReportLook chosen = ReportLook.DEFAULT.withReportParts(false, false, false).withClosingLine(true, "Thank you");
        String shown = text(chosen.sampleReport(Paper.A4, false, null).toBytes());
        assertFalse(shown.contains("Shop name") || shown.contains("Sales report") || shown.contains("From 2026"), shown);
        assertTrue(shown.contains("Thank you") && shown.contains("Customer 1"), shown);
        assertTrue(text(chosen.sample(Paper.A4, false, null).toBytes()).contains("Shop name"), "الفاتورة زي ما هي");
        assertTrue(pages(chosen.sampleReport(Paper.ROLL_80, true, "أحمد").toBytes()) == 1);
    }

    @Test
    void theReportPartsAreStoredOnlyWhenChanged() {
        assertFalse(ReportLook.DEFAULT.encode().matches(".*(rletterhead|rtitle|rsubtitle|closing).*"));
        ReportLook look = ReportLook.DEFAULT.withReportParts(false, true, false)
                .withClosingLine(true, "شكرا لتعاملكم = Thank You").withCompactRows(true);
        assertTrue(look.encode().endsWith(";rletterhead=false;rsubtitle=false;closingtext=شكرا لتعاملكم = Thank You"),
                look.encode());
        assertEquals(look, ReportLook.decode(look.encode()));
        assertEquals("شكرا لتعاملكم = Thank You", ReportLook.decode(look.encode()).closingText(), "بحروفه");
        ReportLook off = ReportLook.DEFAULT.withClosingLine(false, "");
        assertEquals(off, ReportLook.decode(off.encode()));
        assertFalse(off.closingLine());
        assertFalse(look.withTextScale(1.2f).withBaseColor(0x112233).withGrid(false).reportLetterhead(), "باقي الاختيارات");
        assertTrue(ReportLook.decode("rtitle=maybe").reportTitle());
    }

    @Test
    void compactRowsAreStoredOnlyWhenSet() {
        assertFalse(ReportLook.DEFAULT.encode().contains("compact"));
        ReportLook look = ReportLook.DEFAULT.withCompactRows(true).withBaseColor(0x112233).withTextScale(0.9f);
        assertTrue(look.encode().endsWith(";compact=true"), look.encode());
        assertEquals(look, ReportLook.decode(look.encode()));
        assertTrue(look.withGrid(false).withColorSet(ColorSet.NAVY).withTextScale(1f).compactRows(), "باقي الاختيارات");
        assertFalse(ReportLook.decode("compact=maybe").compactRows());
    }

    /** كل مجموعة جاهزة، وأي لون للبرنامج فاتح أو غامق: النص يتقري على خلفيته. */
    @Test
    void everyColourStaysReadable() {
        for (ColorSet set : ColorSet.values()) {
            PdfStyle style = PdfStyle.standard().withColorSet(set);
            assertTrue(PdfStyle.contrast(style.headerText(), style.headerFill()) >= PdfStyle.READABLE, set.name());
            assertTrue(PdfStyle.contrast(style.totalsText(), style.totalsFill()) >= PdfStyle.READABLE, set.name());
        }
        for (int base : new int[]{0x000000, 0xFFFFFF, 0xFFE600, 0x0A4A3B, 0xE91E63, 0x7FDBFF, 0x808080, 0x1F6FB5}) {
            PdfStyle style = PdfStyle.standard().withBaseColor(base);
            String name = String.format("#%06x", base);
            assertEquals(base, style.headerFill(), name);
            // رأس الجدول باللون نفسه وخطه عريض: الأوضح من الأبيض والغامق، و3 حد الخط الكبير.
            assertTrue(PdfStyle.contrast(style.headerText(), style.headerFill()) >= 3f, name);
            assertTrue(PdfStyle.contrast(style.totalsText(), style.totalsFill()) >= PdfStyle.READABLE, name);
            assertTrue(PdfStyle.contrast(style.accentColor(), 0xFFFFFF) >= 3f, name + " الخط تحت الترويسة");
            assertTrue(PdfStyle.contrast(style.stripeFill(), 0xFFFFFF) < 1.3f, name + " الصف المظلل فاتح");
        }
        assertEquals(0xFFFFFF, PdfStyle.standard().withBaseColor(0x0A4A3B).headerText(), "غامق: نص أبيض");
        assertEquals(0x0A4A3B, PdfStyle.standard().withBaseColor(0x0A4A3B).accentColor(), "اللون نفسه ما دام يتقري");
        assertEquals(21f, PdfStyle.contrast(0x000000, 0xFFFFFF), 0.01f);
        assertEquals(0x808080, PdfStyle.mix(0x000000, 0xFFFFFF, 0.5f));
        assertThrows(IllegalArgumentException.class, () -> PdfStyle.standard().withBaseColor(-1));
        assertThrows(IllegalArgumentException.class, () -> PdfStyle.standard().withBaseColor(0x1000000));
    }

    /** لون البرنامج بيتحفظ «#rrggbb»، واختيار مجموعة بعده بيلغيه. */
    @Test
    void aColourOfTheProgramsOwnIsStoredAndApplied() {
        ReportLook look = ReportLook.DEFAULT.withBaseColor(0x0A4A3B).withStripes(true);
        assertTrue(look.encode().startsWith("colors=#0a4a3b;"), look.encode());
        assertEquals(look, ReportLook.decode(look.encode()));
        assertEquals(0x0A4A3B, look.baseColor().orElseThrow());
        assertEquals(0x0A4A3B, look.applyTo(PdfDocument.ltr(Paper.A4), null).resolvedStyle().headerFill());
        assertEquals(0x0A4A3B, look.withTextScale(1.2f).withGrid(false).baseColor().orElseThrow(), "باقي الاختيارات");

        ReportLook afterASet = ReportLook.DEFAULT.withColorSet(ColorSet.NAVY).withBaseColor(0x0A4A3B);
        assertEquals(afterASet, ReportLook.decode(afterASet.encode()), "المجموعة السابقة ما بتفضلش");
        assertEquals(ColorSet.GREY, afterASet.colorSet());
        assertEquals(ReportLook.DEFAULT.withBaseColor(0x0A4A3B), afterASet);

        ReportLook set = look.withColorSet(ColorSet.BLUE);
        assertTrue(set.baseColor().isEmpty());
        assertEquals(ColorSet.BLUE.headerFill(), set.applyTo(PdfDocument.ltr(Paper.A4), null).resolvedStyle().headerFill());
        assertEquals(set, ReportLook.decode("colors=blue;stripes=true"));
        assertTrue(ReportLook.DEFAULT.baseColor().isEmpty());
        assertEquals(ReportLook.DEFAULT, ReportLook.decode("colors=#12"), "لون ما يتقريش: الافتراضي");
        assertEquals(ReportLook.DEFAULT.withBaseColor(0xABCDEF), ReportLook.decode("COLORS = #ABCDEF"));
        assertEquals(ReportLook.DEFAULT.withColorSet(ColorSet.PURPLE), ReportLook.decode("colors=purple"));
        assertEquals(ReportLook.DEFAULT.withColorSet(ColorSet.CHARCOAL), ReportLook.decode("colors=charcoal"));
        assertThrows(IllegalArgumentException.class, () -> ReportLook.DEFAULT.withBaseColor(-5));
    }

    /** كل النص بيكبر بنفس النسبة: العنوان والصفوف ورأس الجدول، وحجم الإجمالي بالنقطة زي ما هو. */
    @Test
    void theTextScaleEnlargesEveryPart() throws Exception {
        Glyphs normal = Glyphs.of(PdfDocument.ltr(Paper.A4).title("Bill").options(o -> o.withTotalsFontSize(12)).table(table(2)).toBytes());
        Glyphs larger = Glyphs.of(PdfDocument.ltr(Paper.A4).title("Bill").options(o -> o.withTotalsFontSize(12)).table(table(2))
                .options(o -> o.withTextScale(1.3f)).toBytes());
        for (String word : new String[]{"Bill", "row0", "Item"}) {
            assertEquals(1.3f, larger.first(word).width() / normal.first(word).width(), 0.02f, word);
        }
        assertEquals(normal.first("Total").width(), larger.first("Total").width(), 0.01f, "بالنقطة");

        Glyphs smaller = Glyphs.of(PdfDocument.ltr(Paper.A4).title("Bill").table(table(2)).options(o -> o.withTextScale(0.8f)).toBytes());
        assertEquals(0.8f, smaller.first("row0").width() / normal.first("row0").width(), 0.02f);
        assertThrows(IllegalArgumentException.class, () -> PdfDocument.ltr(Paper.A4).options(o -> o.withTextScale(0.5f)));
        assertThrows(IllegalArgumentException.class, () -> PdfDocument.ltr(Paper.A4).options(o -> o.withTextScale(2f)));
        assertThrows(IllegalArgumentException.class, () -> PdfDocument.ltr(Paper.A4).options(o -> o.withTextScale(Float.NaN)));
    }

    /** النسبة فوق شكل المستند نفسه، فالفاتورة الجاهزة والإيصال على اللفة بيتبعوها حتى لو كل واحد له style. */
    @Test
    void theTextScaleReachesTheReadyDocumentsAndTheRoll() throws Exception {
        ReportLook look = ReportLook.DEFAULT.withTextScale(1.25f);
        for (Paper paper : new Paper[]{Paper.A4, Paper.ROLL_80, Paper.ROLL_58}) {
            Invoice invoice = Invoice.builder(false).letterhead("Shop").title("Invoice").number("7")
                    .line(InvoiceLine.of("Hammer", "1", "85.00", "85.00")).grandTotal("Net", "85.00").build();
            Glyphs normal = Glyphs.of(invoice.toPdf(paper, InvoiceLayout.DETAILED).toBytes());
            Glyphs larger = Glyphs.of(invoice.toPdf(paper, InvoiceLayout.DETAILED).options(o -> o.withTextScale(look.textScale())).toBytes());
            assertEquals(1.25f, larger.first("Hammer").width() / normal.first("Hammer").width(), 0.02f, paper.name());
        }
        Glyphs plain = Glyphs.of(ReportLook.DEFAULT.applyTo(PdfDocument.ltr(Paper.ROLL_80).table(table(2)), null)
                .toBytes());
        Glyphs scaled = Glyphs.of(look.applyTo(PdfDocument.ltr(Paper.ROLL_80).table(table(2)), null).toBytes());
        assertEquals(1.25f, scaled.first("row0").width() / plain.first("row0").width(), 0.02f);
    }

    /** أصغر نسبة على أصغر ورق ما بتنزلش عن أصغر خط يتقري. */
    @Test
    void theTextScaleNeverGoesBelowTheSmallestSize() {
        PdfStyle style = PdfDocument.ltr(Paper.ROLL_58).options(o -> o.withTextScale(ReportLook.MIN_TEXT_SCALE)).resolvedStyle();
        assertEquals(PdfStyle.MIN_FONT_SIZE, style.smallSize(), 0.001f);
        assertTrue(style.bodySize() >= PdfStyle.MIN_FONT_SIZE);
    }

    @Test
    void theTextScaleIsStoredOnlyWhenSet() {
        assertFalse(ReportLook.DEFAULT.encode().contains("scale"), "النص المحفوظ قبل كده ما بيتغيرش");
        ReportLook look = ReportLook.DEFAULT.withColorSet(ColorSet.NAVY).withTextScale(1.15f);
        assertTrue(look.encode().endsWith(";scale=1.15"), look.encode());
        assertEquals(look, ReportLook.decode(look.encode()));
        assertEquals(1f, ReportLook.decode("scale=9").textScale());
        assertEquals(1f, ReportLook.decode("scale=big").textScale());
        assertEquals(0.9f, ReportLook.decode("SCALE = 0.9").textScale());
        assertEquals(1.2f, look.withTextScale(1.2f).withGrid(false).withPrePrinted(10).textScale(), "باقي الاختيارات");
        assertThrows(IllegalArgumentException.class, () -> ReportLook.DEFAULT.withTextScale(1.7f));
    }

    @Test
    void theCodecRoundTrips() {
        ReportLook look = ReportLook.DEFAULT.withColorSet(ColorSet.MAROON).withInkSaver(true).withGrid(false)
                .withStripes(true).withPageNumbers(PageNumberStyle.SLASH).withPrintedLine(true, false)
                .withPrePrinted(37.5f).withTotalsFontSize(12);
        assertEquals("colors=maroon;ink=true;grid=false;stripes=true;numbers=slash;date=true;user=false;"
                + "preprinted=37.5;totals=12", look.encode());
        assertEquals(look, ReportLook.decode(look.encode()));
        assertEquals(ReportLook.DEFAULT, ReportLook.decode(ReportLook.DEFAULT.encode()));
        assertEquals(ReportLook.DEFAULT.withPlainPaper(), ReportLook.decode("preprinted=off"));
    }

    /** نسخة تانية كتبت حاجة: كل جزء ما يتقريش بياخد الافتراضي، والطباعة ما بتقفش. */
    @Test
    void theCodecReadsTolerantly() {
        assertEquals(ReportLook.DEFAULT, ReportLook.decode(null));
        assertEquals(ReportLook.DEFAULT, ReportLook.decode(""));
        assertEquals(ReportLook.DEFAULT, ReportLook.decode("{json:true}"));
        assertEquals(ReportLook.DEFAULT.withColorSet(ColorSet.TEAL),
                ReportLook.decode("colors=TEAL;numbers=roman;grid=maybe;totals=500;preprinted=-4;shadow=on"));
        assertEquals(ReportLook.DEFAULT.withPrePrinted(30), ReportLook.decode(" PREPRINTED = 30 ; totals = x "));
        assertEquals(ReportLook.DEFAULT, ReportLook.decode("preprinted=999"));
    }

    @Test
    void applyToSetsEveryPart() throws Exception {
        ReportLook look = ReportLook.DEFAULT.withColorSet(ColorSet.GREEN).withPageNumbers(PageNumberStyle.SLASH)
                .withPrintedLine(false, true).withPrePrinted(20);
        PdfDocument document = look.applyTo(PdfDocument.ltr(Paper.A5).letterhead("Shop").title("Bill")
                .table(table(120)), "Omar");
        assertEquals(ColorSet.GREEN.headerFill(), document.resolvedStyle().headerFill());
        assertEquals(PdfStyle.forPaper(Paper.A5).bodySize(), document.resolvedStyle().bodySize(), "مقاس الورقة");
        String text = text(document.toBytes());
        assertTrue(text.contains("By Omar"), text);
        assertTrue(text.contains("1 / "), text);
        assertFalse(text.contains("Shop"));
        assertEquals(0xFFFFFF, ReportLook.DEFAULT.withInkSaver(true).applyTo(PdfDocument.ltr(Paper.A4), null)
                .resolvedStyle().headerFill(), "توفير الحبر فوق الألوان");
    }

    @Test
    void aSampleForALivePreview() throws Exception {
        ReportLook look = ReportLook.DEFAULT.withColorSet(ColorSet.NAVY).withPrintedLine(true, true);
        byte[] a4 = look.sample(Paper.A4, true, "أحمد").toBytes();
        assertTrue(pages(a4) >= 2, "صفحتين عشان رقم الصفحة يبان");
        assertTrue(text(a4).contains("أحمد"));
        assertEquals(1, pages(look.sample(Paper.ROLL_80, true, null).toBytes()));
    }

    @Test
    void badValuesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> ReportLook.DEFAULT.withPrePrinted(-1));
        assertThrows(IllegalArgumentException.class, () -> ReportLook.DEFAULT.withPrePrinted(201));
        assertThrows(IllegalArgumentException.class, () -> ReportLook.DEFAULT.withTotalsFontSize(100));
        assertThrows(NullPointerException.class, () -> ReportLook.DEFAULT.withColorSet(null));
    }

    /** في المستند العربي «1 / 3» بيفضل الأول على الشمال، مش «3 / 1». */
    @Test
    void slashPageNumbersReadLeftToRightInArabic() throws Exception {
        PdfTable table = PdfTable.create().column("اليوم").column("القيمة");
        for (int i = 0; i < 200; i++) {
            table.row("يوم", "5");
        }
        byte[] pdf = PdfDocument.rtl(Paper.A5).options(o -> o.withPageNumberStyle(PageNumberStyle.SLASH)).table(table).toBytes();
        int count = pages(pdf);
        assertTrue(count >= 2 && count <= 9, "one-digit page count: " + count);
        Glyphs glyphs = Glyphs.of(pdf);
        // آخر سطر في الصفحة الأولى هو رقم الصفحة: «1 / N».
        Glyphs.Glyph one = glyphs.first("1 / " + count, 1);
        assertTrue(one.x() < glyphs.last("1 / " + count).x(), "1 drawn before the total, left to right");
    }
}
