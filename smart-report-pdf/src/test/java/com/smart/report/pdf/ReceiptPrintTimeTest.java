package com.smart.report.pdf;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * الزمن من نداء الطباعة لحد ما المهمة توصل خدمة الطباعة، لإيصال على لفة 80 مم: بناء الـ PDF ثم رسمه وإرساله.
 * عند الكاشير الإيصال لازم يطلع في لحظة بعد البيع. الطابعة هنا طابعة Java الوهمية (PostScript في الذاكرة)، فاللي
 * بعد الخدمة — الدرايفر والطابعة نفسها — مش محسوب؛ ده بيتقاس على الجهاز في {@code HardwareCheck}.
 *
 * <p>الأرقام بتتكتب في {@code target/receipt-print-time.txt}. الحدود هنا واسعة عمدًا: بتمسك تراجع كبير، ومش بتفشل
 * على جهاز CI بطيء.</p>
 */
class ReceiptPrintTimeTest {

    private static final int LATER_RUNS = 5;

    private static Invoice receipt(int lines) {
        Invoice.Builder builder = Invoice.builder(true).letterhead("مؤسسة النور للتجارة", "ت: 0100 000 0000")
                .title("فاتورة بيع").number("1751").date("2026-11-29 10:30").field("الكاشير", "منى");
        for (int i = 1; i <= lines; i++) {
            builder.line(InvoiceLine.of("صنف رقم " + i + " من البضاعة", "2", "12.50", "25.00").withUnit("قطعة"));
        }
        return builder.total("الإجمالى", "250.00").grandTotal("الصافى", "250.00")
                .shopNote("البضاعة المباعة لا ترد بعد 14 يومًا").code("2100000017518").build();
    }

    /** ملّي ثانية لبناء الإيصال، ولإرساله للخدمة. */
    private static double[] once(int lines) throws Exception {
        long start = System.nanoTime();
        byte[] pdf = receipt(lines).toPdf(Paper.ROLL_80, InvoiceLayout.MODERN).options(o -> o.withPrinterDpi(203)).toBytes();
        long built = System.nanoTime();
        PrintToStreamTest.RecordingService service = new PrintToStreamTest.RecordingService(
                new ByteArrayOutputStream());
        PdfPrinter.printOn(service, pdf, Paper.ROLL_80, 1);
        long sent = System.nanoTime();
        assertNotNull(service.doc, "the receipt reached the print service");
        return new double[]{(built - start) / 1e6, (sent - built) / 1e6};
    }

    @Test
    void theTimeToPrintAReceiptIsMeasured() throws Exception {
        List<String> report = new ArrayList<>();
        report.add("Receipt on an 80 mm roll at 203 dpi, to Java's in-memory PostScript printer (ms)");
        report.add(String.format(Locale.ROOT, "%-10s %12s %12s %12s %12s", "lines", "first build", "first send",
                "later build", "later send"));
        double worstFirst = 0;
        double worstLater = 0;
        for (int lines : new int[]{10, 60}) {
            double[] first = once(lines);
            double build = 0;
            double send = 0;
            for (int i = 0; i < LATER_RUNS; i++) {
                double[] later = once(lines);
                build += later[0] / LATER_RUNS;
                send += later[1] / LATER_RUNS;
            }
            report.add(String.format(Locale.ROOT, "%-10d %12.0f %12.0f %12.0f %12.0f", lines, first[0], first[1],
                    build, send));
            worstFirst = Math.max(worstFirst, first[0] + first[1]);
            worstLater = Math.max(worstLater, build + send);
        }
        Path file = Path.of("target", "receipt-print-time.txt");
        Files.createDirectories(file.getParent());
        Files.write(file, report);
        report.forEach(System.out::println);
        assertTrue(worstFirst < 20_000, "the first receipt took " + worstFirst + " ms");
        assertTrue(worstLater < 5_000, "a later receipt took " + worstLater + " ms");
    }
}
