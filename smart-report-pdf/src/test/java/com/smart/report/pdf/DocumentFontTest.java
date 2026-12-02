package com.smart.report.pdf;

import com.smart.report.ReportException;
import com.smart.report.ReportRequest;
import com.smart.report.ReportService;
import com.smart.report.ReportType;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * خط لكل مستند، والخط الاحتياطي للرموز، والوضع الصارم للحرف الناقص. الخط اللي كل حرف اترسم بيه بيتقرا
 * من الملف نفسه (PDFBox بيدي خط كل حرف وهو بيستخرج النص)، مش من الإعدادات.
 *
 * <p>الخطوط المستخدمة موجودة على أي جهاز: Noto Naskh Arabic المضمَّن (العادي والعريض كخطين مختلفين)
 * و Liberation Sans اللي جوّه PDFBox.</p>
 */
class DocumentFontTest {

    /** حرف مرسوم وخطه. */
    record Drawn(String text, String font, float x) {
    }

    @AfterEach
    void restoreResolver() {
        PdfFontResolver.clearCache();
    }

    @Test
    void documentDrawsItsTextWithItsOwnFont() throws Exception {
        byte[] pdf = PdfDocument.ltr(Paper.A5).options(PdfOptions.DEFAULT.withFont(liberation())).title("Invoice").text("Total 120").toBytes();

        List<Drawn> glyphs = drawn(pdf);
        assertFalse(glyphs.isEmpty());
        for (Drawn glyph : glyphs) {
            assertTrue(glyph.font().contains("LiberationSans"), glyph.text() + " drawn with " + glyph.font());
        }
    }

    /** المستند اللي ما اتحدّدلوش خط بيرسم بالخط المضمَّن زي الأول: العادي للنص، والعريض للعنوان. */
    @Test
    void documentWithoutAFontKeepsTheBundledOne() throws Exception {
        byte[] pdf = PdfDocument.rtl(Paper.A5).title("فاتورة").text("رقم 120").toBytes();

        List<Drawn> glyphs = drawn(pdf);
        assertEquals("NotoNaskhArabic-Bold", fontName(fontOf(glyphs, "ﻓ"))); // فـ في العنوان
        assertEquals("NotoNaskhArabic-Regular", fontName(fontOf(glyphs, "1")));
    }

    /** خطوط مختلفة في نفس الـ JVM وفي نفس الوقت: كل مستند بخطه، والخط العام ما بيتغيرش. */
    @Test
    void documentsWithDifferentFontsDoNotTouchEachOther() throws Exception {
        PdfFont liberation = liberation();
        PdfFont notoBold = PdfFont.of(bundled("NotoNaskhArabic-Bold.ttf"));
        PdfFontResolver.Fonts global = PdfFontResolver.resolve();

        ExecutorService pool = Executors.newFixedThreadPool(4);
        try {
            List<Future<String>> fonts = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                PdfFont font = switch (i % 3) {
                    case 0 -> liberation;
                    case 1 -> notoBold;
                    default -> null;
                };
                fonts.add(pool.submit(() -> fontOf(drawn(PdfDocument.ltr(Paper.A5).options(o -> o.withFont(font))
                        .text("Total 120").toBytes()), "1")));
            }
            for (int i = 0; i < fonts.size(); i++) {
                String expected = switch (i % 3) {
                    case 0 -> "LiberationSans";
                    case 1 -> "NotoNaskhArabic-Bold";
                    default -> "NotoNaskhArabic-Regular";
                };
                assertEquals(expected, fontName(fonts.get(i).get()), "document " + i);
            }
        } finally {
            pool.shutdownNow();
        }
        assertSame(global, PdfFontResolver.resolve(), "الخط العام زي ما هو");
    }

    /** خط بملفين: النص العريض من الملف العريض. الملفين هنا مقلوبين عمدًا عشان الفرق يبان. */
    @Test
    void boldTextComesFromTheBoldFile(@TempDir Path dir) throws Exception {
        Path regular = Files.write(dir.resolve("regular.ttf"), bundled("NotoNaskhArabic-Bold.ttf"));
        Path bold = Files.write(dir.resolve("bold.ttf"), bundled("NotoNaskhArabic-Regular.ttf"));

        List<Drawn> glyphs = drawn(PdfDocument.rtl(Paper.A5).options(PdfOptions.DEFAULT.withFont(PdfFont.of(regular, bold)))
                .title("فاتورة").text("رقم 120").toBytes());
        assertEquals("NotoNaskhArabic-Regular", fontName(fontOf(glyphs, "ﻓ")));
        assertEquals("NotoNaskhArabic-Bold", fontName(fontOf(glyphs, "1")));

        // من غير ملف عريض: العنوان من الملف العادي (بتسميك مصطنع).
        glyphs = drawn(PdfDocument.rtl(Paper.A5).options(PdfOptions.DEFAULT.withFont(PdfFont.of(regular))).title("فاتورة").toBytes());
        assertEquals("NotoNaskhArabic-Bold", fontName(fontOf(glyphs, "ﻓ")));
    }

    /** خط المستند ما بيغيرش التشكيل ولا الاتجاه: الحروف متصلة، وأول الكلمة على اليمين. */
    @Test
    void arabicIsStillShapedAndRightToLeftInADocumentFont() throws Exception {
        PdfFont font = PdfFont.of(bundled("NotoNaskhArabic-Bold.ttf"));
        List<Drawn> glyphs = drawn(PdfDocument.rtl(Paper.A5).options(o -> o.withFont(font)).text("مرحبا 2026").toBytes());

        Drawn meem = glyph(glyphs, "ﻣ"); // م في أول الكلمة
        Drawn alef = glyph(glyphs, "ﺎ"); // ا في آخرها
        Drawn year = glyph(glyphs, "2");
        assertEquals("NotoNaskhArabic-Bold", fontName(meem.font()));
        assertTrue(meem.x() > alef.x(), "أول الكلمة على اليمين");
        assertTrue(alef.x() > year.x(), "والرقم بعدها على الشمال");
        assertTrue(glyphs.stream().noneMatch(glyph -> glyph.text().equals("م")), "مفيش حرف منفصل غير متشكّل");
    }

    /** ² و ³ و ½ و ± مش في Noto Naskh: بتترسم من Liberation Sans اللي جوّه PDFBox، على أي جهاز. */
    @Test
    void symbolsTheFontLacksComeFromLiberationSans() throws Exception {
        assertNotNull(PdfFontResolver.symbolFallback(), "PDFBox لازم يفضل فيه Liberation Sans");
        List<Drawn> glyphs = drawn(PdfDocument.rtl(Paper.A5).text("الحجم 12 م³ ± ½ و 4 م²").toBytes());

        for (String symbol : List.of("³", "±", "½", "²")) {
            assertEquals("LiberationSans", fontName(fontOf(glyphs, symbol)), symbol);
        }
        assertEquals("NotoNaskhArabic-Regular", fontName(fontOf(glyphs, "ﻡ")));
        assertTrue(glyphs.stream().noneMatch(glyph -> glyph.text().equals("?")), "ولا علامة استفهام");
    }

    @Test
    void missingCharacterIsPrintedAsQuestionMarkWhenTheDocumentAsksForIt() throws Exception {
        withoutSystemFont();
        byte[] pdf = PdfDocument.rtl(Paper.A5).options(o -> o.withFailOnMissingGlyphs(false)).text("رقم الصنف 中 12").toBytes();

        assertTrue(drawn(pdf).stream().anyMatch(glyph -> glyph.text().equals("?")));
    }

    @Test
    void strictModeNamesTheCharacterAndTheTextItIsIn() {
        withoutSystemFont();
        // من غير ما المستند يطلب: ده الافتراضي من 3.0.0
        PdfDocument document = PdfDocument.rtl(Paper.A5).title("فاتورة").text("رقم الصنف 中 12");

        MissingGlyphException thrown = assertThrows(MissingGlyphException.class, document::toBytes);
        assertEquals("中", thrown.character());
        assertEquals("رقم الصنف 中 12", thrown.text());
        String message = thrown.getMessage();
        assertTrue(message.contains("'中' (U+4E2D)"), message);
        assertTrue(message.contains("\"رقم الصنف 中 12\""), "النص زي ما اتكتب، مش بترتيب الرسم: " + message);
        assertTrue(message.contains("NotoNaskhArabic"), message);
        assertTrue(message.contains("failOnMissingGlyphs"), message);
    }

    /** خط مالوش صور الحروف العربية: الرسالة بتقول الحرف اللي اتكتب في النص، مش بس الصورة اللي اترسمت. */
    @Test
    void strictModeNamesTheArabicLetterBehindAShapedForm() throws Exception {
        withoutSystemFont();
        PdfDocument document = PdfDocument.rtl(Paper.A5).options(PdfOptions.DEFAULT.withFont(liberation()).withFailOnMissingGlyphs(true))
                .text("فاتورة");

        // أول حرف ناقص بترتيب الرسم، يعني من آخر الكلمة: ة (U+0629) في صورتها المنفصلة (U+FE93).
        MissingGlyphException thrown = assertThrows(MissingGlyphException.class, document::toBytes);
        assertEquals("ة", thrown.character(), "الحرف اللي المستخدم كتبه");
        String message = thrown.getMessage();
        assertTrue(message.contains("'ﺓ' (U+FE93, the shaped form of 'ة' U+0629)"), message);
        assertTrue(message.contains("\"فاتورة\""), message);
        assertTrue(message.contains("LiberationSans"), message);
    }

    @Test
    void strictModeDoesNotFailWhenAFallbackDrawsTheCharacter() throws Exception {
        assertTrue(PdfDocument.rtl(Paper.A5).options(o -> o.withFailOnMissingGlyphs(true)).text("12 م³").toBytes().length > 0);
    }

    /** كل مستند جاهز صارم من غير ما يطلب، والبرنامج يقدر يرجّع '?' على المستند اللي رجع له. */
    @TestFactory
    Stream<DynamicTest> everyReadyDocumentIsStrictUnlessTurnedOff() {
        String name = "صنف 中";
        Map<String, Supplier<PdfDocument>> documents = new LinkedHashMap<>();
        documents.put("invoice", () -> Invoice.builder(true).line(InvoiceLine.of(name, "1", "1.00", "1.00")).build()
                .toPdf(Paper.A4, InvoiceLayout.MODERN));
        documents.put("receipt", () -> Invoice.builder(true).line(InvoiceLine.of(name, "1", "1.00", "1.00")).build()
                .toPdf(Paper.ROLL_80, InvoiceLayout.MODERN));
        documents.put("statement", () -> AccountStatement.builder(true).line("d", name, "1.00", "", "1.00").build()
                .toPdf(Paper.A4));
        documents.put("financial statement", () -> FinancialStatement.builder(true).row(name, "1.00").build()
                .toPdf(Paper.A4));
        documents.put("shift report", () -> ShiftReport.builder(true).line(name, "1.00").build().toPdf(Paper.ROLL_80));
        documents.put("voucher", () -> Voucher.builder(true).purpose("وذلك عن", name).build().toPdf(Paper.A5));
        return documents.entrySet().stream().map(entry -> DynamicTest.dynamicTest(entry.getKey(), () -> {
            withoutSystemFont();
            assertEquals("中", assertThrows(MissingGlyphException.class,
                    () -> entry.getValue().get().toBytes()).character());
            assertTrue(drawn(entry.getValue().get().options(o -> o.withFailOnMissingGlyphs(false)).toBytes()).stream()
                    .anyMatch(glyph -> glyph.text().equals("?")));
        }));
    }

    /** كل جزء في المستند بيوقّفه، مش النص والجدول بس. */
    @TestFactory
    Stream<DynamicTest> everyPartOfADocumentIsStrict() {
        Map<String, UnaryOperator<PdfDocument>> parts = new LinkedHashMap<>();
        parts.put("letterhead", document -> document.letterhead("中"));
        parts.put("letterhead line", document -> document.letterhead("محل", "中"));
        parts.put("title", document -> document.title("中"));
        parts.put("subtitle", document -> document.subtitle("中"));
        parts.put("field", document -> document.field("中", "1"));
        parts.put("table header", document -> document.table(PdfTable.create().column("中", 1).row("1")));
        parts.put("table cell", document -> document.table(PdfTable.create().column("a", 1).row("中")));
        parts.put("summary", document -> document.summary("a", "中"));
        parts.put("summary total", document -> document.summaryTotal("a", "中"));
        parts.put("signatures", document -> document.signatures("中"));
        parts.put("footer", document -> document.footer("中"));
        parts.put("watermark", document -> document.watermark("中"));
        parts.put("printed by", document -> document.title("a").options(o -> o.withPrintedBy("中")));
        return parts.entrySet().stream().map(part -> DynamicTest.dynamicTest(part.getKey(), () -> {
            withoutSystemFont();
            PdfDocument document = part.getValue().apply(PdfDocument.rtl(Paper.A4).text("نص"));
            assertEquals("中", assertThrows(MissingGlyphException.class, document::toBytes).character());
        }));
    }

    @Test
    void labelsAreStrictUnlessTurnedOff() throws Exception {
        withoutSystemFont();
        PdfLabels.Item item = PdfLabels.Item.of("شاكوش 中", "85.00", "4006381333931");

        MissingGlyphException thrown = assertThrows(MissingGlyphException.class,
                () -> PdfLabels.roll(50, 30).add(item).toBytes());
        assertEquals("中", thrown.character());
        assertEquals("شاكوش 中", thrown.text());
        assertTrue(drawn(PdfLabels.roll(50, 30).failOnMissingGlyphs(false).add(item).toBytes()).stream()
                .anyMatch(glyph -> glyph.text().equals("?")));
    }

    /** في دفعة: الرسالة برقم المستند، والحرف في السبب. */
    @Test
    void inABatchTheCauseNamesTheCharacter() {
        withoutSystemFont();
        PdfBatch batch = PdfBatch.of(PdfDocument.rtl(Paper.A4).text("سليم"), PdfDocument.rtl(Paper.A4).text("中"));

        ReportException thrown = assertThrows(ReportException.class, batch::toBytes);
        assertTrue(thrown.getMessage().contains("Document 2 of 2"), thrown.getMessage());
        assertEquals("中", assertInstanceOf(MissingGlyphException.class, thrown.getCause()).character());
    }

    /** في التقرير العام بس false الصريحة هي اللي بتقفله؛ قيمة غلط ما تقفلوش في صمت. */
    @ParameterizedTest
    @CsvSource({"false, true", "FALSE, true", "' false ', true", "true, false", "no, false", "0, false", "'', false"})
    void genericReportPrintsQuestionMarksOnlyWhenToldFalse(String value, boolean printed) throws Exception {
        withoutSystemFont();
        ReportRequest<Row> request = ReportRequest.<Row>builder().data(List.of(new Row("中"))).addColumn("name", "a")
                .parameter(PdfReportProvider.FAIL_ON_MISSING_GLYPHS, value).build();
        if (printed) {
            assertTrue(drawn(ReportService.generate(ReportType.PDF, request)).stream()
                    .anyMatch(glyph -> glyph.text().equals("?")));
        } else {
            assertThrows(MissingGlyphException.class, () -> ReportService.generate(ReportType.PDF, request));
        }
    }

    @Test
    void genericReportTakesABooleanFalse() throws Exception {
        withoutSystemFont();
        ReportRequest<Row> request = ReportRequest.<Row>builder().data(List.of(new Row("中"))).addColumn("name", "a")
                .parameter(PdfReportProvider.FAIL_ON_MISSING_GLYPHS, false).build();
        assertTrue(drawn(ReportService.generate(ReportType.PDF, request)).stream()
                .anyMatch(glyph -> glyph.text().equals("?")));
    }

    /**
     * مسافة الخط ما يعرفهاش (منسوخة من Word أو صفحة ويب) أو محرف تحكم مش حرف ضاع: مكانه مسافة أو سطر جديد، في
     * المستند وفي الملصق (اسم الصنف فيه tab أو سطر جديد كان بيتطبع '?').
     */
    @ParameterizedTest
    @ValueSource(ints = {'\t', '\n', 0x0B, 0x0C, 0x7F, 0x85, 0xA0, 0x1680, 0x2009, 0x2028, 0x2029, 0x202F, 0x205F, 0x3000})
    void aSpaceNoFontKnowsIsASpaceAndNotAMissingCharacter(int space) throws Exception {
        withoutSystemFont();
        String text = "alpha" + Character.toString(space) + "beta";
        for (byte[] pdf : List.of(PdfDocument.ltr(Paper.A4).text(text).toBytes(),
                PdfDocument.rtl(Paper.A4).table(PdfTable.create().column("h", 1).row(text)).toBytes(),
                PdfLabels.roll(80, 40).rightToLeft(false).add(PdfLabels.Item.of(text, "1.00", "A1")).toBytes())) {
            List<Drawn> glyphs = drawn(pdf);
            assertTrue(glyphs.stream().noneMatch(glyph -> glyph.text().equals("?")), glyphs.toString());
            String words = glyphs.stream().map(Drawn::text).collect(Collectors.joining());
            assertTrue(words.contains("alpha") && words.contains("beta"), words);
            // سطر جديد في المستند بيبعدهم من غير مسافة مرسومة
            boolean newLine = space == '\n' || space == 0x2028 || space == 0x2029;
            assertTrue(newLine || !words.contains("alphabeta"), words);
        }
    }

    /** فاصل السطر U+2028 سطر جديد بجد، زي السطر الجديد العادي. */
    @Test
    void theUnicodeLineSeparatorStartsANewLine() throws Exception {
        List<Drawn> glyphs = drawn(PdfDocument.ltr(Paper.A4).text("alpha\u2028beta").toBytes());
        List<Drawn> newline = drawn(PdfDocument.ltr(Paper.A4).text("alpha\nbeta").toBytes());
        assertEquals(newline.toString(), glyphs.toString());
    }

    /** النص الطويل بيتقص في الرسالة حوالين الحرف. */
    @Test
    void longTextIsCutAroundTheMissingCharacter() {
        String text = "أ".repeat(200) + "中" + "ب".repeat(200);
        String excerpt = FontSet.excerpt(text, "中".codePointAt(0));

        assertTrue(excerpt.contains("中"), excerpt);
        assertTrue(excerpt.startsWith("…") && excerpt.endsWith("…"), excerpt);
        assertTrue(excerpt.length() < 90, excerpt);
        assertEquals("قصير", FontSet.excerpt("قصير", 'x'));
    }

    /** ① و ١ (العرض الكامل) حروف قايمة بذاتها: الاقتطاع حواليهم هم، مش حوالين أول "1" في النص. */
    @Test
    void excerptIsCentredOnTheCharacterItself() {
        for (String symbol : List.of("①", "１")) {
            String text = "1 " + "أ".repeat(200) + symbol + "ب".repeat(200);
            String excerpt = FontSet.excerpt(text, symbol.codePointAt(0));
            assertTrue(excerpt.contains(symbol) && excerpt.startsWith("…"), excerpt);
        }
        // الصورة العربية الجاهزة مش في النص المكتوب: الاقتطاع حوالين حرفها.
        String text = "x".repeat(200) + "ة" + "y".repeat(200);
        assertTrue(FontSet.excerpt(text, 0xFE93).contains("ة"));
    }

    /**
     * محارف ما لهاش شكل ما بتترسمش: الموبايل بيحط U+FE0F بعد ©، وكانت بتطلع "?©" — وفي الوضع الصارم كانت
     * هتوقّف المستند كله.
     */
    @Test
    void invisibleCharactersAreSkippedNotPrintedAsQuestionMarks() throws Exception {
        withoutSystemFont();
        String text = "العلامة ©️ 2026 a͏b c󠄁d";   // U+FE0F و U+034F و U+E0101

        List<Drawn> glyphs = drawn(PdfDocument.rtl(Paper.A5).text(text).toBytes());
        assertTrue(glyphs.stream().noneMatch(glyph -> glyph.text().equals("?")), glyphs.toString());
        glyph(glyphs, "©");
        assertTrue(PdfDocument.rtl(Paper.A5).options(o -> o.withFailOnMissingGlyphs(true)).text(text).toBytes().length > 0);
        assertTrue(FontSet.ignorable(0xFE0F) && FontSet.ignorable(0x200D) && FontSet.ignorable(0xE0001));
        assertFalse(FontSet.ignorable(0x0600), "علامة الرقم العربية (Cf) ليها شكل");
    }

    /**
     * خط مالوش حروف عربية مقبول، والعربي بيترسم من خط احتياطي مع تحذير مرة لكل خط؛ الوضع الصارم ما بيفشلش
     * عليه، لأن الحرف اترسم صح. خط النظام هنا Noto Naskh عشان الاختبار يبقى واحد على كل جهاز.
     */
    @Test
    @SuppressWarnings("unchecked")
    void arabicDrawnFromAFallbackIsAcceptedWithAWarning() throws Exception {
        Field fallback = PdfFontResolver.class.getDeclaredField("FALLBACK");
        fallback.setAccessible(true);
        ((AtomicReference<byte[]>) fallback.get(null)).set(bundled("NotoNaskhArabic-Regular.ttf"));
        FontSet.ARABIC_WARNED.remove("LiberationSans");

        byte[] pdf = PdfDocument.rtl(Paper.A5).options(PdfOptions.DEFAULT.withFont(liberation()).withFailOnMissingGlyphs(true))
                .text("فاتورة 120").toBytes();

        assertEquals("NotoNaskhArabic-Regular", fontName(fontOf(drawn(pdf), "ﻓ")));
        assertEquals("LiberationSans", fontName(fontOf(drawn(pdf), "1")));
        assertTrue(FontSet.ARABIC_WARNED.contains("LiberationSans"));
    }

    /** نفس الملف للعادي والعريض = خط واحد، والعريض بيتسمّك زي ما بيحصل من غير ملف عريض. */
    @Test
    void sameFileForRegularAndBoldFakesTheBold(@TempDir Path dir) throws Exception {
        Path file = Files.write(dir.resolve("font.ttf"), PdfFontResolver.symbolFallback());
        for (PdfFont font : List.of(PdfFont.of(file, file), PdfFont.of(file), PdfFont.of(Files.readAllBytes(file),
                Files.readAllBytes(file)))) {
            try (PDDocument pdf = new PDDocument(); FontSet fonts = FontSet.load(pdf, font, false)) {
                assertTrue(fonts.runs("Total", true).get(0).fakeBold(), font.toString());
            }
        }
    }

    @Test
    void fileThatIsNotAFontIsRejectedWhenTheFontIsMade(@TempDir Path dir) throws Exception {
        Path text = Files.writeString(dir.resolve("font.ttf"), "not a font");
        String message = assertThrows(ReportException.class, () -> PdfFont.of(text)).getMessage();
        assertTrue(message.contains("Not a usable TrueType font") && message.contains(text.toString()), message);

        Path missing = dir.resolve("missing.ttf");
        message = assertThrows(ReportException.class, () -> PdfFont.of(missing)).getMessage();
        assertTrue(message.contains(missing.toString()), message);

        assertThrows(ReportException.class, () -> PdfFont.of(new byte[] {1, 2, 3}));
    }

    @Test
    void fontKeepsItsOwnCopyOfTheBytes() throws Exception {
        byte[] bytes = PdfFontResolver.symbolFallback().clone();
        PdfFont font = PdfFont.of(bytes);
        java.util.Arrays.fill(bytes, (byte) 0);

        assertEquals("LiberationSans", font.name());
        assertEquals("LiberationSans", fontName(fontOf(drawn(PdfDocument.ltr(Paper.A5).options(o -> o.withFont(font))
                .text("Total").toBytes()), "T")));
    }

    public record Row(String name) {
    }

    @Test
    void genericReportTakesTheFontAndStrictModeFromItsParameters() throws Exception {
        ReportRequest<Row> request = ReportRequest.<Row>builder()
                .title("Items")
                .data(List.of(new Row("Bolt")))
                .addColumn("name", "Name")
                .parameter(PdfReportProvider.FONT, liberation())
                .build();
        assertEquals("LiberationSans", fontName(fontOf(drawn(ReportService.generate(ReportType.PDF, request)), "B")));

        withoutSystemFont();
        // الرسالة بتقول الخلية كلها، مش الكلمة اللي اتقاست وقت حساب عرض العمود بس.
        String cell = "مسمار حديد مقاس 5 مم 中 للأبواب";
        ReportRequest<Row> strict = ReportRequest.<Row>builder()
                .data(List.of(new Row(cell)))
                .addColumn("name", "الصنف")
                .build();
        ReportException thrown = assertThrows(ReportException.class,
                () -> ReportService.generate(ReportType.PDF, strict));
        assertTrue(thrown.getMessage().contains("'中' (U+4E2D)"), thrown.getMessage());
        assertTrue(thrown.getMessage().contains("\"" + cell + "\""), thrown.getMessage());

        ReportRequest<Row> wrong = ReportRequest.<Row>builder()
                .data(List.of(new Row("Bolt")))
                .addColumn("name", "Name")
                .parameter(PdfReportProvider.FONT, "fonts/Amiri-Regular.ttf")
                .build();
        thrown = assertThrows(ReportException.class, () -> ReportService.generate(ReportType.PDF, wrong));
        assertTrue(thrown.getMessage().contains("PdfFont"), thrown.getMessage());
    }

    // ---------------------------------------------------------------------------------------------

    private static PdfFont liberation() throws ReportException {
        return PdfFont.of(PdfFontResolver.symbolFallback());
    }

    private static byte[] bundled(String file) throws IOException {
        try (InputStream in = PdfFontResolver.class.getResourceAsStream("fonts/" + file)) {
            assertNotNull(in, file);
            return in.readAllBytes();
        }
    }

    /** يقفل خط النظام الاحتياطي، فالحرف اللي مش في الخطوط المعروفة يبقى ناقصًا على أي جهاز. */
    @SuppressWarnings("unchecked")
    private static void withoutSystemFont() {
        try {
            Field fallback = PdfFontResolver.class.getDeclaredField("FALLBACK");
            fallback.setAccessible(true);
            ((AtomicReference<byte[]>) fallback.get(null)).set(new byte[0]);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    static List<Drawn> drawn(byte[] pdf) throws IOException {
        List<Drawn> found = new ArrayList<>();
        try (PDDocument document = Loader.loadPDF(pdf)) {
            PDFTextStripper stripper = new PDFTextStripper() {
                @Override
                protected void processTextPosition(TextPosition text) {
                    found.add(new Drawn(text.getUnicode(), text.getFont().getName(), text.getXDirAdj()));
                    super.processTextPosition(text);
                }
            };
            stripper.getText(document);
        }
        return found;
    }

    private static Drawn glyph(List<Drawn> glyphs, String text) {
        return glyphs.stream().filter(glyph -> glyph.text().equals(text)).findFirst()
                .orElseThrow(() -> new AssertionError("\"" + text + "\" is not drawn in " + glyphs));
    }

    private static String fontOf(List<Drawn> glyphs, String text) {
        return glyph(glyphs, text).font();
    }

    /** اسم الخط من غير بادئة الجزء المضمَّن ({@code ABCDEF+}). */
    private static String fontName(String font) {
        int plus = font.indexOf('+');
        return plus == 6 ? font.substring(plus + 1) : font;
    }
}
