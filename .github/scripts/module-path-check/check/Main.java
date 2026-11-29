package check;

import com.smart.report.ColumnDefinition;
import com.smart.report.ReportRequest;
import com.smart.report.ReportService;
import com.smart.report.ReportType;
import com.smart.report.fx.PreviewTexts;
import com.smart.report.fx.ReportLookPane;
import com.smart.report.pdf.Invoice;
import com.smart.report.pdf.InvoiceLayout;
import com.smart.report.pdf.InvoiceLine;
import com.smart.report.pdf.Paper;
import com.smart.report.pdf.PdfDocument;
import com.smart.report.pdf.PdfPages;
import com.smart.report.pdf.PdfTable;
import com.smart.report.pdf.ReportLook;
import com.smart.report.print.DrawerSettings;
import com.smart.report.print.PrintSettings;
import com.smart.report.print.PrintSettingsStore;

import java.util.List;
import java.util.Map;

/**
 * What a modular program does with the library, with every jar on the module path: a document with Arabic text and
 * its bundled font (a resource of the pdf module), a ready invoice with a barcode, the generic report found
 * through the service loader, a page drawn as an image, the print settings, and the classes of the fx module.
 */
public final class Main {

    public static void main(String[] args) throws Exception {
        require("com.smart.report.api", ReportService.class);
        require("com.smart.report.pdf", PdfDocument.class);
        require("com.smart.report.fx", ReportLookPane.class);

        byte[] document = ReportLook.decode("colors=navy;scale=1.1").applyTo(PdfDocument.rtl(Paper.A5)
                .letterhead("مؤسسة النور").title("فحص نظام الوحدات")
                .table(PdfTable.create().column("الصنف", 3).column("القيمة", 1).row("مسمار", "12.50")), "أحمد")
                .toBytes();
        check(document.length > 1000, "a document with Arabic text");

        byte[] invoice = Invoice.builder(true).title("فاتورة").number("1")
                .line(InvoiceLine.of("شاكوش", "1", "85.00", "85.00")).grandTotal("الصافى", "85.00")
                .code("2100000000017").build().toPdf(Paper.ROLL_80, InvoiceLayout.MODERN).toBytes();
        check(invoice.length > 1000, "a receipt with a barcode");

        ReportRequest<Map<String, Object>> request = ReportRequest.<Map<String, Object>>builder().title("Rows")
                .addColumn(ColumnDefinition.of("name", "Name")).data(List.of(Map.of("name", "Mona"))).build();
        check(ReportService.generate(ReportType.PDF, request).length > 500, "the generic report by service loader");

        try (PdfPages pages = PdfPages.open(document)) {
            check(pages.render(0, 1f).getWidth() > 100, "a page drawn as an image");
        }

        PrintSettings settings = PrintSettings.of(PrintSettingsStore.inMemory(), List.of("thermal"));
        settings.drawer(DrawerSettings.NONE.withFitted(true).withRole("thermal"));
        check(settings.drawer().fitted(), "the print settings");

        check(PreviewTexts.arabic().print() != null, "the preview texts");
        check(ReportLookPane.of(ReportLook.DEFAULT).look().equals(ReportLook.DEFAULT), "a pane of the fx module");
        System.out.println("Module path check passed: the library runs as modules " + List.of(
                ReportService.class.getModule().getName(), PdfDocument.class.getModule().getName(),
                ReportLookPane.class.getModule().getName()));
    }

    /** The class must come from a named module of that name: on the class path it would be in the unnamed one. */
    private static void require(String module, Class<?> type) {
        check(module.equals(type.getModule().getName()), type.getName() + " is in the module " + module
                + " (it is in " + type.getModule() + ")");
    }

    private static void check(boolean passed, String what) {
        if (!passed) {
            throw new IllegalStateException("Module path check failed: " + what);
        }
        System.out.println("ok: " + what);
    }
}
