package com.smart.report.pdf;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * The look of the reports, chosen once by the shop and followed by every document: the colour set, ink saving, the
 * grid and striped rows, the page number style, the «طُبع في ... بواسطة ...» line ("printed on ... by ..."),
 * paper with a pre-printed letterhead, the font size of the totals, and one size factor for all the text.
 *
 * <pre>{@code
 * ReportLook look = ReportLook.decode(settings.get("report.look"));   // the saved look, or the default
 * PdfDocument document = look.applyTo(PdfDocument.rtl(Paper.A4), currentUser.name());
 *
 * settings.put("report.look", look.withColorSet(ColorSet.NAVY).withPageNumbers(PageNumberStyle.SLASH).encode());
 * PdfPreview.of(look.sample(Paper.A4, true, "أحمد")).show(owner);   // live preview in the settings screen
 * }</pre>
 *
 * <p>{@link #encode()} gives one line of text, and {@link #decode} reads it leniently: a value written by another
 * version of the program does not stop printing, and any part that cannot be read takes the default. The class is
 * immutable.</p>
 */
public final class ReportLook {

    /** The library's look with no choices made: grey, grid, «صفحة 1 من 3» ("page 1 of 3"), plain white paper. */
    public static final ReportLook DEFAULT = new ReportLook(ColorSet.GREY, false, true, false,
            PageNumberStyle.WORDS, false, false, -1, 0, 1, -1, false, ReportParts.ALL);

    /** The longest closing text of a report ({@link #withClosingLine}): {@value} characters. */
    public static final int MAX_CLOSING_TEXT = 150;

    /** اللي التقرير بيعرضه؛ قيمة واحدة عشان المنشئ ما يطولش. */
    private record ReportParts(boolean letterhead, boolean title, boolean subtitle, boolean closing,
                               String closingText) {
        static final ReportParts ALL = new ReportParts(true, true, true, true, "");

        /** سطر واحد من غير «;» (فاصل النص المحفوظ) وبحد أقصى للطول. */
        static String oneLine(String text) {
            String line = text == null ? "" : text.replaceAll("\\s+", " ").replace(';', ',').strip();
            return line.length() > MAX_CLOSING_TEXT ? line.substring(0, MAX_CLOSING_TEXT).strip() : line;
        }
    }

    /** The smallest text factor: {@value}. */
    public static final float MIN_TEXT_SCALE = 0.7f;
    /** The largest text factor: {@value}. */
    public static final float MAX_TEXT_SCALE = 1.6f;

    private final ColorSet colors;
    private final boolean inkSaver;
    private final boolean grid;
    private final boolean stripes;
    private final PageNumberStyle pageNumbers;
    private final boolean printedDate;
    private final boolean printedUser;
    /** The top space for pre-printed paper in mm, or negative = plain white paper. */
    private final float prePrintedTopMm;
    private final float totalsFontSize;
    private final float textScale;
    /** The program's own colour as 0xRRGGBB, or negative = the colour set. */
    private final int baseColor;
    private final boolean compactRows;
    private final ReportParts report;

    private ReportLook(ColorSet colors, boolean inkSaver, boolean grid, boolean stripes, PageNumberStyle pageNumbers,
                       boolean printedDate, boolean printedUser, float prePrintedTopMm, float totalsFontSize,
                       float textScale, int baseColor, boolean compactRows, ReportParts report) {
        Objects.requireNonNull(colors, "colors");
        // مع لون البرنامج المجموعة مش مستخدمة ومش بتتحفظ، فبترجع الافتراضية: الشكل يساوي نفسه بعد الحفظ والقراءة.
        this.colors = baseColor >= 0 ? ColorSet.GREY : colors;
        this.inkSaver = inkSaver;
        this.grid = grid;
        this.stripes = stripes;
        this.pageNumbers = Objects.requireNonNull(pageNumbers, "pageNumbers");
        this.printedDate = printedDate;
        this.printedUser = printedUser;
        if (prePrintedTopMm > 200) {
            throw new IllegalArgumentException("The top space of pre-printed paper is at most 200 mm: " + prePrintedTopMm);
        }
        this.prePrintedTopMm = prePrintedTopMm < 0 ? -1 : prePrintedTopMm;
        if (totalsFontSize != 0 && !(totalsFontSize >= PdfStyle.MIN_FONT_SIZE && totalsFontSize <= 72)) {
            throw new IllegalArgumentException("The totals size is 0 or " + PdfStyle.MIN_FONT_SIZE + " to 72 points: "
                    + totalsFontSize);
        }
        this.totalsFontSize = totalsFontSize;
        this.textScale = PdfOptions.checkedTextScale(textScale);
        if (baseColor > 0xFFFFFF) {
            throw new IllegalArgumentException("A colour is 0x000000 to 0xFFFFFF: " + baseColor);
        }
        this.baseColor = baseColor < 0 ? -1 : baseColor;
        this.compactRows = compactRows;
        this.report = report;
    }

    /** One of the ready colour sets; it replaces a colour set by {@link #withBaseColor}. */
    public ReportLook withColorSet(ColorSet value) {
        return new ReportLook(value, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, -1, compactRows, report);
    }

    /**
     * A colour of the program's own instead of a ready set, for example the shop's brand colour picked in the
     * settings screen: every colour of the page is worked out from it and stays readable
     * ({@link PdfStyle#withBaseColor}).
     *
     * @param rgb the colour as {@code 0xRRGGBB}
     * @throws IllegalArgumentException if not between 0x000000 and 0xFFFFFF
     */
    public ReportLook withBaseColor(int rgb) {
        if (rgb < 0 || rgb > 0xFFFFFF) {
            throw new IllegalArgumentException("A colour is 0x000000 to 0xFFFFFF: " + rgb);
        }
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, rgb, compactRows, report);
    }

    /** No fills at all ({@link PdfStyle#inkSaver()}), applied on top of the colour set. */
    public ReportLook withInkSaver(boolean value) {
        return new ReportLook(colors, value, grid, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, baseColor, compactRows, report);
    }

    public ReportLook withGrid(boolean value) {
        return new ReportLook(colors, inkSaver, value, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, baseColor, compactRows, report);
    }

    public ReportLook withStripes(boolean value) {
        return new ReportLook(colors, inkSaver, grid, value, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, baseColor, compactRows, report);
    }

    public ReportLook withPageNumbers(PageNumberStyle value) {
        return new ReportLook(colors, inkSaver, grid, stripes, value, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, baseColor, compactRows, report);
    }

    /** The printed line under the title: the time and the user name, each on or off separately. */
    public ReportLook withPrintedLine(boolean date, boolean user) {
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, date, user, prePrintedTopMm,
                totalsFontSize, textScale, baseColor, compactRows, report);
    }

    /** Paper with a pre-printed letterhead: no letterhead is drawn, and the content starts after {@code topMm}. */
    public ReportLook withPrePrinted(float topMm) {
        if (!(topMm >= 0)) {
            throw new IllegalArgumentException("The top space is 0 mm or more: " + topMm);
        }
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, topMm,
                totalsFontSize, textScale, baseColor, compactRows, report);
    }

    /** Plain white paper with the program's letterhead. */
    public ReportLook withPlainPaper() {
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, -1,
                totalsFontSize, textScale, baseColor, compactRows, report);
    }

    /** The font size of the totals row; zero = the same as the rows. */
    public ReportLook withTotalsFontSize(float points) {
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                points, textScale, baseColor, compactRows, report);
    }

    /**
     * All the text larger or smaller by one factor: 1 is the library's size, 1.2 is a fifth larger, 0.85 fits more
     * on a page. It applies to every paper, a page and a roll, and to the ready documents (invoice, receipt,
     * statement, voucher); no size goes below {@link PdfStyle#MIN_FONT_SIZE}. The totals size of
     * {@link #withTotalsFontSize} is in points and is not multiplied.
     *
     * @throws IllegalArgumentException if outside {@link #MIN_TEXT_SCALE} to {@link #MAX_TEXT_SCALE}
     */
    public ReportLook withTextScale(float factor) {
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, factor, baseColor, compactRows, report);
    }

    /** Tighter table rows in every document, to fit more on a page ({@link PdfOptions#withCompactRows}). */
    public ReportLook withCompactRows(boolean value) {
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, baseColor, value, report);
    }

    /**
     * What a report shows, as the shop wants it ({@link #applyToReport}): the letterhead with the logo, the
     * title, and the lines under it (the period and the filters). All shown unless set. Invoices, receipts and
     * vouchers, which take {@link #applyTo}, are not touched: their title is what they are.
     */
    public ReportLook withReportParts(boolean letterhead, boolean title, boolean subtitle) {
        return with(new ReportParts(letterhead, title, subtitle, report.closing(), report.closingText()));
    }

    /**
     * The line at the end of a report ({@link PdfDocument#footer}): on or off, and a sentence of the shop's own
     * in place of the program's. Blank text = the program's sentence. The text is kept as one line of at most
     * {@value #MAX_CLOSING_TEXT} characters.
     */
    public ReportLook withClosingLine(boolean shown, String text) {
        return with(new ReportParts(report.letterhead(), report.title(), report.subtitle(), shown,
                ReportParts.oneLine(text)));
    }

    private ReportLook with(ReportParts parts) {
        return new ReportLook(colors, inkSaver, grid, stripes, pageNumbers, printedDate, printedUser, prePrintedTopMm,
                totalsFontSize, textScale, baseColor, compactRows, parts);
    }

    /** The ready colour set; {@link ColorSet#GREY} while a colour of the program's own is used ({@link #baseColor()}). */
    public ColorSet colorSet() {
        return colors;
    }

    public boolean inkSaver() {
        return inkSaver;
    }

    public boolean grid() {
        return grid;
    }

    public boolean stripes() {
        return stripes;
    }

    public PageNumberStyle pageNumbers() {
        return pageNumbers;
    }

    public boolean printedDate() {
        return printedDate;
    }

    public boolean printedUser() {
        return printedUser;
    }

    public boolean prePrinted() {
        return prePrintedTopMm >= 0;
    }

    /** The top space for pre-printed paper in mm; zero for plain white paper. */
    public float prePrintedTopMm() {
        return Math.max(0, prePrintedTopMm);
    }

    /** The program's own colour ({@link #withBaseColor}), or empty when the look uses a {@link #colorSet()}. */
    public OptionalInt baseColor() {
        return baseColor < 0 ? OptionalInt.empty() : OptionalInt.of(baseColor);
    }

    public float totalsFontSize() {
        return totalsFontSize;
    }

    public boolean compactRows() {
        return compactRows;
    }

    /** Whether a report shows the letterhead and the logo. */
    public boolean reportLetterhead() {
        return report.letterhead();
    }

    /** Whether a report shows its title. */
    public boolean reportTitle() {
        return report.title();
    }

    /** Whether a report shows the lines under its title. */
    public boolean reportSubtitle() {
        return report.subtitle();
    }

    /** Whether a report ends with its closing line. */
    public boolean closingLine() {
        return report.closing();
    }

    /** The shop's own closing sentence, or blank for the program's. */
    public String closingText() {
        return report.closingText();
    }

    /** The factor for all text; 1 = the library's size. */
    public float textScale() {
        return textScale;
    }

    /**
     * Applies the look to the document's {@link PdfDocument#options options}: a {@link PdfOptions#withStyle style}
     * that suits its paper, with the colours; the page number style; the printed line with the current time; the
     * pre-printed paper; the totals size; the text factor; and compact rows. The other options of the document
     * (the printer resolution, the font, PDF/A-3...) stay as the program set them. Returns the same document.
     *
     * @param user the user name for the printed line; {@code null} = without it
     */
    public PdfDocument applyTo(PdfDocument document, String user) {
        Objects.requireNonNull(document, "document");
        PdfStyle paper = PdfStyle.forPaper(document.paper());
        PdfStyle style = (baseColor < 0 ? paper.withColorSet(colors) : paper.withBaseColor(baseColor))
                .withGrid(grid).withStripes(stripes);
        PdfOptions options = document.options()
                .withStyle(inkSaver ? style.inkSaver() : style)
                .withPageNumberStyle(pageNumbers)
                .withPrintedOn(printedDate ? LocalDateTime.now() : null)
                .withPrintedBy(printedUser ? user : null)
                .withTotalsFontSize(totalsFontSize)
                .withTextScale(textScale)
                .withCompactRows(compactRows);
        return document.options(prePrinted() ? options.withPrePrinted(prePrintedTopMm) : options.withPlainPaper());
    }

    /**
     * {@link #applyTo}, and then what the shop chose for reports ({@link #withReportParts},
     * {@link #withClosingLine}): a part switched off is not drawn although the program added it, and the shop's
     * closing sentence replaces the one the program set with {@link PdfDocument#footer}. Call it last, for lists,
     * statements of figures and other reports; call {@link #applyTo} for invoices, receipts and vouchers.
     *
     * @param user the user name for the printed line; {@code null} = without it
     */
    public PdfDocument applyToReport(PdfDocument document, String user) {
        applyTo(document, user).options(options -> options
                .withLetterheadShown(report.letterhead())
                .withTitleShown(report.title())
                .withSubtitleShown(report.subtitle()));
        if (!report.closing()) {
            document.footer("");
        } else if (!report.closingText().isEmpty()) {
            document.footer(report.closingText());
        }
        return document;
    }

    /**
     * A sample document in this look, for a live preview in the settings screen: a letterhead, a title, fields, and
     * a table with a total, over two pages.
     */
    public PdfDocument sample(Paper paper, boolean rightToLeft, String user) {
        PdfDocument document = rightToLeft ? PdfDocument.rtl(paper) : PdfDocument.ltr(paper);
        PdfTable table = PdfTable.create()
                .column(rightToLeft ? "الصنف" : "Item", 3)
                .column(rightToLeft ? "الكمية" : "Qty", 1, Align.END)
                .column(rightToLeft ? "القيمة" : "Amount", 2, Align.END);
        int rows = paper.roll() ? 4 : 45;
        for (int i = 1; i <= rows; i++) {
            table.row((rightToLeft ? "صنف " : "Item ") + i, String.valueOf(i % 5 + 1),
                    String.format(Locale.ROOT, "%,.2f", 12.5 * i));
        }
        table.totals(rightToLeft ? "الإجمالى" : "Total", "", "1,234.50");
        document.letterhead(rightToLeft ? "اسم المحل" : "Shop name", rightToLeft ? "العنوان والتليفون" : "Address, phone")
                .title(rightToLeft ? "فاتورة بيع 1751" : "Sales invoice 1751")
                .field(rightToLeft ? "العميل" : "Customer", rightToLeft ? "أحمد علي" : "Ahmed Ali")
                .table(table)
                .options(o -> o.withPageNumbers(paper.roll() ? PageNumbers.NONE : PageNumbers.ALWAYS));
        return applyTo(document, user);
    }

    /**
     * A sample report in this look, for the live preview of what a report shows ({@link #withReportParts},
     * {@link #withClosingLine}): a letterhead, a title, the period under it, a table with a total and the program's
     * closing sentence, through {@link #applyToReport}. {@link #sample} is the same for an invoice, which these
     * choices do not touch.
     */
    public PdfDocument sampleReport(Paper paper, boolean rightToLeft, String user) {
        PdfDocument document = rightToLeft ? PdfDocument.rtl(paper) : PdfDocument.ltr(paper);
        PdfTable table = PdfTable.create()
                .column(rightToLeft ? "العميل" : "Customer", 3)
                .column(rightToLeft ? "الفواتير" : "Invoices", 1, Align.END)
                .column(rightToLeft ? "القيمة" : "Amount", 2, Align.END);
        int rows = paper.roll() ? 4 : 45;
        for (int i = 1; i <= rows; i++) {
            table.row((rightToLeft ? "عميل " : "Customer ") + i, String.valueOf(i % 7 + 1),
                    String.format(Locale.ROOT, "%,.2f", 310.25 * i));
        }
        table.totals(rightToLeft ? "الإجمالى" : "Total", "", "12,345.00");
        document.letterhead(rightToLeft ? "اسم المحل" : "Shop name", rightToLeft ? "العنوان والتليفون" : "Address, phone")
                .title(rightToLeft ? "تقرير المبيعات" : "Sales report")
                .subtitle(rightToLeft ? "من 2026-11-01 إلى 2026-11-30" : "From 2026-11-01 to 2026-11-30")
                .table(table)
                .footer(rightToLeft ? "تم إنشاء هذا التقرير بواسطة البرنامج" : "This report was made by the program")
                .options(o -> o.withPageNumbers(paper.roll() ? PageNumbers.NONE : PageNumbers.ALWAYS));
        return applyToReport(document, user);
    }

    /**
     * The look as one line of text:
     * {@code colors=navy;ink=false;grid=true;stripes=false;numbers=slash;date=true;user=true;...}.
     */
    public String encode() {
        String color = baseColor < 0 ? colors.name().toLowerCase(Locale.ROOT)
                : String.format(Locale.ROOT, "#%06x", baseColor);
        return "colors=" + color + ";ink=" + inkSaver + ";grid=" + grid
                + ";stripes=" + stripes + ";numbers=" + pageNumbers.name().toLowerCase(Locale.ROOT)
                + ";date=" + printedDate + ";user=" + printedUser
                + ";preprinted=" + (prePrinted() ? format(prePrintedTopMm) : "off")
                + ";totals=" + format(totalsFontSize)
                // مش بيتكتب وهو 1: النص المحفوظ قبل كده يفضل زي ما هو.
                + (textScale == 1f ? "" : ";scale=" + format(textScale))
                + (compactRows ? ";compact=true" : "")
                + (report.letterhead() ? "" : ";rletterhead=false")
                + (report.title() ? "" : ";rtitle=false")
                + (report.subtitle() ? "" : ";rsubtitle=false")
                + (report.closing() ? "" : ";closing=false")
                // آخر جزء: النص بحروفه زي ما اتكتب.
                + (report.closingText().isEmpty() ? "" : ";closingtext=" + report.closingText());
    }

    private static String format(float value) {
        return value == Math.rint(value) ? String.valueOf((int) value) : String.valueOf(value);
    }

    /**
     * Reads {@link #encode()} leniently: a part that cannot be read or is out of range takes its value from
     * {@link #DEFAULT}, and unknown parts are ignored; {@code null} or empty = {@link #DEFAULT}.
     */
    public static ReportLook decode(String text) {
        if (text == null || text.isBlank()) {
            return DEFAULT;
        }
        Map<String, String> values = new HashMap<>();
        for (String pair : text.split(";")) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                values.putIfAbsent(pair.substring(0, equals).strip().toLowerCase(Locale.ROOT),
                        pair.substring(equals + 1).strip().toLowerCase(Locale.ROOT));
            }
        }
        ReportLook look = DEFAULT;
        String color = values.getOrDefault("colors", "grey");
        try {
            // «#1f3a5f» لون البرنامج، وأي حاجة تانية اسم مجموعة.
            look = color.matches("#[0-9a-f]{6}") ? look.withBaseColor(Integer.parseInt(color.substring(1), 16))
                    : look.withColorSet(ColorSet.valueOf(color.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            // الافتراضي.
        }
        look = look.withInkSaver(flag(values.get("ink"), look.inkSaver))
                .withGrid(flag(values.get("grid"), look.grid))
                .withStripes(flag(values.get("stripes"), look.stripes))
                .withPrintedLine(flag(values.get("date"), false), flag(values.get("user"), false));
        try {
            look = look.withPageNumbers(PageNumberStyle.valueOf(
                    values.getOrDefault("numbers", "words").toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException unknown) {
            // الافتراضي.
        }
        String preprinted = values.get("preprinted");
        if (preprinted != null && !preprinted.equals("off")) {
            try {
                float top = Float.parseFloat(preprinted);
                if (top >= 0 && top <= 200) {
                    look = look.withPrePrinted(top);
                }
            } catch (NumberFormatException unreadable) {
                // ورق أبيض.
            }
        }
        String totals = values.get("totals");
        if (totals != null) {
            try {
                look = look.withTotalsFontSize(Float.parseFloat(totals));
            } catch (IllegalArgumentException unreadable) {
                // NumberFormatException أو برّه المدى: زي الصفوف.
            }
        }
        look = look.withCompactRows(flag(values.get("compact"), false))
                .withReportParts(flag(values.get("rletterhead"), true), flag(values.get("rtitle"), true),
                        flag(values.get("rsubtitle"), true))
                .withClosingLine(flag(values.get("closing"), true), closingText(text));
        String scale = values.get("scale");
        if (scale != null) {
            try {
                look = look.withTextScale(Float.parseFloat(scale));
            } catch (IllegalArgumentException unreadable) {
                // NumberFormatException أو برّه المدى: الحجم العادي.
            }
        }
        return look;
    }

    /** نص الختام بحروفه: باقي الأجزاء بتتقري بحروف صغيرة، وده نص المحل. */
    private static String closingText(String encoded) {
        for (String pair : encoded.split(";")) {
            int equals = pair.indexOf('=');
            if (equals > 0 && pair.substring(0, equals).strip().equalsIgnoreCase("closingtext")) {
                return pair.substring(equals + 1);
            }
        }
        return "";
    }

    private static boolean flag(String value, boolean fallback) {
        return "true".equals(value) ? true : "false".equals(value) ? false : fallback;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ReportLook that && colors == that.colors && inkSaver == that.inkSaver
                && grid == that.grid && stripes == that.stripes && pageNumbers == that.pageNumbers
                && printedDate == that.printedDate && printedUser == that.printedUser
                && Float.compare(prePrintedTopMm, that.prePrintedTopMm) == 0
                && Float.compare(totalsFontSize, that.totalsFontSize) == 0
                && Float.compare(textScale, that.textScale) == 0 && baseColor == that.baseColor
                && compactRows == that.compactRows && report.equals(that.report);
    }

    @Override
    public int hashCode() {
        return encode().hashCode();
    }

    @Override
    public String toString() {
        return "ReportLook[" + encode() + "]";
    }
}
