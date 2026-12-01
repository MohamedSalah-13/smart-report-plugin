package com.smart.report.fx;

import com.smart.report.ReportException;
import com.smart.report.pdf.Paper;
import com.smart.report.pdf.PdfPages;
import com.smart.report.print.DocumentKind;
import com.smart.report.print.DrawerSettings;
import com.smart.report.print.OutputMode;
import com.smart.report.print.PrintProfile;
import com.smart.report.print.PrintSettings;
import com.smart.report.print.PrintSettingsStore;
import com.smart.report.print.PrinterTarget;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** شاشة الطابعات على JavaFX حقيقي وطابعات مزيفة. على جهاز بلا شاشة الاختبارات بتتخطى. */
class PrintersPaneTest {

    private static boolean toolkit;

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> { });
            toolkit = true;
        } catch (IllegalStateException alreadyStarted) {
            toolkit = true;
        } catch (UnsupportedOperationException | Error noDisplay) {
            toolkit = false;
        }
        if (toolkit) {
            Platform.setImplicitExit(false);
        }
    }

    record Job(byte[] pdf, String printer, Paper paper) {}

    record Pulse(String printer, int pin, int pulseMs) {}

    static final class FakePrinters implements PreviewSystem {
        final List<String> names;
        final List<Job> jobs = new CopyOnWriteArrayList<>();
        final List<Pulse> pulses = new CopyOnWriteArrayList<>();
        volatile ReportException drawerFailure;

        FakePrinters(String... names) {
            this.names = List.of(names);
        }

        @Override
        public List<String> printerNames() {
            return names;
        }

        @Override
        public Optional<String> defaultPrinter() {
            return names.isEmpty() ? Optional.empty() : Optional.of(names.get(0));
        }

        @Override
        public void print(byte[] pdf, String printer, Paper paper, int copies) {
            jobs.add(new Job(pdf, printer, paper));
        }

        @Override
        public File chooseSaveFile(FileChooser chooser, Window owner) {
            return null;
        }

        /** طابعة الليزر بتعلن A4، والحرارية لأ. */
        @Override
        public boolean declaresPaper(String printer, Paper paper) {
            return printer.contains("Laser");
        }

        @Override
        public void openCashDrawer(String printer, int pin, int pulseMs) throws ReportException {
            if (drawerFailure != null) {
                throw drawerFailure;
            }
            pulses.add(new Pulse(printer, pin, pulseMs));
        }
    }

    private static PrintSettings settings() {
        return PrintSettings.of(PrintSettingsStore.inMemory(), List.of("normal", "thermal"),
                DocumentKind.of("receipt", "Receipt",
                        PrintProfile.of("80mm", OutputMode.PRINT, PrinterTarget.role("thermal"), 1), "80mm"));
    }

    private static <T> T onFx(Callable<T> work) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(work.call());
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            }
        });
        return result.get(15, TimeUnit.SECONDS);
    }

    private static void await(String what, Callable<Boolean> condition) throws Exception {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (System.nanoTime() < deadline) {
            if (Boolean.TRUE.equals(onFx(condition))) {
                return;
            }
            Thread.sleep(50);
        }
        throw new AssertionError("Timed out waiting for: " + what);
    }

    @SuppressWarnings("unchecked")
    private static <T> T node(Parent root, String id) {
        T found = (T) root.lookup("#" + id);
        if (found == null) {
            throw new AssertionError("No control #" + id);
        }
        return found;
    }

    /** اسم الطابعة من نظام التشغيل: حرف مش في أي خط ما يمنعش صفحة التجربة. */
    @Test
    void aTestPageIsDrawnForAPrinterWithAnyName() throws Exception {
        assertTrue(PrintersPane.of(settings()).testPage("thermal", "Printer \uD83E\uDDFE").toBytes().length > 0);
    }

    private static Parent pane(PrintSettings settings, FakePrinters printers) throws Exception {
        return onFx(() -> {
            PrintersPane pane = PrintersPane.of(settings).rightToLeft(false)
                    .roleLabel("thermal", "Receipt printer").paper("thermal", Paper.ROLL_80);
            pane.system = printers;
            Parent root = pane.build();
            new Scene(root, 800, 600);
            root.applyCss();
            root.layout();
            return root;
        });
    }

    private static String text(Parent root, String id) throws Exception {
        return onFx(() -> PrintersPaneTest.<Label>node(root, id).getText());
    }

    /** الطابعة المحفوظة مش مثبتة: بتفضل في القائمة وتحتها علامة حمراء، والاختيار الجديد بيتحفظ. */
    @Test
    void aMissingPrinterIsMarkedAndANewChoiceIsSaved() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        PrintSettings settings = settings();
        settings.rolePrinter("thermal", "XP-80C (old)");
        Parent root = pane(settings, new FakePrinters("HP Laser", "XP-80C"));
        ComboBox<String> thermal = node(root, "printer-role-thermal");
        await("the printers", () -> thermal.getItems().contains("XP-80C"));
        assertEquals("XP-80C (old)", onFx(thermal::getValue), "الاختيار المحفوظ ما اتغيّرش");
        assertTrue(text(root, "printer-note-thermal").contains("XP-80C (old)"), text(root, "printer-note-thermal"));
        assertTrue(onFx(() -> PrintersPaneTest.<Label>node(root, "printer-note-thermal").getStyle()).contains("C62828"));

        onFx(() -> {
            thermal.setValue("XP-80C");
            return null;
        });
        assertEquals(Optional.of("XP-80C"), settings.rolePrinter("thermal"));
        assertEquals("", text(root, "printer-note-thermal"), "لفة: مفيش مقاس تتسأل عنه");
        assertEquals(Optional.empty(), settings.rolePrinter("normal"));
    }

    /** طابعة المكتب بتتسأل عن A4: بتعلنه أو لأ. */
    @Test
    void theOfficePrinterSaysWhetherItTakesItsPaper() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        PrintSettings settings = settings();
        Parent root = pane(settings, new FakePrinters("HP Laser", "XP-80C"));
        await("the default printer's paper", () -> PrintersPaneTest.<Label>node(root, "printer-note-normal")
                .getText().contains("Takes A4"));
        onFx(() -> {
            PrintersPaneTest.<ComboBox<String>>node(root, "printer-role-normal").setValue("XP-80C");
            return null;
        });
        await("the receipt printer's answer", () -> PrintersPaneTest.<Label>node(root, "printer-note-normal")
                .getText().contains("Does not list A4"));
        assertEquals(Optional.of("XP-80C"), settings.rolePrinter("normal"));
    }

    /** صفحة التجربة بتروح لطابعة الدور على ورقه، وفيها اسم الدور. */
    @Test
    void theTestPageGoesToTheRolesPrinterOnItsPaper() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        PrintSettings settings = settings();
        settings.rolePrinter("thermal", "XP-80C");
        FakePrinters printers = new FakePrinters("HP Laser", "XP-80C");
        Parent root = pane(settings, printers);
        await("the printers", () -> PrintersPaneTest.<ComboBox<String>>node(root, "printer-role-thermal")
                .getItems().contains("XP-80C"));
        onFx(() -> {
            PrintersPaneTest.<Button>node(root, "printer-test-thermal").fire();
            PrintersPaneTest.<Button>node(root, "printer-test-normal").fire();
            return null;
        });
        await("two test pages", () -> printers.jobs.size() == 2);
        Job thermal = printers.jobs.stream().filter(job -> job.printer().equals("XP-80C")).findFirst().orElseThrow();
        assertTrue(thermal.paper().roll());
        try (PdfPages pages = PdfPages.open(thermal.pdf())) {
            assertEquals(1, pages.count());
            assertEquals(Paper.ROLL_80.width(), pages.width(0), 0.5f);
        }
        Job normal = printers.jobs.stream().filter(job -> job.printer().equals("HP Laser")).findFirst().orElseThrow();
        assertEquals(Paper.A4, normal.paper(), "الدور بلا طابعة: الافتراضية، وعلى A4");
        await("the status", () -> PrintersPaneTest.<Label>node(root, "printers-status").getText()
                .contains("was sent to"));
    }

    /** الدرج: الإعدادات بتتحفظ مع أول تغيير، وزر الفتح بيبعت النبضة لطابعة دوره، ورسالة الفشل هي رسالة المكتبة. */
    @Test
    void theDrawerIsSavedAndOpenedThroughItsRole() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        PrintSettings settings = settings();
        settings.rolePrinter("thermal", "XP-80C");
        FakePrinters printers = new FakePrinters("HP Laser", "XP-80C");
        Parent root = pane(settings, printers);
        assertTrue(onFx(() -> PrintersPaneTest.<Button>node(root, "drawer-open").isDisable()), "مفيش درج لسه");
        assertEquals(DrawerSettings.NONE, settings.drawer());

        onFx(() -> {
            PrintersPaneTest.<CheckBox>node(root, "drawer-fitted").setSelected(true);
            PrintersPaneTest.<ComboBox<String>>node(root, "drawer-role").setValue("thermal");
            PrintersPaneTest.<ComboBox<Integer>>node(root, "drawer-pin").setValue(5);
            PrintersPaneTest.<ComboBox<Integer>>node(root, "drawer-pulse").setValue(200);
            return null;
        });
        assertEquals(DrawerSettings.NONE.withFitted(true).withRole("thermal").withPin(5).withPulseMs(200),
                settings.drawer());

        onFx(() -> {
            PrintersPaneTest.<Button>node(root, "drawer-open").fire();
            return null;
        });
        await("the pulse", () -> printers.pulses.size() == 1);
        assertEquals(new Pulse("XP-80C", 5, 200), printers.pulses.getFirst());
        await("the status", () -> PrintersPaneTest.<Label>node(root, "printers-status").getText().contains("XP-80C"));

        printers.drawerFailure = new ReportException("The driver takes no raw bytes. Use Generic / Text Only.");
        onFx(() -> {
            PrintersPaneTest.<Button>node(root, "drawer-open").fire();
            return null;
        });
        await("the failure", () -> PrintersPaneTest.<Label>node(root, "printers-status").getText()
                .contains("Generic / Text Only"));
        assertFalse(onFx(() -> PrintersPaneTest.<Button>node(root, "drawer-open").isDisable()), "يتجرّب تاني");
    }

    /** نبضة محفوظة مش من القائمة بتفضل زي ما هي، وشاشة بلا درج ما فيهاش خاناته. */
    @Test
    void aSavedPulseOutsideTheListIsKept() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        PrintSettings settings = settings();
        settings.drawer(DrawerSettings.NONE.withFitted(true).withPulseMs(120));
        Parent root = pane(settings, new FakePrinters("XP-80C"));
        assertEquals(120, onFx(() -> PrintersPaneTest.<ComboBox<Integer>>node(root, "drawer-pulse").getValue()));
        onFx(() -> {
            PrintersPaneTest.<ComboBox<Integer>>node(root, "drawer-pin").setValue(5);
            return null;
        });
        assertEquals(120, settings.drawer().pulseMs());

        Parent without = onFx(() -> {
            Parent built = PrintersPane.of(settings()).drawer(false).build();
            new Scene(built);
            built.applyCss();
            return built;
        });
        assertTrue(onFx(() -> without.lookup("#drawer-fitted") == null));
    }
}
