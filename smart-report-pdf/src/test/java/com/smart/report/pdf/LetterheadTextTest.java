package com.smart.report.pdf;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.TestFactory;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.DynamicTest.dynamicTest;

/** قواعد الترويسة واحدة في {@link PdfDocument} وفي كل مستند جاهز ({@link LetterheadText}). */
class LetterheadTextTest {

    /** مستند عليه ترويسة قديمة ثم {@code name} و {@code lines}. */
    private interface Maker {
        PdfDocument with(String name, String... lines);
    }

    private static Map<String, Maker> makers() {
        Map<String, Maker> all = new LinkedHashMap<>();
        all.put("document", (name, lines) -> PdfDocument.rtl(Paper.A4).letterhead("old", "old line")
                .letterhead(name, lines));
        all.put("invoice", (name, lines) -> Invoice.builder(true).letterhead("old", "old line")
                .letterhead(name, lines).build().toPdf(Paper.A4, InvoiceLayout.MODERN));
        all.put("statement", (name, lines) -> AccountStatement.builder(true).letterhead("old", "old line")
                .letterhead(name, lines).build().toPdf(Paper.A4));
        all.put("financial statement", (name, lines) -> FinancialStatement.builder(true).letterhead("old", "old line")
                .letterhead(name, lines).build().toPdf(Paper.A4));
        all.put("shift report", (name, lines) -> ShiftReport.builder(true).letterhead("old", "old line")
                .letterhead(name, lines).build().toPdf(Paper.ROLL_80));
        all.put("voucher", (name, lines) -> Voucher.builder(true).letterhead("old", "old line")
                .letterhead(name, lines).build().toPdf(Paper.A5));
        return all;
    }

    private static void expect(String name, List<String> lines, PdfDocument document) {
        assertEquals(name, document.letterheadName());
        assertEquals(lines, document.letterheadLines());
    }

    @TestFactory
    Stream<DynamicTest> everyDocumentKeepsTheSameRules() {
        return makers().entrySet().stream().flatMap(entry -> {
            Maker maker = entry.getValue();
            String kind = entry.getKey();
            return Stream.of(
                    dynamicTest(kind + ": blank lines are left out",
                            () -> expect("Shop", List.of("a", "b"), maker.with("Shop", "a", "", "  ", null, "b"))),
                    dynamicTest(kind + ": lines without a name are written",
                            () -> expect("", List.of("only line"), maker.with(null, "only line"))),
                    dynamicTest(kind + ": a name without lines is written",
                            () -> expect("Shop", List.of(), maker.with("Shop", (String[]) null))),
                    dynamicTest(kind + ": nothing given leaves no letterhead",
                            () -> expect("", List.of(), maker.with(null, (String[]) null))));
        });
    }
}
