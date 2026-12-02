package com.smart.report.fx.manual;

import com.smart.report.util.DocumentCode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hardware check in a dry run: every print goes to a file, and the answers are typed by the test. */
class HardwareCheckTest {

    private static final List<String> PRINTERS = List.of("Microsoft Print to PDF", "HP LaserJet", "XP-80C",
            "Xprinter XP-330B");

    /** What the printers list: the office ones A4 and A5, the receipt and label printers neither. */
    private static final HardwareCheck.Papers PAPERS = (printer, paper) ->
            Optional.of(printer.equals("HP LaserJet") || printer.equals("Microsoft Print to PDF"));

    private static String arabicDigits(String digits) {
        StringBuilder out = new StringBuilder();
        for (char c : digits.toCharArray()) {
            out.append((char) ('٠' + (c - '0')));
        }
        return out.toString();
    }

    private record Run(HardwareCheck check, String report, String arabic, String console) {}

    private static Run run(Path folder, List<String> answers) throws Exception {
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        HardwareCheck check = new HardwareCheck(
                new ByteArrayInputStream(String.join("\n", answers).concat("\n").getBytes(StandardCharsets.UTF_8)),
                new PrintStream(console, true, StandardCharsets.UTF_8), folder, true, PRINTERS, PAPERS);
        Path report = check.run();
        assertEquals(HardwareCheck.REPORT, report.getFileName().toString());
        return new Run(check, Files.readString(report, StandardCharsets.UTF_8),
                Files.readString(folder.resolve(HardwareCheck.ARABIC_REPORT), StandardCharsets.UTF_8),
                console.toString(StandardCharsets.UTF_8));
    }

    @Test
    void everyCheckRunsAndTheReportIsWritten(@TempDir Path folder) throws Exception {
        String documentCode = DocumentCode.DEFAULT.encode(1, 1751);
        Run run = run(folder, List.of(
                // the office printer: a stray "y" is asked again, Print to PDF is a file not paper, then HP by number
                "y", "1", "n", "2",
                // the receipt printer by its name, its roll and dpi
                "xp-80c", "80", "203",
                "all",
                // A. invoice
                "y",
                // B. one receipt came out, cut: a failure, with a note
                "1", "y", "only one came out",
                // C. a scanner is plugged in; a "y" is not a scan and is asked again; the document code arrives in
                // Arabic-Indic digits
                "y", "y", "SHP-2026-0042", "4006381333931", "WRONG", arabicDigits(documentCode),
                // D. the drawer does not open on pin 2, then opens on pin 5
                "n", "y",
                // E. roll labels on the label printer (number 4), 40x25, two across, off by 1 mm right, then fine
                "4", "40x25", "2", "n", "1 0.5", "y",
                // F. sheet labels
                "3x8", "y",
                // G. pages 2-3 on both sides
                "y",
                // H. skipped in a dry run; I. no question; J. watermark copied
                "n", "Edge kept the word",
                // K. grouped Excel
                "y"));

        String text = run.report();
        assertTrue(run.console().contains("\"y\" is not a printer on this computer"), run.console());
        assertTrue(run.console().contains("Microsoft Print to PDF does not print on paper"), run.console());
        assertTrue(run.console().contains("That is an answer, not a scan"), run.console());
        assertTrue(text.contains("(dry run)"));
        assertTrue(text.contains("Office printer: `HP LaserJet`"), text);
        assertTrue(text.contains("Receipt printer: `XP-80C`, 80mm, 203 dpi"), text);
        assertTrue(text.contains("| A. Office printer: an Arabic A4 invoice | pass |"), text);
        assertTrue(text.contains("two copies of a receipt | fail | 1 receipt(s), cut apart; only one came out"), text);
        assertTrue(text.contains("Code 128 | pass"), text);
        assertTrue(text.contains("EAN-13 | pass"), text);
        assertTrue(text.contains("QR | fail | read \"WRONG\""), text);
        assertTrue(text.contains("document code | pass"), "Arabic-Indic digits are accepted: " + text);
        assertTrue(text.contains("| D. Cash drawer: the pin that opens it | pass | opens on PIN_5 |"), text);
        assertTrue(run.console().contains("drawer pulse on PIN_2") && run.console().contains("drawer pulse on PIN_5"),
                run.console());
        assertTrue(text.contains("40.0x25.0 mm, 2 across, offset x -1.0 y -0.5 mm"), text);
        assertTrue(text.contains("H. Preview window: pages and both sides | skipped"), text);
        assertTrue(text.contains("I. Which papers each printer lists - HP LaserJet | info | A4 yes  A5 yes"), text);
        assertTrue(text.contains("I. Which papers each printer lists - XP-80C | info | A4 NO  A5 NO"), text);
        assertTrue(text.contains("J. Watermark left out when the text is copied | fail | Edge kept the word"), text);
        assertTrue(text.contains("K. Grouped Excel report opened in Excel | pass"), text);

        for (String file : List.of("a4-invoice.pdf", "receipt-two-copies.pdf", "scanner-codes.pdf",
                "roll-labels-1.pdf", "roll-labels-2.pdf", "sheet-labels.pdf", "pages-2-3-duplex.pdf",
                "watermark.pdf", "grouped.xlsx")) {
            assertTrue(Files.size(folder.resolve("hardware-check-" + file)) > 0, file);
        }
        assertEquals(0, run.check().results().stream().filter(r -> r.outcome().equals("error")).count(),
                () -> run.check().results().toString());
        // A Windows console prints Arabic as "????": the watermark word of J could not be read in it.
        assertTrue(run.console().chars().noneMatch(c -> c >= 0x0600 && c <= 0x06FF), run.console());
    }

    @Test
    void theReportIsAlsoWrittenInArabic(@TempDir Path folder) throws Exception {
        Run run = run(folder, List.of("2", "3", "80", "203", "all",
                // A. invoice; B. one receipt, cut, with a note typed in English
                "y", "1", "y", "only one came out",
                // C. scanner: Code 128 read, EAN-13 wrong, QR and the document code not read
                "y", "SHP-2026-0042", "123", "", "",
                // D. opens on pin 2; E. the receipt printer, fine; F. sheet labels; G. pages
                "y", "", "40x25", "1", "y", "3x8", "y", "y",
                // J. watermark; K. Excel
                "y", "n", "the totals stayed"));

        String arabic = run.arabic();
        assertTrue(arabic.startsWith("## فحص الأجهزة، "), arabic);
        assertTrue(arabic.contains("(تجربة من غير طباعة)"), arabic);
        assertTrue(arabic.contains("- طابعة المكتب: `HP LaserJet`"), arabic);
        assertTrue(arabic.contains("- طابعة الإيصالات: `XP-80C`، 80mm، 203 dpi"), arabic);
        assertTrue(arabic.contains("| الفحص | النتيجة | ملاحظة |"), arabic);
        assertTrue(arabic.contains("| A. طابعة المكتب: فاتورة A4 عربية | نجح |"), arabic);
        assertTrue(arabic.contains("| B. طابعة الإيصالات: نسختين من الإيصال | فشل | 1 إيصال، كل واحد مقصوص لوحده؛"
                + " only one came out؛ اتعمل واتبعت للطابعة في "), arabic);
        assertTrue(arabic.contains("| C. الماسح: Code 128 و EAN-13 و QR وكود المستند - Code 128 | نجح |"), arabic);
        assertTrue(arabic.contains("- EAN-13 | فشل | اتقرا \"123\"، والمتوقع \"4006381333931\" |"), arabic);
        assertTrue(arabic.contains("- كود المستند | فشل | اتقرا \"\" |"), arabic);
        assertTrue(arabic.contains("| D. درج النقدية: السن اللي بيفتحه | نجح | بيتفتح على السن 2 |"), arabic);
        assertTrue(arabic.contains("| E. ملصقات على لفة، والزحزحة | نجح | 40.0x25.0 مم، 1 في العرض، الزحزحة x 0.0 y 0.0 مم |"),
                arabic);
        assertTrue(arabic.contains("| H. نافذة المعاينة: الصفحات والوجهين | اتخطّى |"), arabic);
        assertTrue(arabic.contains("| I. المقاسات اللي كل طابعة بتعلنها - XP-80C | معلومة | A4 لأ  A5 لأ |"), arabic);
        assertTrue(arabic.contains("| I. المقاسات اللي كل طابعة بتعلنها - HP LaserJet | معلومة | A4 أيوه  A5 أيوه |"),
                arabic);
        assertTrue(arabic.contains("| J. العلامة المائية ما بتتنسخش مع النص | نجح |"), arabic);
        assertTrue(arabic.contains("| K. تقرير Excel بمجموعات مفتوح في Excel | فشل | the totals stayed |"), arabic);
        assertEquals(run.report().lines().filter(line -> line.startsWith("| ")).count(),
                arabic.lines().filter(line -> line.startsWith("| ")).count(), "كل سطر في التقرير الإنجليزي له سطر في العربي");
    }

    @Test
    void aPrinterThatCannotDoTheJobIsQuestioned(@TempDir Path folder) throws Exception {
        Run run = run(folder, List.of(
                // the label printer as the office printer: it lists no A4, so "n" and HP instead
                "4", "n", "2",
                // HP again as the receipt printer: it is the office printer, so "n" and XP-80C instead
                "2", "n", "3", "80", "203",
                // C. no scanner
                "c", "n", "q"));

        assertTrue(run.console().contains("Xprinter XP-330B does not list A4 paper"), run.console());
        assertTrue(run.console().contains("HP LaserJet is already the office printer"), run.console());
        assertTrue(run.report().contains("Office printer: `HP LaserJet`"), run.report());
        assertTrue(run.report().contains("Receipt printer: `XP-80C`"), run.report());
        assertTrue(run.report().contains("| C. Scanner: Code 128, EAN-13, QR and the document code | skipped | no scanner |"),
                run.report());
        assertFalse(Files.exists(folder.resolve("hardware-check-scanner-codes.pdf")), "nothing printed for no scanner");
        assertTrue(run.arabic().contains("| C. الماسح: Code 128 و EAN-13 و QR وكود المستند | اتخطّى | مفيش ماسح |"),
                run.arabic());
    }

    @Test
    void aPrinterWithoutA4IsKeptOnlyWhenAsked(@TempDir Path folder) throws Exception {
        Run run = run(folder, List.of("4", "y", "", "q"));
        assertTrue(run.report().contains("Office printer: `Xprinter XP-330B`"), run.report());
    }

    @Test
    void theDrawerIsNotPulsedAgainOnceItOpened(@TempDir Path folder) throws Exception {
        Run run = run(folder, List.of("", "3", "80", "203", "d", "y", "q"));
        assertTrue(run.report().contains("| D. Cash drawer: the pin that opens it | pass | opens on PIN_2 |"),
                run.report());
        assertFalse(run.console().contains("PIN_5"), run.console());
    }

    @Test
    void aDrawerThatOpensOnNeitherPinFails(@TempDir Path folder) throws Exception {
        Run run = run(folder, List.of("", "3", "80", "203", "d", "n", "n", "no cable", "q"));
        assertTrue(run.report().contains(
                "| D. Cash drawer: the pin that opens it | fail | opened on neither PIN_2 nor PIN_5; no cable |"),
                run.report());
        assertTrue(run.arabic().contains("| فشل | ما اتفتحش على السن 2 ولا السن 5؛ no cable |"), run.arabic());
    }

    @Test
    void twoCutReceiptsPass(@TempDir Path folder) throws Exception {
        Run run = run(folder, List.of("", "3", "80", "203", "b", "2", "y", "q"));
        assertTrue(run.report().contains("two copies of a receipt | pass | 2 receipt(s), cut apart"), run.report());
        assertTrue(run.report().matches("(?s).*2 receipt\\(s\\), cut apart; built and queued in \\d+ ms.*"),
                "الزمن في التقرير: " + run.report());
        assertTrue(run.report().contains("Office printer: none"), run.report());
    }

    @Test
    void virtualPrintersAreRecognised() {
        for (String name : List.of("Microsoft Print to PDF", "Microsoft XPS Document Writer", "OneNote (Desktop)",
                "Fax")) {
            assertTrue(HardwareCheck.virtual(name), name);
        }
        for (String name : List.of("HP LaserJet", "XP-80C", "Xprinter XP-330B")) {
            assertFalse(HardwareCheck.virtual(name), name);
        }
    }
}
