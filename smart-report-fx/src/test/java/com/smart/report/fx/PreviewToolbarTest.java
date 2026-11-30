package com.smart.report.fx;

import com.smart.report.pdf.Paper;
import com.smart.report.pdf.PdfDocument;
import com.smart.report.pdf.PrintOptions;
import javafx.application.Platform;
import javafx.geometry.Bounds;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Labeled;
import javafx.scene.control.ListCell;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.BorderPane;
import javafx.scene.text.Text;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * شريط المعاينة مقروء كله: النص المرسوم نفسه (مش العرض المطلوب بس) بيتقارن بنص كل عنصر، على العرض الافتراضي
 * وعلى شاشة ضيقة، في الاتجاهين.
 */
class PreviewToolbarTest {

    /** النافذة بتاخد 92% من الشاشة بحد أقصى 880: 736 = شاشة 800، و880 = شاشة 1024 وأكبر. */
    private static final double DEFAULT_WIDTH = 880;
    private static final double NARROW_WIDTH = 736;

    /** خط أكبر وأزرار أوسع، زي ثيم برنامج بيستخدم المكتبة. */
    private static final String LARGE = """
            .root { -fx-font-size: 20px; }
            .button { -fx-padding: 8 14 8 14; }
            .text-input { -fx-padding: 6 10 6 10; }
            """;

    private static boolean toolkit;

    @TempDir
    Path folder;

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

    @AfterEach
    void closeWindows() throws Exception {
        if (toolkit) {
            onFx(() -> {
                for (Window window : List.copyOf(Window.getWindows())) {
                    window.hide();
                }
                return null;
            });
        }
    }

    /** طابعة اسمها طويل: هي اللي مسموح لها تتقص. */
    private static final PreviewSystem PRINTERS = new PreviewSystem() {
        @Override
        public List<String> printerNames() {
            return List.of("HP LaserJet Pro MFP M428fdw (Network) - Accounting, second floor");
        }

        @Override
        public Optional<String> defaultPrinter() {
            return Optional.of(printerNames().get(0));
        }

        @Override
        public void print(byte[] pdf, String printer, Paper paper, int copies) {
            throw new AssertionError("nothing is printed here");
        }

        @Override
        public void print(byte[] pdf, String printer, Paper paper, PrintOptions options) {
            throw new AssertionError("nothing is printed here");
        }

        @Override
        public File chooseSaveFile(FileChooser chooser, Window owner) {
            return null;
        }
    };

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
    private static <T> T node(Stage stage, String id) {
        return (T) stage.getScene().lookup("#" + id);
    }

    private Stage open(boolean rightToLeft, boolean large, Paper... papers) throws Exception {
        PdfPreview preview = PdfPreview.of(paper -> PdfDocument.ltr(paper).text("text"))
                .papers(papers).rightToLeft(rightToLeft);
        preview.system = PRINTERS;
        if (large) {
            Path css = Files.writeString(folder.resolve("large.css"), LARGE);
            preview.stylesheet(css.toUri().toString());
        }
        Stage stage = onFx(() -> preview.show(null));
        await("the print button", () -> !PreviewToolbarTest.<Button>node(stage, "print").isDisabled());
        return stage;
    }

    /** بيغيّر عرض النافذة ويستنى المشهد ياخد العرض ده. */
    private static void width(Stage stage, double width) throws Exception {
        double frame = onFx(() -> stage.getWidth() - stage.getScene().getWidth());
        onFx(() -> {
            stage.setWidth(width);
            return null;
        });
        await("a width of " + width, () -> Math.abs(stage.getScene().getWidth() - (width - frame)) < 2);
        pulses(stage);
    }

    /** نبضتين عرض كاملتين: الترتيب اللي بيتفحص هو اللي المستخدم بيشوفه، مش ترتيب اتطلب بالإيد. */
    private static void pulses(Stage stage) throws Exception {
        for (int pulse = 0; pulse < 2; pulse++) {
            CompletableFuture<Void> drawn = new CompletableFuture<>();
            Platform.runLater(() -> {
                Runnable listener = new Runnable() {
                    @Override
                    public void run() {
                        stage.getScene().removePostLayoutPulseListener(this);
                        drawn.complete(null);
                    }
                };
                stage.getScene().addPostLayoutPulseListener(listener);
                Platform.requestNextPulse();
            });
            drawn.get(15, TimeUnit.SECONDS);
        }
    }

    private static Bounds inScene(Node node) {
        return node.localToScene(node.getLayoutBounds());
    }

    private static boolean inside(Bounds inner, Bounds outer) {
        return inner.getMinX() >= outer.getMinX() - 1 && inner.getMaxX() <= outer.getMaxX() + 1
                && inner.getMinY() >= outer.getMinY() - 1 && inner.getMaxY() <= outer.getMaxY() + 1;
    }

    private static Parent header(Stage stage) {
        return (Parent) ((BorderPane) stage.getScene().getRoot()).getTop();
    }

    /** العناصر بترتيب المشهد، من غير ما يدخل جوه العنصر نفسه. */
    private static List<Control> controls(Parent parent) {
        List<Control> found = new ArrayList<>();
        for (Node child : parent.getChildrenUnmodifiable()) {
            if (child instanceof Control control) {
                found.add(control);
            } else if (child instanceof Parent inner) {
                found.addAll(controls(inner));
            }
        }
        return found;
    }

    private static String name(Control control) {
        return control.getId() != null ? control.getId()
                : control instanceof Labeled labeled ? "label «" + labeled.getText() + "»" : control.toString();
    }

    /** كل حاجة مش مقروءة في الشريط؛ فاضية لما كله مظبوط. */
    private static List<String> faults(Stage stage) {
        List<String> faults = new ArrayList<>();
        Parent header = header(stage);
        List<Control> controls = controls(header);
        for (Control control : controls) {
            if (!inside(inScene(control), inScene(header))) {
                faults.add(name(control) + " is outside the header");
            }
            if (control instanceof Labeled labeled) {
                text(faults, name(control), labeled, labeled.getText());
            } else if (control instanceof TextField field) {
                text(faults, name(control), field,
                        field.getText().isEmpty() ? field.getPromptText() : field.getText());
            } else if (control instanceof Spinner<?> spinner) {
                text(faults, name(control), spinner.getEditor(), spinner.getEditor().getText());
            } else if (control instanceof ComboBox<?> combo && !"printer".equals(combo.getId())) {
                // الخلية الظاهرة ابن مباشر؛ الخلايا التانية في القائمة المقفولة.
                Labeled cell = (Labeled) combo.getChildrenUnmodifiable().stream()
                        .filter(ListCell.class::isInstance).findFirst().orElseThrow();
                text(faults, name(control), cell, cell.getText());
            } else if (control instanceof ComboBox<?> printer && printer.getWidth() < 100) {
                faults.add("printer is only " + printer.getWidth() + " wide");
            }
        }
        // الشريط على قد صفوفه: ارتفاع زيادة بياخد من مكان الورقة.
        double bottom = controls.stream().mapToDouble(control -> inScene(control).getMaxY()).max().orElseThrow();
        if (Math.abs(inScene(header).getMaxY() - bottom - 10) > 2) {
            faults.add("the header is " + inScene(header).getHeight() + " high and its rows end at " + bottom);
        }
        for (int i = 0; i < controls.size(); i++) {
            for (int j = i + 1; j < controls.size(); j++) {
                Bounds a = inScene(controls.get(i));
                Bounds b = inScene(controls.get(j));
                if (Math.min(a.getMaxX(), b.getMaxX()) - Math.max(a.getMinX(), b.getMinX()) > 0.5
                        && Math.min(a.getMaxY(), b.getMaxY()) - Math.max(a.getMinY(), b.getMinY()) > 0.5) {
                    faults.add(name(controls.get(i)) + " covers " + name(controls.get(j)));
                }
            }
        }
        return faults;
    }

    /** النص المرسوم هو النص المطلوب كله، وعرضه جوه العنصر بعد حوافه. */
    private static void text(List<String> faults, String name, Control owner, String wanted) {
        List<Text> shown = owner.lookupAll(".text").stream().filter(Text.class::isInstance).map(Text.class::cast)
                .filter(Text::isVisible).toList();
        Text drawn = shown.stream().filter(text -> text.getText().equals(wanted)).findFirst().orElse(null);
        if (drawn == null) {
            faults.add(name + " shows " + shown.stream().map(Text::getText).toList() + " instead of «" + wanted + "»");
            return;
        }
        double room = owner.getWidth() - owner.snappedLeftInset() - owner.snappedRightInset();
        if (drawn.getLayoutBounds().getWidth() > room + 1) {
            faults.add(name + " is " + drawn.getLayoutBounds().getWidth() + " wide in a room of " + room);
        } else if (!inside(inScene(drawn), inScene(owner))) {
            faults.add("the text of " + name + " runs out of it");
        }
    }

    private static Stream<Arguments> windows() {
        List<Paper[]> choices = List.of(
                new Paper[]{Paper.A4},
                new Paper[]{Paper.A4, Paper.A5},
                new Paper[]{Paper.A4.landscape(), Paper.A4, Paper.A5},
                new Paper[]{Paper.A4, Paper.A5, Paper.ROLL_80},
                new Paper[]{Paper.ROLL_80},
                new Paper[]{Paper.ROLL_80, Paper.ROLL_58});
        return choices.stream().flatMap(papers -> Stream.of(true, false).flatMap(rightToLeft ->
                Stream.of(false, true).map(large -> Arguments.of(
                        Stream.of(papers).map(PdfPreview::paperKey).toList()
                                + (rightToLeft ? " Arabic" : " English") + (large ? " large" : ""),
                        rightToLeft, large, papers))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("windows")
    void everyTextOfTheToolbarIsWhole(String name, boolean rightToLeft, boolean large, Paper[] papers)
            throws Exception {
        assumeTrue(toolkit, "no display");
        Stage stage = open(rightToLeft, large, papers);
        List<String> faults = new ArrayList<>();
        for (double width : new double[]{DEFAULT_WIDTH, NARROW_WIDTH, 1000}) {
            width(stage, width);
            faults.addAll(onFx(() -> faults(stage)).stream().map(fault -> (int) width + ": " + fault).toList());
            // وبأطول قيمة في عدد النسخ ومدى الصفحات.
            fill(stage, 99, "10-20");
            faults.addAll(onFx(() -> faults(stage)).stream().map(fault -> (int) width + " full: " + fault).toList());
            fill(stage, 1, "");
        }
        assertEquals(List.of(), faults);
    }

    private static void fill(Stage stage, int copies, String range) throws Exception {
        onFx(() -> {
            PreviewToolbarTest.<Spinner<Integer>>node(stage, "copies").getValueFactory().setValue(copies);
            if (node(stage, "pages") instanceof TextField pages) {
                pages.setText(range);
            }
            return null;
        });
        pulses(stage);
    }

    /** Tab بيمشي بنفس الترتيب القديم، والطباعة هي الزر الافتراضي، وكل صف بيبدأ من ناحية القراية. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theOrderOfTheControlsIsKept(boolean rightToLeft) throws Exception {
        assumeTrue(toolkit, "no display");
        Stage stage = open(rightToLeft, false, Paper.A4, Paper.A5);
        width(stage, DEFAULT_WIDTH);
        List<String> ids = List.of("printer", "paper", "copies", "pages", "two-sided", "save", "print");
        List<String> visited = onFx(() -> {
            List<String> order = new ArrayList<>();
            PreviewToolbarTest.<Node>node(stage, "printer").requestFocus();
            for (int i = 0; i < ids.size(); i++) {
                Node focused = stage.getScene().getFocusOwner();
                order.add(focused.getId());
                Node target = focused instanceof Spinner<?> spinner ? spinner.getEditor() : focused;
                target.fireEvent(new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB, false, false, false, false));
            }
            return order;
        });
        assertEquals(ids, visited);
        assertTrue(onFx(() -> PreviewToolbarTest.<Button>node(stage, "print").isDefaultButton()));

        onFx(() -> {
            for (int i = 1; i < ids.size(); i++) {
                Bounds before = inScene(node(stage, ids.get(i - 1)));
                Bounds after = inScene(node(stage, ids.get(i)));
                boolean sameRow = after.getMinY() < before.getMaxY() && before.getMinY() < after.getMaxY();
                if (sameRow) {
                    assertTrue(rightToLeft ? after.getMaxX() <= before.getMinX() : after.getMinX() >= before.getMaxX(),
                            ids.get(i) + " comes after " + ids.get(i - 1));
                }
            }
            // الحفظ والطباعة في الصف الأول، على آخر السطر.
            Bounds print = inScene(node(stage, "print"));
            double edge = rightToLeft ? print.getMinX() : stage.getScene().getWidth() - print.getMaxX();
            assertEquals(12, edge, 1, "print is at the end of the toolbar");
            assertEquals(inScene(node(stage, "printer")).getCenterY(), print.getCenterY(), 4, "in the first row");
            return null;
        });
    }

    /** لما الشريط ياخد صف زيادة، الورقة بتصغر على المكان اللي فضل وما يتغطاش منها حاجة. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void thePageFitsUnderATallerToolbar(boolean rightToLeft) throws Exception {
        assumeTrue(toolkit, "no display");
        Stage stage = open(rightToLeft, true, Paper.A4.landscape(), Paper.A5.landscape());
        onFx(() -> {
            stage.setHeight(640);
            return null;
        });
        width(stage, 1000);
        double wide = onFx(() -> header(stage).getLayoutBounds().getHeight());
        double room = onFx(() -> viewport(stage));
        width(stage, 600);
        double narrow = onFx(() -> header(stage).getLayoutBounds().getHeight());
        assertTrue(narrow > wide + 20, "one more row: " + narrow + " after " + wide);
        assertTrue(onFx(() -> viewport(stage)) < room - 20, "the page area gave up the height of the row");
        onFx(() -> {
            Bounds page = inScene(node(stage, "page-image"));
            ScrollPane scroll = (ScrollPane) ((BorderPane) stage.getScene().getRoot()).getCenter();
            assertEquals(inScene(header(stage)).getMaxY(), inScene(scroll).getMinY(), 1);
            assertTrue(inside(page, inScene(scroll)), page + " inside " + inScene(scroll));
            ImageView view = node(stage, "page-image");
            double tall = view.getFitHeight() + 2 * 18 + 2;
            double across = view.getFitWidth() + 2 * 18 + 2;
            assertTrue(Math.abs(tall - scroll.getViewportBounds().getHeight()) < 2
                    || Math.abs(across - scroll.getViewportBounds().getWidth()) < 2, "the whole page fills the area");
            return null;
        });
    }

    /** على كل عرض بالبكسل، الارتفاع المحسوب للشريط هو ارتفاع صفوفه بالظبط: لا صف مقصوص ولا مكان ضايع. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void theHeightIsThatOfTheRowsAtEveryWidth(boolean large) throws Exception {
        assumeTrue(toolkit, "no display");
        Stage stage = open(true, large, Paper.A4.landscape(), Paper.A4, Paper.A5);
        List<String> faults = onFx(() -> {
            Parent header = header(stage);
            List<String> found = new ArrayList<>();
            for (int width = 700; width <= 1400; width++) {
                header.resize(width, header.prefHeight(width));
                header.layout();
                int at = width;
                faults(stage).stream().map(fault -> at + ": " + fault).forEach(found::add);
            }
            return found;
        });
        assertEquals(List.of(), faults);
    }

    /** النافذة أضيق من أي شاشة: الطباعة والحفظ برضه بنصهم كله جوه النافذة. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void printAndSaveStayInAVeryNarrowWindow(boolean rightToLeft) throws Exception {
        assumeTrue(toolkit, "no display");
        Stage stage = open(rightToLeft, false, Paper.A4, Paper.A5);
        width(stage, 360);
        onFx(() -> {
            List<String> faults = new ArrayList<>();
            for (String id : List.of("save", "print")) {
                Button button = node(stage, id);
                text(faults, id, button, button.getText());
                assertTrue(inside(inScene(button), inScene(header(stage))), id + " " + inScene(button));
            }
            assertEquals(List.of(), faults);
            assertEquals(stage.getScene().getWidth(), inScene(header(stage)).getWidth(), 1);
            return null;
        });
    }

    private static double viewport(Stage stage) {
        return ((ScrollPane) ((BorderPane) stage.getScene().getRoot()).getCenter()).getViewportBounds().getHeight();
    }
}
