package com.smart.report.fx;

import com.smart.report.ReportException;
import com.smart.report.pdf.ColorSet;
import com.smart.report.pdf.PageNumberStyle;
import com.smart.report.pdf.Paper;
import com.smart.report.pdf.PdfDocument;
import com.smart.report.pdf.PdfPages;
import com.smart.report.pdf.ReportLook;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.NodeOrientation;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import javafx.util.StringConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

/**
 * A ready-made screen for the look of the reports ({@link ReportLook}): the colours, ink saving, the grid and the
 * striped rows, the text size, compact rows, the page numbers, the printed line, pre-printed paper, and what a
 * report shows; beside them a live preview of a real page in that look, as a report, an invoice or a receipt.
 *
 * <pre>{@code
 * ReportLookPane pane = ReportLookPane.of(ReportLook.decode(settings.get("report.look")))
 *         .rightToLeft(true)
 *         .user(currentUser.name())
 *         .onChange(look -> settings.put("report.look", look.encode()));
 * settingsTab.setContent(pane.build());
 * }</pre>
 *
 * <p>The pane neither loads nor saves: it starts from the look it is given and reports every change, so the
 * application stores the text where it wants (a database for the whole shop, or the preferences of one computer).
 * The preview is drawn on a background thread a moment after the last change, and a newer change always wins.
 * {@link #build()} is called from the UI thread.</p>
 */
public final class ReportLookPane {

    private static final Logger log = LoggerFactory.getLogger(ReportLookPane.class);
    /** The sample custom colour offered when the shop first switches from a ready set. */
    private static final int FIRST_CUSTOM_COLOR = 0x1F3A5F;
    /** The entry of the colours list that stands for a colour of the shop's own. */
    static final Object OWN_COLOUR = new Object();

    private ReportLook look;
    private boolean rightToLeft = "ar".equals(java.util.Locale.getDefault().getLanguage());
    private Paper paper = Paper.A4;
    private String user;
    private Consumer<ReportLook> onChange = changed -> { };
    /** How long the controls must be still before the preview is drawn; tests shorten it. */
    Duration settle = Duration.millis(300);

    private ReportLookPane(ReportLook look) {
        this.look = Objects.requireNonNull(look, "look");
    }

    /** A pane that starts from {@code look}: the saved one, or {@link ReportLook#DEFAULT}. */
    public static ReportLookPane of(ReportLook look) {
        return new ReportLookPane(look);
    }

    /** The screen direction and text language: Arabic (by default, if the computer's language is) or English. */
    public ReportLookPane rightToLeft(boolean value) {
        this.rightToLeft = value;
        return this;
    }

    /** The page paper of the preview; A4 unless set. The receipt preview is always an 80 mm roll. */
    public ReportLookPane paper(Paper value) {
        this.paper = Objects.requireNonNull(value, "paper");
        return this;
    }

    /** The user name shown in the preview's printed line. */
    public ReportLookPane user(String name) {
        this.user = name;
        return this;
    }

    /** Called on the UI thread with the new look after every change; store {@code look.encode()} there. */
    public ReportLookPane onChange(Consumer<ReportLook> listener) {
        this.onChange = Objects.requireNonNull(listener, "listener");
        return this;
    }

    /** The look as the controls show it now. */
    public ReportLook look() {
        return look;
    }

    /** The screen. Each call builds a new one from the current look. */
    public Parent build() {
        return new View().root;
    }

    /** The screen texts. */
    record Texts(String colours, String customColour, String inkSaver, String grid, String stripes,
                 String text, String textSize, String totalsSize, String sameAsRows, String compactRows,
                 String page, String pageNumbers, String numbersWords, String numbersSlash, String printedDate,
                 String printedUser, String prePrinted, String topSpace,
                 String reports, String letterhead, String title, String subtitle, String closing, String closingPrompt,
                 String restore, String previewReport, String previewInvoice, String previewReceipt, String failed) {

        static final Texts ARABIC = new Texts("الألوان", "لون خاص", "توفير الحبر (بلا خلفيات)", "خطوط الجدول",
                "صفوف مظللة بالتبادل",
                "النص", "حجم النص %", "حجم سطر الإجمالي", "مثل الصفوف", "صفوف مضغوطة (صفوف أكثر في الصفحة)",
                "الصفحة", "ترقيم الصفحات", "صفحة 1 من 3", "1 / 3", "تاريخ ووقت الطباعة",
                "اسم المستخدم الذي طبع", "ورق مطبوع عليه الترويسة", "المسافة الفارغة أعلى الصفحة (مم)",
                "التقارير", "بيانات المحل أعلى التقرير", "عنوان التقرير", "العنوان الفرعي (الفترة والفلاتر)",
                "سطر في نهاية التقرير", "اتركه فارغًا لجملة البرنامج",
                "استعادة الشكل الافتراضي", "تقرير", "فاتورة", "إيصال", "تعذر رسم المعاينة");
        static final Texts ENGLISH = new Texts("Colours", "Own colour", "Ink saver (no fills)", "Table grid",
                "Striped rows",
                "Text", "Text size %", "Totals row size", "As the rows", "Compact rows (more rows on a page)",
                "Page", "Page numbers", "Page 1 of 3", "1 / 3", "Date and time of printing",
                "Name of the user who printed", "Paper with a printed letterhead", "Empty space at the top (mm)",
                "Reports", "Shop details above the report", "Report title", "Subtitle (period and filters)",
                "A line at the end of the report", "Leave empty for the program's sentence",
                "Restore the default look", "Report", "Invoice", "Receipt", "The preview could not be drawn");
    }

    private Texts texts() {
        return rightToLeft ? Texts.ARABIC : Texts.ENGLISH;
    }

    /** What the preview shows. */
    private enum Sample { REPORT, INVOICE, RECEIPT }

    private final class View {
        final HBox root = new HBox(16);
        final Texts texts = texts();
        /** مجموعة جاهزة ({@link ColorSet})، أو {@link #OWN_COLOUR} للون خاص. */
        final ComboBox<Object> colours = new ComboBox<>();
        final ColorPicker custom = new ColorPicker();
        final CheckBox inkSaver = new CheckBox(texts.inkSaver());
        final CheckBox grid = new CheckBox(texts.grid());
        final CheckBox stripes = new CheckBox(texts.stripes());
        final Spinner<Integer> textSize = new Spinner<>(Math.round(ReportLook.MIN_TEXT_SCALE * 100),
                Math.round(ReportLook.MAX_TEXT_SCALE * 100), 100, 5);
        final Spinner<Integer> totalsSize = new Spinner<>(0, 72, 0);
        final CheckBox compact = new CheckBox(texts.compactRows());
        final ComboBox<PageNumberStyle> numbers = new ComboBox<>();
        final CheckBox printedDate = new CheckBox(texts.printedDate());
        final CheckBox printedUser = new CheckBox(texts.printedUser());
        final CheckBox prePrinted = new CheckBox(texts.prePrinted());
        final Spinner<Integer> topSpace = new Spinner<>(0, 200, 40, 5);
        final CheckBox letterhead = new CheckBox(texts.letterhead());
        final CheckBox title = new CheckBox(texts.title());
        final CheckBox subtitle = new CheckBox(texts.subtitle());
        final CheckBox closing = new CheckBox(texts.closing());
        final TextField closingText = new TextField();
        final Button restore = new Button(texts.restore());
        final ToggleGroup sample = new ToggleGroup();
        final ImageView page = new ImageView();
        final Label status = new Label();
        final PauseTransition pause = new PauseTransition(settle);
        final AtomicLong ticket = new AtomicLong();
        final ExecutorService worker = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "report-look-preview");
            thread.setDaemon(true);
            return thread;
        });
        /** True while the controls are being filled from a look: their listeners do nothing. */
        boolean filling;

        View() {
            root.setNodeOrientation(rightToLeft ? NodeOrientation.RIGHT_TO_LEFT : NodeOrientation.LEFT_TO_RIGHT);
            root.setPadding(new Insets(12));
            ids();
            colours.getItems().setAll((Object[]) ColorSet.values());
            colours.getItems().add(OWN_COLOUR);
            colours.setConverter(named(value -> value instanceof ColorSet set ? name(set) : texts.customColour()));
            numbers.getItems().setAll(PageNumberStyle.values());
            numbers.setConverter(named(value -> value == PageNumberStyle.SLASH ? texts.numbersSlash()
                    : texts.numbersWords()));
            totalsSize.getValueFactory().setConverter(new StringConverter<>() {
                @Override
                public String toString(Integer value) {
                    return value == null || value == 0 ? texts.sameAsRows() : value.toString();
                }

                @Override
                public Integer fromString(String text) {
                    try {
                        return Integer.parseInt(text.strip());
                    } catch (NumberFormatException notANumber) {
                        return 0;
                    }
                }
            });
            closingText.setPromptText(texts.closingPrompt());
            closingText.setTextFormatter(new javafx.scene.control.TextFormatter<String>(change ->
                    change.getControlNewText().length() <= ReportLook.MAX_CLOSING_TEXT ? change : null));

            VBox controls = new VBox(8,
                    heading(texts.colours()), new HBox(8, colours, custom), inkSaver, grid, stripes,
                    heading(texts.text()), labelled(texts.textSize(), textSize),
                    labelled(texts.totalsSize(), totalsSize), compact,
                    heading(texts.page()), labelled(texts.pageNumbers(), numbers), printedDate, printedUser,
                    prePrinted, labelled(texts.topSpace(), topSpace),
                    heading(texts.reports()), letterhead, title, subtitle, closing, closingText,
                    restore);
            controls.setPadding(new Insets(0, 10, 8, 10));
            for (Spinner<Integer> number : List.of(textSize, totalsSize, topSpace)) {
                number.setPrefWidth(110);
            }
            ScrollPane scroll = new ScrollPane(controls);
            scroll.setFitToWidth(true);
            scroll.setMinWidth(360);
            scroll.setPrefWidth(360);

            HBox switches = new HBox(6);
            for (Sample kind : Sample.values()) {
                ToggleButton button = new ToggleButton(switch (kind) {
                    case REPORT -> texts.previewReport();
                    case INVOICE -> texts.previewInvoice();
                    case RECEIPT -> texts.previewReceipt();
                });
                button.setId("look-sample-" + kind.name().toLowerCase(java.util.Locale.ROOT));
                button.setUserData(kind);
                button.setToggleGroup(sample);
                switches.getChildren().add(button);
            }
            sample.selectToggle(sample.getToggles().getFirst());
            // زرار المعاينة المختار ما يتشالش اختياره بضغطة تانية.
            sample.selectedToggleProperty().addListener((property, old, chosen) -> {
                if (chosen == null) {
                    sample.selectToggle(old);
                } else {
                    draw();
                }
            });
            page.setPreserveRatio(true);
            page.setSmooth(true);
            ScrollPane paperPane = new ScrollPane(page);
            paperPane.setFitToWidth(true);
            // ملء العرض: الصفحة بعرض المكان المتاح لها.
            page.fitWidthProperty().bind(paperPane.widthProperty().subtract(24));
            VBox.setVgrow(paperPane, Priority.ALWAYS);
            VBox preview = new VBox(8, switches, paperPane, status);
            HBox.setHgrow(preview, Priority.ALWAYS);
            preview.setMinWidth(260);
            root.getChildren().addAll(scroll, preview);

            fill(look);
            listen();
            pause.setOnFinished(done -> draw());
            draw();
        }

        private void ids() {
            colours.setId("look-colours");
            custom.setId("look-custom-colour");
            inkSaver.setId("look-ink-saver");
            grid.setId("look-grid");
            stripes.setId("look-stripes");
            textSize.setId("look-text-size");
            totalsSize.setId("look-totals-size");
            compact.setId("look-compact");
            numbers.setId("look-page-numbers");
            printedDate.setId("look-printed-date");
            printedUser.setId("look-printed-user");
            prePrinted.setId("look-pre-printed");
            topSpace.setId("look-top-space");
            letterhead.setId("look-report-letterhead");
            title.setId("look-report-title");
            subtitle.setId("look-report-subtitle");
            closing.setId("look-closing");
            closingText.setId("look-closing-text");
            restore.setId("look-restore");
            page.setId("look-preview");
            status.setId("look-status");
            status.setWrapText(true);
        }

        /** Shows {@code value} in the controls without reporting a change. */
        private void fill(ReportLook value) {
            filling = true;
            try {
                boolean own = value.baseColor().isPresent();
                colours.setValue(own ? OWN_COLOUR : value.colorSet());
                custom.setValue(rgb(value.baseColor().orElse(FIRST_CUSTOM_COLOR)));
                inkSaver.setSelected(value.inkSaver());
                grid.setSelected(value.grid());
                stripes.setSelected(value.stripes());
                textSize.getValueFactory().setValue(Math.round(value.textScale() * 100));
                totalsSize.getValueFactory().setValue(shownTotals(value));
                compact.setSelected(value.compactRows());
                numbers.setValue(value.pageNumbers());
                printedDate.setSelected(value.printedDate());
                printedUser.setSelected(value.printedUser());
                prePrinted.setSelected(value.prePrinted());
                if (value.prePrinted()) {
                    topSpace.getValueFactory().setValue(Math.round(value.prePrintedTopMm()));
                }
                letterhead.setSelected(value.reportLetterhead());
                title.setSelected(value.reportTitle());
                subtitle.setSelected(value.reportSubtitle());
                closing.setSelected(value.closingLine());
                closingText.setText(value.closingText());
                enable();
            } finally {
                filling = false;
            }
        }

        private void enable() {
            custom.setDisable(colours.getValue() != OWN_COLOUR);
            topSpace.setDisable(!prePrinted.isSelected());
            closingText.setDisable(!closing.isSelected());
        }

        private void listen() {
            for (CheckBox box : new CheckBox[]{inkSaver, grid, stripes, compact, printedDate, printedUser, prePrinted,
                    letterhead, title, subtitle, closing}) {
                box.selectedProperty().addListener((property, old, now) -> changed());
            }
            colours.valueProperty().addListener((property, old, now) -> changed());
            custom.valueProperty().addListener((property, old, now) -> changed());
            numbers.valueProperty().addListener((property, old, now) -> changed());
            textSize.valueProperty().addListener((property, old, now) -> changed());
            totalsSize.valueProperty().addListener((property, old, now) -> changed());
            topSpace.valueProperty().addListener((property, old, now) -> changed());
            closingText.textProperty().addListener((property, old, now) -> changed());
            restore.setOnAction(event -> {
                fill(ReportLook.DEFAULT);
                changed();
            });
        }

        /** Reads the controls into a look, reports it, and schedules the preview. */
        private void changed() {
            if (filling) {
                return;
            }
            enable();
            // القيمة الرقمية اللي المستخدم ما لمسهاش بتفضل بدقتها: حجم 36 أو مسافة 37.5 مم محفوظين ما يتغيروش
            // لمجرد إن خانتهم بتعرض رقم صحيح أو لها حد.
            int scale = textSize.getValue();
            int totals = totalsSize.getValue() == null ? 0 : totalsSize.getValue();
            int top = topSpace.getValue();
            ReportLook read = look
                    .withInkSaver(inkSaver.isSelected()).withGrid(grid.isSelected()).withStripes(stripes.isSelected())
                    .withTextScale(scale == Math.round(look.textScale() * 100) ? look.textScale() : scale / 100f)
                    // أقل من أصغر خط يتقري = زي الصفوف.
                    .withTotalsFontSize(totals == shownTotals(look) ? look.totalsFontSize() : totals < 6 ? 0 : totals)
                    .withCompactRows(compact.isSelected())
                    .withPageNumbers(numbers.getValue() == null ? PageNumberStyle.WORDS : numbers.getValue())
                    .withPrintedLine(printedDate.isSelected(), printedUser.isSelected())
                    .withReportParts(letterhead.isSelected(), title.isSelected(), subtitle.isSelected())
                    .withClosingLine(closing.isSelected(), closingText.getText());
            read = colours.getValue() instanceof ColorSet set ? read.withColorSet(set)
                    : read.withBaseColor(rgb(custom.getValue()));
            if (!prePrinted.isSelected()) {
                read = read.withPlainPaper();
            } else if (!look.prePrinted() || top != Math.round(look.prePrintedTopMm())) {
                read = read.withPrePrinted(top);
            }
            if (read.equals(look)) {
                return;
            }
            look = read;
            onChange.accept(read);
            pause.playFromStart();
        }

        /** Draws the first page of the chosen sample off the UI thread; an older drawing never replaces a newer. */
        private void draw() {
            long mine = ticket.incrementAndGet();
            ReportLook drawn = look;
            Sample kind = (Sample) sample.getSelectedToggle().getUserData();
            worker.submit(() -> {
                if (mine != ticket.get()) {
                    return;
                }
                try {
                    PdfDocument document = switch (kind) {
                        case REPORT -> drawn.sampleReport(paper, rightToLeft, user);
                        case INVOICE -> drawn.sample(paper, rightToLeft, user);
                        case RECEIPT -> drawn.sample(Paper.ROLL_80, rightToLeft, user);
                    };
                    Image image;
                    try (PdfPages pages = PdfPages.open(document.toBytes())) {
                        image = PreviewWindow.toFx(pages.render(0, 1.6f));
                    }
                    Platform.runLater(() -> {
                        if (mine == ticket.get()) {
                            page.setImage(image);
                            status.setText("");
                        }
                    });
                } catch (ReportException | RuntimeException e) {
                    log.warn("The look preview could not be drawn", e);
                    Platform.runLater(() -> {
                        if (mine == ticket.get()) {
                            status.setText(PreviewWindow.withMissingGlyph(texts.failed(), e));
                        }
                    });
                }
            });
        }

        private Label heading(String text) {
            Label label = new Label(text);
            label.setStyle("-fx-font-weight: bold; -fx-padding: 8 0 0 0;");
            return label;
        }

        private Node labelled(String text, Node control) {
            Label label = new Label(text);
            label.setLabelFor(control);
            HBox row = new HBox(8, label, control);
            row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
            return row;
        }
    }

    private String name(ColorSet set) {
        if (rightToLeft) {
            return switch (set) {
                case GREY -> "رمادي فاتح";
                case NAVY -> "كحلي";
                case GREEN -> "أخضر";
                case MAROON -> "عنابي";
                case TEAL -> "أخضر مزرق";
                case BLUE -> "أزرق";
                case PURPLE -> "بنفسجي";
                case CHARCOAL -> "رمادي داكن";
            };
        }
        String name = set.name();
        return name.charAt(0) + name.substring(1).toLowerCase(java.util.Locale.ROOT);
    }

    private static <T> StringConverter<T> named(java.util.function.Function<T, String> name) {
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

    /** حجم الإجمالي زي ما خانته بتعرضه: رقم صحيح. */
    private static int shownTotals(ReportLook look) {
        return Math.round(look.totalsFontSize());
    }

    static Color rgb(int value) {
        return Color.rgb(value >> 16 & 0xFF, value >> 8 & 0xFF, value & 0xFF);
    }

    static int rgb(Color color) {
        return (int) Math.round(color.getRed() * 255) << 16 | (int) Math.round(color.getGreen() * 255) << 8
                | (int) Math.round(color.getBlue() * 255);
    }
}
