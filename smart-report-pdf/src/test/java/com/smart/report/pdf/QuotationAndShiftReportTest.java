package com.smart.report.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** عرض السعر (فاتورة بمدة صلاحية وشروط)، وتقرير الوردية على اللفة. */
class QuotationAndShiftReportTest {

    static Invoice quotation(boolean arabic) {
        return Invoice.builder(arabic)
                .letterhead(arabic ? "مؤسسة النور للتجارة" : "Al Nour Trading")
                .title(arabic ? "عرض سعر" : "Quotation").number("57").date("2026-11-29")
                .field(arabic ? "العميل" : "Customer", arabic ? "أحمد علي" : "Ahmed Ali")
                .line(InvoiceLine.of(arabic ? "خلاط كهرباء" : "Mixer", "2", "450.00", "900.00"))
                .grandTotal(arabic ? "الإجمالى" : "Total", "900.00")
                .validity(arabic ? "العرض سارٍ حتى 2026-12-06" : "Valid until 2026-12-06")
                .terms(arabic ? "التسليم خلال ثلاثة أيام من تأكيد الطلب. الدفع نقدًا عند الاستلام."
                        : "Delivery within three days of the order. Payment in cash on delivery.")
                .code("950000000575")
                .build();
    }

    static ShiftReport shift(boolean arabic) {
        return ShiftReport.builder(arabic)
                .letterhead(arabic ? "مؤسسة النور للتجارة" : "Al Nour Trading")
                .title(arabic ? "تقرير وردية Z" : "Shift report Z")
                .field(arabic ? "رقم الوردية" : "Shift", "214")
                .field(arabic ? "الكاشير" : "Cashier", arabic ? "منى" : "Mona")
                .field(arabic ? "من" : "Opened", "2026-11-29 09:00")
                .field(arabic ? "إلى" : "Closed", "2026-11-29 17:00")
                .section(arabic ? "المقبوضات" : "Received")
                .line(arabic ? "مبيعات نقدية" : "Cash sales", "4,250.00")
                .line(arabic ? "إيداعات" : "Deposits", "500.00")
                .total(arabic ? "إجمالي المقبوضات" : "Total received", "4,750.00")
                .section(arabic ? "المدفوعات" : "Paid out")
                .line(arabic ? "مرتجعات" : "Returns", "150.00")
                .line(arabic ? "مصروفات" : "Expenses", "500.00")
                .total(arabic ? "إجمالي المدفوعات" : "Total paid out", "650.00")
                .section(arabic ? "النقدية" : "Cash")
                .line(arabic ? "رصيد أول الوردية" : "Opening", "1,000.00")
                .line(arabic ? "المتوقع" : "Expected", "5,100.00")
                .line(arabic ? "المعدود" : "Counted", "5,080.00")
                .total(arabic ? "الفرق" : "Difference", "-20.00")
                .notes(arabic ? "عجز عشرين جنيهًا." : "Twenty pounds short.")
                .signatures(arabic ? "الكاشير" : "Cashier", arabic ? "المدير" : "Manager")
                .build();
    }

    private static String text(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    void eachDocumentIsDrawnAsRecorded() throws Exception {
        for (boolean arabic : new boolean[]{true, false}) {
            String lang = arabic ? "rtl" : "ltr";
            LayoutSnapshot.assertMatches("ready-quotation-a4-" + lang,
                    LayoutSnapshot.full(quotation(arabic).toPdf(Paper.A4, InvoiceLayout.MODERN).toBytes()));
            LayoutSnapshot.assertMatches("ready-shift-80-" + lang,
                    LayoutSnapshot.full(shift(arabic).toPdf(Paper.ROLL_80).toBytes()));
            LayoutSnapshot.assertMatches("ready-shift-58-" + lang,
                    LayoutSnapshot.full(shift(arabic).toPdf(Paper.ROLL_58).toBytes()));
        }
    }

    /** مدة الصلاحية والشروط تحت الإجمالي وقبل الباركود، وفاتورة من غيرهم زي ما كانت. */
    @Test
    void aQuotationCarriesItsValidityAndTerms() throws Exception {
        Glyphs glyphs = Glyphs.of(quotation(false).toPdf(Paper.A4, InvoiceLayout.MODERN).toBytes());
        float total = glyphs.first("900.00", 1).y();
        float valid = glyphs.first("Valid").y();
        float terms = glyphs.first("Delivery").y();
        assertTrue(glyphs.first("Total").y() < valid && valid < terms, "الإجمالي ثم الصلاحية ثم الشروط");
        assertTrue(total < valid);
        String receipt = text(quotation(false).toPdf(Paper.ROLL_80, InvoiceLayout.MODERN).toBytes());
        assertTrue(receipt.contains("Valid until") && receipt.contains("Payment"), receipt);
        assertFalse(text(ReadyDocumentsTest.invoice(false, 0).toPdf(Paper.A4, InvoiceLayout.MODERN).toBytes())
                .contains("Valid"));
    }

    /** كل قيمة في آخر سطرها ومع تسميتها، والعنوان قبل سطوره، والتوقيع في الآخر. */
    @Test
    void theShiftReportKeepsEachValueOnItsLine() throws Exception {
        for (Paper paper : new Paper[]{Paper.ROLL_80, Paper.ROLL_58, Paper.A5}) {
            Glyphs glyphs = Glyphs.of(shift(false).toPdf(paper).toBytes());
            for (String[] pair : new String[][]{{"Deposits", "500.00"}, {"Expected", "5,100.00"},
                    {"Difference", "-20.00"}, {"Cashier", "Mona"}, {"Opened", "09:00"}}) {
                assertEquals(glyphs.first(pair[0]).y(), glyphs.first(pair[1]).y(), 0.6f,
                        paper.name() + ": " + pair[0]);
                assertTrue(glyphs.first(pair[0]).x() < glyphs.first(pair[1]).x(), paper.name() + ": " + pair[0]);
            }
            assertEquals(glyphs.last("4,250.00").x() + glyphs.last("4,250.00").width(),
                    glyphs.last("5,080.00").x() + glyphs.last("5,080.00").width(), 0.6f, "القيم محاذاة لآخر السطر");
            assertTrue(glyphs.first("Received").y() < glyphs.first("Deposits").y());
            assertTrue(glyphs.first("Twenty").y() > glyphs.first("Difference").y());
            assertTrue(glyphs.first("Manager").y() > glyphs.first("Twenty").y(), "التوقيع في الآخر");
        }
    }

    /** تاريخ بعد تسمية عربية: التاريخ والوقت بترتيبهم، والتسمية في خانتها. */
    @Test
    void aDateAfterAnArabicLabelKeepsItsOrder() throws Exception {
        Glyphs glyphs = Glyphs.of(shift(true).toPdf(Paper.ROLL_80).toBytes());
        Glyphs.Glyph date = glyphs.first("2026-11-29");
        Glyphs.Glyph time = glyphs.first("09:00");
        // كل واحد اتلاقى بحروفه: لا التاريخ ولا الوقت اتقلبت أرقامه. وفي سطر عربي التاريخ على اليمين والوقت بعده.
        assertEquals(date.y(), time.y(), 0.5f);
        assertTrue(date.x() > time.x(), "ترتيب القراءة من اليمين: التاريخ ثم الوقت");
        assertTrue(date.x() + date.width() < 113, "القيمة في نص السطر الشمال، بعيد عن تسميتها");
        Glyphs.Glyph difference = glyphs.first("-20.00");
        assertTrue(difference.x() < 100, "في الصفحة العربية القيمة جهة الشمال");
    }

    /** X من غير توقيع ولا ملاحظات ولا رأس: مفيش أجزاء فاضية. */
    @Test
    void anXReportHasNoSignatures() throws Exception {
        byte[] pdf = ShiftReport.builder(false).title("Shift report X").section("Cash")
                .line("Expected", "100.00").build().toPdf(Paper.ROLL_80).toBytes();
        String text = text(pdf);
        assertTrue(text.contains("Shift report X") && text.contains("Expected"), text);
        assertFalse(text.contains("Manager"));
        try (PDDocument document = Loader.loadPDF(pdf);
             PDDocument full = Loader.loadPDF(shift(false).toPdf(Paper.ROLL_80).toBytes())) {
            assertEquals(1, document.getNumberOfPages());
            assertTrue(document.getPage(0).getMediaBox().getHeight() < full.getPage(0).getMediaBox().getHeight() / 2,
                    "قصير: بلا رأس ولا خانات توقيع");
        }
    }
}
