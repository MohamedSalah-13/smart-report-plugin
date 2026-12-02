package com.smart.report.pdf;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/**
 * How a {@link PdfDocument} is written, apart from what it says: the style and the size of the text, the font, the
 * page numbers, the printed line, paper with a pre-printed letterhead, the parts of a report that are shown, the
 * printer resolution, Arabic-Indic digits and PDF/A-3. The document holds the content; one set of options can serve
 * every document of a program.
 *
 * <pre>{@code
 * PdfOptions shop = PdfOptions.DEFAULT.withPrinterDpi(203).withArabicIndicDigits(true);
 *
 * PdfDocument receipt = PdfDocument.rtl(Paper.ROLL_80).options(shop).title("إيصال");
 * PdfDocument statement = PdfDocument.rtl(Paper.A4).options(shop.withCompactRows(true)).title("كشف حساب");
 * statement.options(o -> o.withLetterheadOnEveryPage(true));   // changes one option, keeps the others
 * }</pre>
 *
 * <p>{@link ReportLook#applyTo} sets the options of the shop's look on a document and keeps the others. A new
 * option of the library is a new method here, not on {@link PdfDocument}. The class is immutable.</p>
 */
public final class PdfOptions {

    /** The library's defaults: the style of the paper, page numbers only when there are several pages, and so on. */
    public static final PdfOptions DEFAULT = new PdfOptions(new Draft());

    private static final int MIN_DPI = 72;
    private static final int MAX_DPI = 2400;

    private final PdfStyle style;
    private final float textScale;
    private final boolean compactRows;
    private final float totalsFontSize;
    private final float prePrintedTopMm;
    private final PageNumberStyle pageNumberStyle;
    private final PageNumbers pageNumbers;
    private final boolean letterheadOnEveryPage;
    private final boolean letterheadShown;
    private final boolean titleShown;
    private final boolean subtitleShown;
    private final LocalDateTime printedOn;
    private final String printedBy;
    private final PdfFont font;
    private final boolean failOnMissingGlyphs;
    private final boolean arabicIndicDigits;
    private final int printerDpi;
    private final boolean pdfA3;

    /** القيم وهى بتتغير: كل with بتنسخ الخيارات هنا، تغيّر قيمة، وتعمل نسخة جديدة. */
    private static final class Draft {
        PdfStyle style;
        float textScale = 1f;
        boolean compactRows;
        float totalsFontSize;
        float prePrintedTopMm = -1;
        PageNumberStyle pageNumberStyle = PageNumberStyle.WORDS;
        PageNumbers pageNumbers = PageNumbers.WHEN_SEVERAL;
        boolean letterheadOnEveryPage;
        boolean letterheadShown = true;
        boolean titleShown = true;
        boolean subtitleShown = true;
        LocalDateTime printedOn;
        String printedBy;
        PdfFont font;
        boolean failOnMissingGlyphs = true;
        boolean arabicIndicDigits;
        int printerDpi;
        boolean pdfA3;

        Draft() {
        }

        Draft(PdfOptions options) {
            style = options.style;
            textScale = options.textScale;
            compactRows = options.compactRows;
            totalsFontSize = options.totalsFontSize;
            prePrintedTopMm = options.prePrintedTopMm;
            pageNumberStyle = options.pageNumberStyle;
            pageNumbers = options.pageNumbers;
            letterheadOnEveryPage = options.letterheadOnEveryPage;
            letterheadShown = options.letterheadShown;
            titleShown = options.titleShown;
            subtitleShown = options.subtitleShown;
            printedOn = options.printedOn;
            printedBy = options.printedBy;
            font = options.font;
            failOnMissingGlyphs = options.failOnMissingGlyphs;
            arabicIndicDigits = options.arabicIndicDigits;
            printerDpi = options.printerDpi;
            pdfA3 = options.pdfA3;
        }
    }

    private PdfOptions(Draft draft) {
        style = draft.style;
        textScale = draft.textScale;
        compactRows = draft.compactRows;
        totalsFontSize = draft.totalsFontSize;
        prePrintedTopMm = draft.prePrintedTopMm;
        pageNumberStyle = draft.pageNumberStyle;
        pageNumbers = draft.pageNumbers;
        letterheadOnEveryPage = draft.letterheadOnEveryPage;
        letterheadShown = draft.letterheadShown;
        titleShown = draft.titleShown;
        subtitleShown = draft.subtitleShown;
        printedOn = draft.printedOn;
        printedBy = draft.printedBy;
        font = draft.font;
        failOnMissingGlyphs = draft.failOnMissingGlyphs;
        arabicIndicDigits = draft.arabicIndicDigits;
        printerDpi = draft.printerDpi;
        pdfA3 = draft.pdfA3;
    }

    private PdfOptions with(java.util.function.Consumer<Draft> change) {
        Draft draft = new Draft(this);
        change.accept(draft);
        return new PdfOptions(draft);
    }

    /** The page style; {@code null} = {@link PdfStyle#forPaper(Paper)} of the document's paper, the default. */
    public PdfOptions withStyle(PdfStyle value) {
        return with(d -> d.style = value);
    }

    /**
     * The font of the document, instead of the global font ({@code -Dsmart.report.pdf.font} or the bundled Noto
     * Naskh Arabic), without affecting any other document; {@code null} = the global font, the default.
     */
    public PdfOptions withFont(PdfFont value) {
        return with(d -> d.font = value);
    }

    /**
     * Whether a character that is in no font (neither the document font nor the fallback fonts) stops writing the
     * document with a {@link MissingGlyphException} that names the character, its code and the text it is in. On
     * unless turned off; {@code false} prints {@code ?} in its place, with a warning in the log, for a document
     * where a wrong character is better than no document. Until 3.0.0 it was off unless set.
     */
    public PdfOptions withFailOnMissingGlyphs(boolean value) {
        return with(d -> d.failOnMissingGlyphs = value);
    }

    /**
     * A small line under the first title with the print time: «طُبع في 2026-11-28 10:30» ("printed on ..."),
     * to the minute. Together with {@link #withPrintedBy} on the same line. {@code null} = no time, the default.
     */
    public PdfOptions withPrintedOn(LocalDateTime when) {
        LocalDateTime minute = when == null ? null : when.truncatedTo(ChronoUnit.MINUTES);
        return with(d -> d.printedOn = minute);
    }

    /**
     * The user name on the print line under the first title: «بواسطة أحمد» ("by Ahmed"). {@code null} or blank =
     * no name, the default.
     */
    public PdfOptions withPrintedBy(String user) {
        String name = user == null || user.isBlank() ? null : user.strip();
        return with(d -> d.printedBy = name);
    }

    /** The page number format: «صفحة 1 من 3» ({@link PageNumberStyle#WORDS}, the default) or «1 / 3». */
    public PdfOptions withPageNumberStyle(PageNumberStyle value) {
        Objects.requireNonNull(value, "value");
        return with(d -> d.pageNumberStyle = value);
    }

    /** When the pages are numbered: {@link PageNumbers#WHEN_SEVERAL}, the default, always, or never. */
    public PdfOptions withPageNumbers(PageNumbers value) {
        Objects.requireNonNull(value, "value");
        return with(d -> d.pageNumbers = value);
    }

    /**
     * Paper with the shop's letterhead already printed on it. The letterhead ({@link PdfDocument#letterhead} and
     * the logo) is not drawn, and on every page the content starts {@code topMm} millimetres below the margin,
     * under the printed letterhead.
     *
     * @throws IllegalArgumentException if negative
     */
    public PdfOptions withPrePrinted(float topMm) {
        if (!(topMm >= 0) || Float.isInfinite(topMm)) {
            throw new IllegalArgumentException("The top space is 0 mm or more: " + topMm);
        }
        return with(d -> d.prePrintedTopMm = topMm);
    }

    /** Plain paper: the letterhead is drawn as usual. The default; cancels {@link #withPrePrinted}. */
    public PdfOptions withPlainPaper() {
        return with(d -> d.prePrintedTopMm = -1);
    }

    /**
     * The font size of the totals rows in tables, separate from the row font ({@link PdfStyle#bodySize}). Zero =
     * the same as the rows, the default.
     *
     * @throws IllegalArgumentException if not zero and outside {@link PdfStyle#MIN_FONT_SIZE} to 72
     */
    public PdfOptions withTotalsFontSize(float points) {
        if (points != 0 && !(points >= PdfStyle.MIN_FONT_SIZE && points <= 72)) {
            throw new IllegalArgumentException("The totals size is 0 or " + PdfStyle.MIN_FONT_SIZE + " to 72 points: "
                    + points);
        }
        return with(d -> d.totalsFontSize = points);
    }

    /**
     * All the text of the document larger or smaller by one factor, on top of its style ({@link #withStyle}, or
     * the style of its paper): 1 = as it is, the default. No size goes below {@link PdfStyle#MIN_FONT_SIZE}, and
     * {@link #withTotalsFontSize} is in points and is not multiplied. {@link ReportLook#withTextScale} sets it for
     * every document of a shop.
     *
     * @throws IllegalArgumentException if outside {@link ReportLook#MIN_TEXT_SCALE} to
     *                                  {@link ReportLook#MAX_TEXT_SCALE}
     */
    public PdfOptions withTextScale(float factor) {
        float checked = checkedTextScale(factor);
        return with(d -> d.textScale = checked);
    }

    /**
     * Tighter rows in the tables: less space between the lines and above and below the text, so about a fifth
     * more rows fit on a page. For a long statement or item list where pages matter more than air. The summary
     * under a table follows it too. Off unless set.
     */
    public PdfOptions withCompactRows(boolean value) {
        return with(d -> d.compactRows = value);
    }

    /**
     * The letterhead (and the logo) at the top of every page, not only the first, for long statements. A table
     * header that continues on the new page is drawn under it. Off unless set.
     */
    public PdfOptions withLetterheadOnEveryPage(boolean value) {
        return with(d -> d.letterheadOnEveryPage = value);
    }

    /**
     * Whether the letterhead and the logo are drawn. With {@code false} they are left out although the document
     * has them, and the content starts at the top margin: for a report a shop wants without its letterhead. Shown
     * unless set. (Paper with the letterhead already printed is {@link #withPrePrinted}, which also leaves its
     * space.)
     */
    public PdfOptions withLetterheadShown(boolean value) {
        return with(d -> d.letterheadShown = value);
    }

    /**
     * Whether the titles ({@link PdfDocument#title}) are drawn. With {@code false} they are left out of the page;
     * the first title stays the name of the file and of the print job, and the printed line moves to the top.
     * Shown unless set.
     */
    public PdfOptions withTitleShown(boolean value) {
        return with(d -> d.titleShown = value);
    }

    /**
     * Whether the lines under the title ({@link PdfDocument#subtitle}: the period, the filters) are drawn. Shown
     * unless set.
     */
    public PdfOptions withSubtitleShown(boolean value) {
        return with(d -> d.subtitleShown = value);
    }

    /**
     * Draws every number in the document with Arabic-Indic digits ({@code ١٢٣}) instead of {@code 123}: the text,
     * the tables, the summary, the letterhead and the page numbers. The number keeps its place in the line
     * (Arabic-Indic digits read from left to right, like Latin digits), and the comma and full stop stay as
     * written. The content of a QR symbol, a barcode and the code written under a barcode stay Latin: the scanner
     * and the reader need them that way. Off unless set.
     */
    public PdfOptions withArabicIndicDigits(boolean value) {
        return with(d -> d.arabicIndicDigits = value);
    }

    /**
     * The resolution of the printer the document goes to (203 for the usual thermal printer, 300, 600...), so
     * every module of a barcode and a QR symbol takes a whole number of printer dots and sits on a dot. Without it
     * the narrowest bar is 0.33 mm, that is 2.64 dots on a 203 dpi head, so the driver decides which bar gets 2
     * dots and which gets 3. Uneven bars are a known cause of a barcode that does not scan.
     *
     * <p>With the resolution set: the narrowest barcode bar is the whole number of dots closest to 0.33 mm, and a
     * QR module is the whole number of dots closest to the requested size. Both are at least two dots, and a
     * barcode bar is never narrower than 0.25 mm. If the symbol does not fit the line, it shrinks one dot at a time
     * down to that limit, and then fails with a {@link com.smart.report.ReportException} instead of shrinking to
     * fractions of a dot. Without it (or with zero, the default) drawing is unchanged.</p>
     *
     * @param dpi dots per inch, from 72 to 2400; zero = none
     * @throws IllegalArgumentException if out of range
     */
    public PdfOptions withPrinterDpi(int dpi) {
        if (dpi != 0 && (dpi < MIN_DPI || dpi > MAX_DPI)) {
            throw new IllegalArgumentException("The printer resolution must be between " + MIN_DPI + " and " + MAX_DPI
                    + " dpi, or 0 for none: " + dpi);
        }
        return with(d -> d.printerDpi = dpi);
    }

    /**
     * Writes the document as PDF/A-3B, the archiving format: the colour profile (sRGB) and the XMP metadata are
     * inside it, the fonts are embedded anyway, and the attached files ({@link PdfDocument#attach}) are associated
     * with the document. For an invoice that must be kept for years together with its XML. Off unless set.
     */
    public PdfOptions withPdfA3(boolean value) {
        return with(d -> d.pdfA3 = value);
    }

    /** The page style, or empty = the style of the document's paper. */
    public Optional<PdfStyle> style() {
        return Optional.ofNullable(style);
    }

    /** The document font, or empty = the global font. */
    public Optional<PdfFont> font() {
        return Optional.ofNullable(font);
    }

    public boolean failOnMissingGlyphs() {
        return failOnMissingGlyphs;
    }

    /** The time on the printed line, to the minute, or empty = none. */
    public Optional<LocalDateTime> printedOn() {
        return Optional.ofNullable(printedOn);
    }

    /** The user name on the printed line, or empty = none. */
    public Optional<String> printedBy() {
        return Optional.ofNullable(printedBy);
    }

    public PageNumberStyle pageNumberStyle() {
        return pageNumberStyle;
    }

    public PageNumbers pageNumbers() {
        return pageNumbers;
    }

    /** Whether the paper has a pre-printed letterhead ({@link #withPrePrinted}). */
    public boolean prePrinted() {
        return prePrintedTopMm >= 0;
    }

    /** The top space of pre-printed paper in millimetres; zero on plain paper. */
    public float prePrintedTopMm() {
        return Math.max(0, prePrintedTopMm);
    }

    /** The font size of the totals rows in points; zero = the same as the rows. */
    public float totalsFontSize() {
        return totalsFontSize;
    }

    public float textScale() {
        return textScale;
    }

    public boolean compactRows() {
        return compactRows;
    }

    public boolean letterheadOnEveryPage() {
        return letterheadOnEveryPage;
    }

    public boolean letterheadShown() {
        return letterheadShown;
    }

    public boolean titleShown() {
        return titleShown;
    }

    public boolean subtitleShown() {
        return subtitleShown;
    }

    public boolean arabicIndicDigits() {
        return arabicIndicDigits;
    }

    /** The printer resolution in dots per inch; zero = none. */
    public int printerDpi() {
        return printerDpi;
    }

    public boolean pdfA3() {
        return pdfA3;
    }

    static float checkedTextScale(float factor) {
        if (!(factor >= ReportLook.MIN_TEXT_SCALE && factor <= ReportLook.MAX_TEXT_SCALE)) {
            throw new IllegalArgumentException("The text factor is " + ReportLook.MIN_TEXT_SCALE + " to "
                    + ReportLook.MAX_TEXT_SCALE + ": " + factor);
        }
        return factor;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof PdfOptions that
                && Objects.equals(style, that.style)
                && Float.compare(textScale, that.textScale) == 0
                && compactRows == that.compactRows
                && Float.compare(totalsFontSize, that.totalsFontSize) == 0
                && Float.compare(prePrintedTopMm, that.prePrintedTopMm) == 0
                && pageNumberStyle == that.pageNumberStyle
                && pageNumbers == that.pageNumbers
                && letterheadOnEveryPage == that.letterheadOnEveryPage
                && letterheadShown == that.letterheadShown
                && titleShown == that.titleShown
                && subtitleShown == that.subtitleShown
                && Objects.equals(printedOn, that.printedOn)
                && Objects.equals(printedBy, that.printedBy)
                && Objects.equals(font, that.font)
                && failOnMissingGlyphs == that.failOnMissingGlyphs
                && arabicIndicDigits == that.arabicIndicDigits
                && printerDpi == that.printerDpi
                && pdfA3 == that.pdfA3;
    }

    @Override
    public int hashCode() {
        return Objects.hash(style, textScale, compactRows, totalsFontSize, prePrintedTopMm, pageNumberStyle,
                pageNumbers, letterheadOnEveryPage, letterheadShown, titleShown, subtitleShown, printedOn, printedBy,
                font, failOnMissingGlyphs, arabicIndicDigits, printerDpi, pdfA3);
    }

    @Override
    public String toString() {
        return "PdfOptions[style=" + (style == null ? "paper" : "set") + ", textScale=" + textScale
                + ", compactRows=" + compactRows + ", totalsFontSize=" + totalsFontSize
                + ", prePrinted=" + (prePrinted() ? prePrintedTopMm + " mm" : "no")
                + ", pageNumbers=" + pageNumbers + "/" + pageNumberStyle
                + ", letterheadOnEveryPage=" + letterheadOnEveryPage
                + ", shown=" + letterheadShown + "/" + titleShown + "/" + subtitleShown
                + ", printedOn=" + printedOn + ", printedBy=" + printedBy
                + ", font=" + (font == null ? "global" : "set") + ", failOnMissingGlyphs=" + failOnMissingGlyphs
                + ", arabicIndicDigits=" + arabicIndicDigits + ", printerDpi=" + printerDpi + ", pdfA3=" + pdfA3 + "]";
    }
}
