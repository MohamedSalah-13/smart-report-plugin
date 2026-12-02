package com.smart.report.fx;

import com.smart.report.ReportException;
import com.smart.report.pdf.Align;
import com.smart.report.pdf.Paper;
import com.smart.report.pdf.PdfDocument;
import com.smart.report.print.DrawerSettings;
import com.smart.report.print.PrintSettings;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * A ready-made screen for the printers of this computer: the printer of each role
 * ({@link PrintSettings#rolePrinter}) with a clear mark when it is not installed, what it says about paper, and a
 * test page; and the cash drawer ({@link PrintSettings#drawer()}) with a button that opens it now. Every change is
 * saved at once in the {@link PrintSettings}.
 *
 * <pre>{@code
 * Parent pane = PrintersPane.of(settings)
 *         .rightToLeft(true)
 *         .roleLabel("thermal", "طابعة الإيصالات").paper("thermal", Paper.ROLL_80)
 *         .build();
 * printersTab.setContent(pane);
 * }</pre>
 *
 * <p>It goes beside {@link PrintSettingsPane}, which sets how each kind of document is printed; this one answers
 * "which printer is the receipt printer, and does it work". Printer names are read, and test pages and the drawer
 * pulse are sent, on a background thread. {@link #build()} is called from the UI thread.</p>
 */
public final class PrintersPane {

    private static final Logger log = LoggerFactory.getLogger(PrintersPane.class);
    private static final int[] PULSES = {50, 100, 200};

    private final PrintSettings settings;
    private final Map<String, String> roleLabels = new HashMap<>();
    private final Map<String, Paper> rolePapers = new HashMap<>();
    private boolean rightToLeft = "ar".equals(java.util.Locale.getDefault().getLanguage());
    private boolean drawer = true;
    /** The printers; tests replace it. */
    PreviewSystem system = PreviewSystem.REAL;

    private PrintersPane(PrintSettings settings) {
        this.settings = Objects.requireNonNull(settings, "settings");
    }

    public static PrintersPane of(PrintSettings settings) {
        return new PrintersPane(settings);
    }

    /** The screen direction and text language: Arabic (by default, if the computer's language is) or English. */
    public PrintersPane rightToLeft(boolean value) {
        this.rightToLeft = value;
        return this;
    }

    /** The role's name on the screen instead of its key: {@code roleLabel("thermal", "طابعة الإيصالات")}. */
    public PrintersPane roleLabel(String role, String label) {
        check(role);
        roleLabels.put(role, Objects.requireNonNull(label, "label"));
        return this;
    }

    /**
     * The paper the role usually prints on, for its test page and its paper check: {@code Paper.ROLL_80} for the
     * receipt printer. A4 unless set.
     */
    public PrintersPane paper(String role, Paper paper) {
        check(role);
        rolePapers.put(role, Objects.requireNonNull(paper, "paper"));
        return this;
    }

    /** Whether the screen has the cash drawer block; a program without a till leaves it out. On unless set. */
    public PrintersPane drawer(boolean shown) {
        this.drawer = shown;
        return this;
    }

    private void check(String role) {
        if (!settings.roles().contains(role)) {
            throw new IllegalArgumentException("Unknown role: " + role + "; the roles are " + settings.roles());
        }
    }

    /** The screen. Each call builds a new one, read from the settings as they are now. */
    public Parent build() {
        return new View().root;
    }

    String roleName(String role) {
        return roleLabels.getOrDefault(role, role);
    }

    Paper paperOf(String role) {
        return rolePapers.getOrDefault(role, Paper.A4);
    }

    /** The test page of a role: who printed it, on what, and two codes a scanner should read. */
    PdfDocument testPage(String role, String printer) {
        Texts texts = texts();
        Paper paper = paperOf(role);
        PdfDocument page = rightToLeft ? PdfDocument.rtl(paper) : PdfDocument.ltr(paper);
        // اسم الطابعة من نظام التشغيل: حرف غريب فيه ما يمنعش صفحة التجربة.
        page.options(o -> o.withFailOnMissingGlyphs(false)).title(texts.testTitle())
                .field(texts.role(), roleName(role))
                .field(texts.printer(), printer)
                .field(texts.paper(), paper.name())
                .field(texts.time(), LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")))
                .text("أبجد هوز حطي كلمن ١٢٣ — The quick brown fox 0123456789", Align.CENTER)
                .barcode("TEST-123456", paper.roll() ? 10 : 12, Align.CENTER)
                .qrCode("smart-report test page", paper.roll() ? 24 : 28, Align.CENTER);
        return page;
    }

    private Texts texts() {
        return rightToLeft ? Texts.ARABIC : Texts.ENGLISH;
    }

    /** The screen texts. */
    record Texts(String printers, String systemDefault, String missing, String declares, String declaresNot,
                 String testPage, String testTitle, String role, String printer, String paper, String time,
                 String sent, String failed, String refresh,
                 String drawer, String fitted, String drawerPrinter, String pin, String pulse, String openNow,
                 String opened, String noPrinter) {

        static final Texts ARABIC = new Texts("الطابعات", "الطابعة الافتراضية",
                "الطابعة «%s» غير مثبتة على هذا الجهاز", "تقبل مقاس %s", "لا تعلن مقاس %s: راجع إعدادات الطابعة",
                "صفحة تجربة", "صفحة تجربة", "الدور", "الطابعة", "الورق", "الوقت",
                "أُرسلت صفحة التجربة إلى %s", "تعذرت طباعة صفحة التجربة: %s", "تحديث الطابعات",
                "درج النقدية", "في هذا الجهاز درج نقدية", "طابعة الدرج", "منفذ الدرج", "النبضة (ملّي ثانية)",
                "افتح الدرج الآن", "أُرسلت نبضة الفتح إلى %s", "لا توجد طابعة لهذا الدور ولا طابعة افتراضية");
        static final Texts ENGLISH = new Texts("Printers", "System default printer",
                "The printer \"%s\" is not installed on this computer", "Takes %s", "Does not list %s: check the"
                + " printer's settings",
                "Test page", "Test page", "Role", "Printer", "Paper", "Time",
                "The test page was sent to %s", "The test page could not be printed: %s", "Refresh printers",
                "Cash drawer", "This computer has a cash drawer", "Drawer printer", "Drawer pin", "Pulse (ms)",
                "Open the drawer now", "The opening pulse was sent to %s", "This role has no printer and there is no"
                + " default printer");
    }

    private final class View {
        final VBox root = new VBox(10);
        final Texts texts = texts();
        final Label status = new Label();
        final Map<String, RoleRow> rows = new LinkedHashMap<>();
        final CheckBox fitted = new CheckBox(texts.fitted());
        final ComboBox<String> drawerRole = new ComboBox<>();
        final ComboBox<Integer> pin = new ComboBox<>();
        final ComboBox<Integer> pulse = new ComboBox<>();
        final Button open = new Button(texts.openNow());
        /** The printers found on the computer; empty until the first answer. */
        List<String> installed = List.of();
        boolean listed;
        /** While the nodes are filled: that change is not from the user, so it is not saved. */
        boolean loading;

        View() {
            root.setPadding(new Insets(12));
            root.setNodeOrientation(rightToLeft ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
            status.setId("printers-status");
            status.setWrapText(true);

            Label title = heading(texts.printers());
            Button refresh = new Button(texts.refresh());
            refresh.setId("printers-refresh");
            refresh.setOnAction(event -> loadPrinters());
            GridPane grid = new GridPane();
            grid.setHgap(8);
            grid.setVgap(4);
            int line = 0;
            for (String role : settings.roles()) {
                RoleRow row = new RoleRow(role);
                rows.put(role, row);
                grid.addRow(line++, new Label(roleName(role)), row.printer, row.test);
                grid.add(row.note, 1, line++, 2, 1);
            }
            root.getChildren().addAll(new HBox(12, title, refresh), grid);
            if (drawer) {
                root.getChildren().addAll(heading(texts.drawer()), drawerBlock());
            }
            root.getChildren().add(status);
            loadPrinters();
        }

        private Label heading(String text) {
            Label label = new Label(text);
            label.setStyle("-fx-font-weight: bold;");
            return label;
        }

        private GridPane drawerBlock() {
            fitted.setId("drawer-fitted");
            drawerRole.setId("drawer-role");
            pin.setId("drawer-pin");
            pulse.setId("drawer-pulse");
            open.setId("drawer-open");
            DrawerSettings saved = settings.drawer();
            loading = true;
            try {
                fitted.setSelected(saved.fitted());
                drawerRole.getItems().add("");
                drawerRole.getItems().addAll(settings.roles());
                drawerRole.setConverter(named(role -> role == null || role.isEmpty() ? texts.systemDefault()
                        : roleName(role)));
                drawerRole.setValue(saved.role());
                pin.getItems().addAll(2, 5);
                pin.setValue(saved.pin());
                for (int value : PULSES) {
                    pulse.getItems().add(value);
                }
                // نبضة محفوظة برّه القائمة (من برنامج تاني) بتفضل معروضة ومحفوظة.
                if (!pulse.getItems().contains(saved.pulseMs())) {
                    pulse.getItems().add(saved.pulseMs());
                }
                pulse.setValue(saved.pulseMs());
            } finally {
                loading = false;
            }
            fitted.selectedProperty().addListener((property, old, now) -> saveDrawer());
            drawerRole.valueProperty().addListener((property, old, now) -> saveDrawer());
            pin.valueProperty().addListener((property, old, now) -> saveDrawer());
            pulse.valueProperty().addListener((property, old, now) -> saveDrawer());
            open.setOnAction(event -> openDrawer());
            enableDrawer();
            GridPane grid = new GridPane();
            grid.setHgap(8);
            grid.setVgap(6);
            grid.add(fitted, 0, 0, 2, 1);
            grid.addRow(1, new Label(texts.drawerPrinter()), drawerRole);
            grid.addRow(2, new Label(texts.pin()), pin);
            grid.addRow(3, new Label(texts.pulse()), pulse);
            grid.add(open, 1, 4);
            return grid;
        }

        private void enableDrawer() {
            boolean off = !fitted.isSelected();
            drawerRole.setDisable(off);
            pin.setDisable(off);
            pulse.setDisable(off);
            open.setDisable(off);
        }

        private void saveDrawer() {
            if (loading) {
                return;
            }
            enableDrawer();
            settings.drawer(DrawerSettings.NONE.withFitted(fitted.isSelected())
                    .withRole(drawerRole.getValue() == null ? "" : drawerRole.getValue())
                    .withPin(pin.getValue() == null ? 2 : pin.getValue())
                    .withPulseMs(pulse.getValue() == null ? 100 : pulse.getValue()));
        }

        /** The pulse goes through the printer of the drawer's role as it is set now, off the UI thread. */
        private void openDrawer() {
            DrawerSettings chosen = settings.drawer();
            String printer = chosen.role().isEmpty() ? null : settings.rolePrinter(chosen.role()).orElse(null);
            open.setDisable(true);
            background("printers-drawer", () -> {
                String name = printer != null ? printer : system.defaultPrinter().orElse(null);
                if (name == null) {
                    return texts.noPrinter();
                }
                try {
                    system.openCashDrawer(name, chosen.pin(), chosen.pulseMs());
                    return String.format(texts.opened(), name);
                } catch (ReportException e) {
                    log.warn("The cash drawer could not be opened through {}", name, e);
                    // رسالة المكتبة نفسها: فيها الحل لدرايفر ما بياخدش بايتات خام.
                    return e.getMessage();
                }
            }, message -> {
                status.setText(message);
                enableDrawer();
            });
        }

        /** Reads the installed printer names on a background thread, then fills every list and mark. */
        private void loadPrinters() {
            background("printers-list", () -> {
                try {
                    return system.printerNames();
                } catch (RuntimeException e) {
                    log.warn("Listing the printers failed", e);
                    return List.<String>of();
                }
            }, names -> {
                installed = names;
                listed = true;
                for (RoleRow row : rows.values()) {
                    row.show();
                }
            });
        }

        private <T> void background(String name, java.util.concurrent.Callable<T> work,
                                    java.util.function.Consumer<T> done) {
            Thread thread = new Thread(() -> {
                T result;
                try {
                    result = work.call();
                } catch (Exception e) {
                    log.warn("{} failed", name, e);
                    return;
                }
                Platform.runLater(() -> done.accept(result));
            }, name);
            thread.setDaemon(true);
            thread.start();
        }

        /** The row of one role: its printer, a note under it, and its test page. */
        private final class RoleRow {
            final String role;
            final ComboBox<String> printer = new ComboBox<>();
            final Label note = new Label();
            final Button test = new Button(texts.testPage());

            RoleRow(String role) {
                this.role = role;
                printer.setId("printer-role-" + role);
                note.setId("printer-note-" + role);
                test.setId("printer-test-" + role);
                note.setWrapText(true);
                printer.setConverter(named(name -> name == null || name.isEmpty() ? texts.systemDefault() : name));
                String saved = settings.rolePrinter(role).orElse("");
                loading = true;
                try {
                    printer.getItems().add("");
                    if (!saved.isEmpty()) {
                        printer.getItems().add(saved);
                    }
                    printer.setValue(saved);
                } finally {
                    loading = false;
                }
                printer.valueProperty().addListener((property, old, chosen) -> {
                    if (!loading) {
                        settings.rolePrinter(role, chosen);
                        note();
                    }
                });
                test.setOnAction(event -> test());
            }

            /** After the printers are listed: the list, without changing the choice, and the note. */
            void show() {
                loading = true;
                try {
                    String chosen = printer.getValue();
                    List<String> items = new ArrayList<>();
                    items.add("");
                    items.addAll(installed);
                    // الطابعة المحفوظة بتفضل في القائمة حتى لو مش مثبتة: المحل يشوفها ويغيّرها بنفسه.
                    if (chosen != null && !chosen.isEmpty() && !installed.contains(chosen)) {
                        items.add(chosen);
                    }
                    printer.getItems().setAll(items);
                    printer.setValue(chosen);
                } finally {
                    loading = false;
                }
                note();
            }

            /** Under the printer: that it is not installed, in red; or what it says about the role's paper. */
            private void note() {
                String chosen = printer.getValue() == null ? "" : printer.getValue();
                note.setStyle("");
                note.setText("");
                if (!listed) {
                    return;
                }
                if (!chosen.isEmpty() && !installed.contains(chosen)) {
                    note.setStyle("-fx-text-fill: #C62828;");
                    note.setText(String.format(texts.missing(), chosen));
                    return;
                }
                Paper paper = paperOf(role);
                if (paper.roll()) {
                    return;
                }
                background("printers-paper", () -> {
                    String name = chosen.isEmpty() ? system.defaultPrinter().orElse(null) : chosen;
                    if (name == null) {
                        return "";
                    }
                    try {
                        return String.format(system.declaresPaper(name, paper) ? texts.declares()
                                : texts.declaresNot(), paper.name());
                    } catch (ReportException | RuntimeException e) {
                        return "";
                    }
                }, text -> {
                    // المستخدم غيّر الطابعة والسؤال لسه بيترد: الرد القديم ما يتكتبش.
                    if (chosen.equals(printer.getValue() == null ? "" : printer.getValue())) {
                        note.setText(text);
                    }
                });
            }

            private void test() {
                String chosen = printer.getValue() == null ? "" : printer.getValue();
                test.setDisable(true);
                background("printers-test", () -> {
                    String name = chosen.isEmpty() ? system.defaultPrinter().orElse(null) : chosen;
                    if (name == null) {
                        return texts.noPrinter();
                    }
                    try {
                        system.print(testPage(role, name).toBytes(), name, paperOf(role), 1);
                        return String.format(texts.sent(), name);
                    } catch (ReportException | RuntimeException e) {
                        log.warn("The test page could not be printed on {}", name, e);
                        return String.format(texts.failed(), e.getMessage());
                    }
                }, message -> {
                    status.setText(message);
                    test.setDisable(false);
                });
            }
        }
    }

    private static <T> StringConverter<T> named(Function<T, String> name) {
        return new StringConverter<>() {
            @Override
            public String toString(T value) {
                return name.apply(value);
            }

            @Override
            public T fromString(String text) {
                return null;
            }
        };
    }
}
