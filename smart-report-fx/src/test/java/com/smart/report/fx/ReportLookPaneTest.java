package com.smart.report.fx;

import com.smart.report.pdf.ColorSet;
import com.smart.report.pdf.PageNumberStyle;
import com.smart.report.pdf.ReportLook;
import javafx.application.Platform;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.util.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** شاشة شكل التقارير على JavaFX حقيقي. على جهاز بلا شاشة الاختبارات بتتخطى. */
class ReportLookPaneTest {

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

    private record Screen(ReportLookPane pane, Parent root, List<ReportLook> changes) {
        ReportLook last() {
            return changes.getLast();
        }
    }

    private static Screen screen(ReportLook look) throws Exception {
        List<ReportLook> changes = new CopyOnWriteArrayList<>();
        return onFx(() -> {
            ReportLookPane pane = ReportLookPane.of(look).rightToLeft(false).user("Omar").onChange(changes::add);
            pane.settle = Duration.millis(40);
            Parent root = pane.build();
            new Scene(root, 1000, 700);
            // منطقة التمرير بتحط محتواها في الشاشة لما الـ skin يتبني.
            root.applyCss();
            root.layout();
            return new Screen(pane, root, changes);
        });
    }

    private static void tick(Screen screen, String id, boolean value) throws Exception {
        onFx(() -> {
            ReportLookPaneTest.<CheckBox>node(screen.root(), id).setSelected(value);
            return null;
        });
    }

    @Test
    void theControlsShowTheLookTheyAreGiven() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        ReportLook look = ReportLook.DEFAULT.withColorSet(ColorSet.MAROON).withInkSaver(true).withGrid(false)
                .withStripes(true).withTextScale(1.2f).withTotalsFontSize(12).withCompactRows(true)
                .withPageNumbers(PageNumberStyle.SLASH).withPrintedLine(true, true).withPrePrinted(35)
                .withReportParts(false, true, false).withClosingLine(true, "Thank you");
        Screen screen = screen(look);
        onFx(() -> {
            Parent root = screen.root();
            assertEquals(ColorSet.MAROON, ReportLookPaneTest.<ComboBox<Object>>node(root, "look-colours").getValue());
            assertTrue(ReportLookPaneTest.<ColorPicker>node(root, "look-custom-colour").isDisable());
            assertTrue(ReportLookPaneTest.<CheckBox>node(root, "look-ink-saver").isSelected());
            assertFalse(ReportLookPaneTest.<CheckBox>node(root, "look-grid").isSelected());
            assertTrue(ReportLookPaneTest.<CheckBox>node(root, "look-stripes").isSelected());
            assertEquals(120, ReportLookPaneTest.<Spinner<Integer>>node(root, "look-text-size").getValue());
            assertEquals(12, ReportLookPaneTest.<Spinner<Integer>>node(root, "look-totals-size").getValue());
            assertTrue(ReportLookPaneTest.<CheckBox>node(root, "look-compact").isSelected());
            assertEquals(PageNumberStyle.SLASH,
                    ReportLookPaneTest.<ComboBox<PageNumberStyle>>node(root, "look-page-numbers").getValue());
            assertEquals(35, ReportLookPaneTest.<Spinner<Integer>>node(root, "look-top-space").getValue());
            assertFalse(ReportLookPaneTest.<Spinner<Integer>>node(root, "look-top-space").isDisable());
            assertFalse(ReportLookPaneTest.<CheckBox>node(root, "look-report-letterhead").isSelected());
            assertTrue(ReportLookPaneTest.<CheckBox>node(root, "look-report-title").isSelected());
            assertEquals("Thank you", ReportLookPaneTest.<TextField>node(root, "look-closing-text").getText());
            return null;
        });
        assertTrue(screen.changes().isEmpty(), "عرض الشكل مش تغيير");
        assertEquals(look, screen.pane().look());
    }

    /** جملة المحل فيها حرف مش في أي خط: المعاينة بتقول أنهي حرف، قبل ما تقاريره تقف وقت الطباعة. */
    @Test
    void thePreviewNamesACharacterThatCannotBePrinted() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        String emoji = "\uD83E\uDDFE";
        Screen screen = screen(ReportLook.DEFAULT.withClosingLine(true, "Thank you " + emoji));
        await("the character", () -> ReportLookPaneTest.<Label>node(screen.root(), "look-status").getText()
                .contains("«" + emoji + "» (U+1F9FE): Thank you " + emoji));
    }

    /** كل تحكم بيبلّغ بالشكل الجديد، والباقي زي ما هو. */
    @Test
    void everyControlReportsTheNewLook() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        Screen screen = screen(ReportLook.DEFAULT);
        Parent root = screen.root();

        tick(screen, "look-ink-saver", true);
        assertEquals(ReportLook.DEFAULT.withInkSaver(true), screen.last());
        tick(screen, "look-ink-saver", false);
        tick(screen, "look-grid", false);
        tick(screen, "look-stripes", true);
        tick(screen, "look-compact", true);
        tick(screen, "look-printed-date", true);
        tick(screen, "look-printed-user", true);
        ReportLook expected = ReportLook.DEFAULT.withGrid(false).withStripes(true).withCompactRows(true)
                .withPrintedLine(true, true);
        assertEquals(expected, screen.last());

        onFx(() -> {
            ReportLookPaneTest.<ComboBox<Object>>node(root, "look-colours").setValue(ColorSet.BLUE);
            ReportLookPaneTest.<Spinner<Integer>>node(root, "look-text-size").getValueFactory().setValue(85);
            ReportLookPaneTest.<Spinner<Integer>>node(root, "look-totals-size").getValueFactory().setValue(14);
            ReportLookPaneTest.<ComboBox<PageNumberStyle>>node(root, "look-page-numbers")
                    .setValue(PageNumberStyle.SLASH);
            return null;
        });
        expected = expected.withColorSet(ColorSet.BLUE).withTextScale(0.85f).withTotalsFontSize(14)
                .withPageNumbers(PageNumberStyle.SLASH);
        assertEquals(expected, screen.last());

        // حجم إجمالي أصغر من أصغر خط = زي الصفوف، مش خطأ.
        onFx(() -> {
            ReportLookPaneTest.<Spinner<Integer>>node(root, "look-totals-size").getValueFactory().setValue(3);
            return null;
        });
        assertEquals(0f, screen.last().totalsFontSize());

        tick(screen, "look-pre-printed", true);
        assertEquals(40f, screen.last().prePrintedTopMm(), "المسافة المعروضة");
        onFx(() -> {
            ReportLookPaneTest.<Spinner<Integer>>node(root, "look-top-space").getValueFactory().setValue(25);
            return null;
        });
        assertEquals(25f, screen.last().prePrintedTopMm());
        tick(screen, "look-pre-printed", false);
        assertFalse(screen.last().prePrinted());

        tick(screen, "look-report-letterhead", false);
        tick(screen, "look-report-subtitle", false);
        onFx(() -> {
            ReportLookPaneTest.<TextField>node(root, "look-closing-text").setText("شكرا لتعاملكم");
            return null;
        });
        assertFalse(screen.last().reportLetterhead());
        assertTrue(screen.last().reportTitle());
        assertFalse(screen.last().reportSubtitle());
        assertEquals("شكرا لتعاملكم", screen.last().closingText());
        tick(screen, "look-closing", false);
        assertFalse(screen.last().closingLine());
        assertTrue(onFx(() -> ReportLookPaneTest.<TextField>node(root, "look-closing-text").isDisable()));
        assertEquals(screen.last(), ReportLook.decode(screen.last().encode()), "اللي بيتبلّغ بيتحفظ ويتقري");
    }

    /** قيمة محفوظة خانتها ما تعرضهاش بدقتها (حجم 36.5، مسافة 37.5 مم، نسبة 1.123): تغيير اختيار تاني ما يغيّرهاش. */
    @Test
    void untouchedNumbersKeepTheirSavedValue() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        ReportLook saved = ReportLook.DEFAULT.withTotalsFontSize(36.5f).withPrePrinted(37.5f).withTextScale(1.123f);
        Screen screen = screen(saved);
        tick(screen, "look-grid", false);
        assertEquals(saved.withGrid(false), screen.last());
        tick(screen, "look-compact", true);
        assertEquals(36.5f, screen.last().totalsFontSize());
        assertEquals(37.5f, screen.last().prePrintedTopMm());
        assertEquals(1.123f, screen.last().textScale());

        onFx(() -> {
            ReportLookPaneTest.<Spinner<Integer>>node(screen.root(), "look-top-space").getValueFactory().setValue(45);
            ReportLookPaneTest.<Spinner<Integer>>node(screen.root(), "look-totals-size").getValueFactory().setValue(40);
            return null;
        });
        assertEquals(45f, screen.last().prePrintedTopMm(), "اللي اتغيّر بياخد قيمته الجديدة");
        assertEquals(40f, screen.last().totalsFontSize());
        assertEquals(1.123f, screen.last().textScale());
    }

    @Test
    void aColourOfTheShopsOwnAndTheDefaultAgain() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        Screen screen = screen(ReportLook.DEFAULT.withColorSet(ColorSet.GREEN));
        Parent root = screen.root();
        onFx(() -> {
            ReportLookPaneTest.<ComboBox<Object>>node(root, "look-colours").setValue(ReportLookPane.OWN_COLOUR);
            return null;
        });
        assertTrue(screen.last().baseColor().isPresent(), "لون خاص من أول اختيار");
        assertFalse(onFx(() -> ReportLookPaneTest.<ColorPicker>node(root, "look-custom-colour").isDisable()));
        onFx(() -> {
            ReportLookPaneTest.<ColorPicker>node(root, "look-custom-colour").setValue(ReportLookPane.rgb(0x0A4A3B));
            return null;
        });
        assertEquals(0x0A4A3B, screen.last().baseColor().orElseThrow());
        assertEquals(0x0A4A3B, ReportLookPane.rgb(ReportLookPane.rgb(0x0A4A3B)));

        onFx(() -> {
            ReportLookPaneTest.<Button>node(root, "look-restore").fire();
            return null;
        });
        assertEquals(ReportLook.DEFAULT, screen.last());
        assertEquals(ColorSet.GREY, onFx(() -> ReportLookPaneTest.<ComboBox<Object>>node(root, "look-colours").getValue()));
        assertEquals(ReportLook.DEFAULT, screen.pane().look());
    }

    /** المعاينة صفحة حقيقية: بتترسم، وبتتغير مع الشكل ومع نوع العينة، والإيصال أضيق من الصفحة. */
    @Test
    void thePreviewIsDrawnAndFollowsTheLookAndTheSample() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        Screen screen = screen(ReportLook.DEFAULT);
        Parent root = screen.root();
        ImageView view = node(root, "look-preview");
        await("the first preview", () -> view.getImage() != null);
        Image report = onFx(view::getImage);
        assertEquals(210.0 / 297.0, report.getWidth() / report.getHeight(), 0.01, "صفحة A4");

        tick(screen, "look-stripes", true);
        await("the preview after a change", () -> view.getImage() != report);
        Image striped = onFx(view::getImage);
        assertNotSame(report, striped);

        onFx(() -> {
            ReportLookPaneTest.<ToggleButton>node(root, "look-sample-receipt").setSelected(true);
            return null;
        });
        await("the receipt preview", () -> view.getImage() != striped);
        Image receipt = onFx(view::getImage);
        assertEquals(80 / 25.4 * 72 * 1.6, receipt.getWidth(), 2.0, "لفة 80 مم");

        // تغييرات ورا بعض: آخر واحد هو اللي بيفضل معروض.
        for (int i = 0; i < 6; i++) {
            tick(screen, "look-grid", i % 2 == 0);
        }
        tick(screen, "look-ink-saver", true);
        Thread.sleep(600);
        await("the last preview", () -> view.getImage() != receipt);
        Image settled = onFx(view::getImage);
        Thread.sleep(400);
        assertEquals(settled, onFx(view::getImage), "مفيش رسمة قديمة بتيجي بعد الأخيرة");
        assertEquals("", onFx(() -> ReportLookPaneTest.<javafx.scene.control.Label>node(root, "look-status").getText()));
    }
}
