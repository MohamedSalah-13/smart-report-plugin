package com.smart.report.pdf;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * خلية بتبدأ بمسافات: صنف تحت مجموعته في تقرير بشجرة. اتلاقت في أول برنامج استخدم المكتبة: عمود الكود كان في أضيق
 * عرضه، والمسافات ما اتحسبتش فيه، فالكود اتكسر في نصه («owala-525» وتحته «0»).
 */
class IndentedCellTest {

    /**
     * تقرير «قيمة المخزون» كما طلع من البرنامج: A5 بالعرض، الخط مكبّر للـ 11 نقطة، أصناف تحت مجموعاتها بإزاحة في
     * عمود الكود، وسطر إجمالي.
     */
    private static byte[] stockReport(boolean arabic) throws Exception {
        PdfTable table = PdfTable.create().column("الكود", 2).column("الصنف", 6).column("الوحدة", 2)
                .column("الرصيد", 2, Align.END).column("سعر الشراء", 2, Align.END)
                .column("القيمة بالشراء", 2, Align.END);
        table.row("", "مواد غذائية", "", "", "", "");
        table.row("    NC7013", "زيت عباد الشمس 1 لتر من إنتاج الشركة المتحدة", "زجاجة", "120.00", "65.50", "7,860.00");
        table.row("    owala-5250", "أرز مصري فاخر", "كيلو", "45.00", "30.00", "1,350.00");
        table.row("    74-AY", "طقم مقلاية 3ق 20-24-28", "طقم", "-2.00", "850.00", "-1,700.00");
        table.row("", "منظفات", "", "", "", "");
        table.row("    P-330", "Pepsi 330", "علبة", "240.00", "9.25", "2,220.00");
        table.totals("القيمة بالشراء", "", "", "", "", "9,730.00");
        PdfDocument document = (arabic ? PdfDocument.rtl(Paper.A5.landscape()) : PdfDocument.ltr(Paper.A5.landscape()))
                .letterhead("مؤسسة النور للتجارة", "هاتف: 010-1234-5678").title("قيمة المخزون")
                .subtitle("الأصناف بأرصدتها  -  2026-11-29").table(table);
        return ReportLook.DEFAULT.withBaseColor(0x2980B9).withTextScale(11f / PdfStyle.forPaper(Paper.A5.landscape()).bodySize())
                .applyToReport(document, "منى").toBytes();
    }

    @Test
    void anIndentedCodeIsNeverBrokenInItsNarrowestColumn() throws Exception {
        for (boolean arabic : new boolean[]{true, false}) {
            Glyphs glyphs = Glyphs.of(stockReport(arabic));
            Glyphs.Glyph code = glyphs.first("owala-5250");
            assertEquals(glyphs.first("1,350.00").y(), code.y(), 0.5f, "on its row's one line, not broken: " + arabic);
            assertEquals(glyphs.first("7,860.00").y(), glyphs.first("NC7013").y(), 0.5f);
        }
    }

    /** الإزاحة بتفضل: الصنف تحت المجموعة بيبدأ أبعد من أول الخانة، وكل سطر من سطوره الملفوفة بيبدأ بنفس الإزاحة. */
    @Test
    void theIndentStaysOnEveryWrappedLine() throws Exception {
        PdfTable table = PdfTable.create().column("Item", 1f).column("Amount", 1f, Align.END)
                .row("Group", "")
                .row("    alpha bravo charlie delta echo foxtrot golf hotel india juliet kilo lima", "45.00");
        Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A5).table(table).toBytes());
        float start = glyphs.first("Group").x();
        float indented = glyphs.first("alpha").x();
        // المسافات نفسها بتترسم حروف: أول السطر هو أول حرف مش مسافة.
        assertTrue(indented > start + 5, "the item starts further in than its group: " + start + " / " + indented);
        List<Float> lineStarts = glyphs.onPage(1).stream()
                .filter(glyph -> glyph.y() > glyphs.first("alpha").y() - 0.5f && !glyph.text().isBlank())
                .filter(glyph -> glyph.x() < glyphs.first("45.00").x() - 20)
                .collect(java.util.stream.Collectors.groupingBy(Glyphs.Glyph::y))
                .values().stream().map(line -> (float) line.stream().mapToDouble(Glyphs.Glyph::x).min().orElseThrow())
                .toList();
        assertTrue(lineStarts.size() >= 2, "the text wraps: " + lineStarts);
        for (float lineStart : lineStarts) {
            assertEquals(indented, lineStart, 0.5f, "every line keeps the indent: " + lineStarts);
        }
    }
}
