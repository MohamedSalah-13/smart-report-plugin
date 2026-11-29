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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hardware check in a dry run: every print goes to a file, and the answers are typed by the test. */
class HardwareCheckTest {

    private static final List<String> PRINTERS = List.of("Microsoft Print to PDF", "HP LaserJet", "XP-80C",
            "Xprinter XP-330B");

    private static String arabicDigits(String digits) {
        StringBuilder out = new StringBuilder();
        for (char c : digits.toCharArray()) {
            out.append((char) ('٠' + (c - '0')));
        }
        return out.toString();
    }

    private record Run(HardwareCheck check, String report, String console) {}

    private static Run run(Path folder, List<String> answers) throws Exception {
        ByteArrayOutputStream console = new ByteArrayOutputStream();
        HardwareCheck check = new HardwareCheck(
                new ByteArrayInputStream(String.join("\n", answers).concat("\n").getBytes(StandardCharsets.UTF_8)),
                new PrintStream(console, true, StandardCharsets.UTF_8), folder, true, PRINTERS);
        Path report = check.run();
        return new Run(check, Files.readString(report, StandardCharsets.UTF_8), console.toString(StandardCharsets.UTF_8));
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
                // C. a "y" is not a scan and is asked again; the document code arrives in Arabic-Indic digits
                "y", "SHP-2026-0042", "4006381333931", "WRONG", arabicDigits(documentCode),
                // D. drawer on pin 2 and pin 5
                "y", "n", "the drawer is on pin 2",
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
        assertTrue(text.contains("PIN_5 | fail | the drawer is on pin 2"), text);
        assertTrue(text.contains("40.0x25.0 mm, 2 across, offset x -1.0 y -0.5 mm"), text);
        assertTrue(text.contains("H. Preview window: pages and both sides | skipped"), text);
        assertTrue(text.contains("J. Watermark left out when the text is copied | fail | Edge kept the word"), text);
        assertTrue(text.contains("K. Grouped Excel report opened in Excel | pass"), text);

        for (String file : List.of("a4-invoice.pdf", "receipt-two-copies.pdf", "scanner-codes.pdf",
                "roll-labels-1.pdf", "roll-labels-2.pdf", "sheet-labels.pdf", "pages-2-3-duplex.pdf",
                "watermark.pdf", "grouped.xlsx")) {
            assertTrue(Files.size(folder.resolve("hardware-check-" + file)) > 0, file);
        }
        assertEquals(0, run.check().results().stream().filter(r -> r.outcome().equals("error")).count(),
                () -> run.check().results().toString());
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
