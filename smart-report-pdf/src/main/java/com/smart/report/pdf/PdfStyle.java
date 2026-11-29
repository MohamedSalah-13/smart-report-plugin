package com.smart.report.pdf;

/**
 * The look of the page: margins, font sizes and colours. Colours are RGB numbers ({@code 0xRRGGBB}).
 *
 * <p>The default ({@link #standard()}) is calm and suits black-and-white printing: a light grey table header
 * with dark text, and a thin grid around the cells. {@link #forPaper(Paper)} makes the sizes and margins
 * smaller for narrow paper (A5 portrait), and {@link PdfDocument} uses it when no style is set.</p>
 *
 * @param margin       the page margin on each side, in points
 * @param titleSize    the title size
 * @param subtitleSize the subtitle size
 * @param headingSize  the size of a section heading (above a table, for example)
 * @param bodySize     the size of row and paragraph text
 * @param headerSize   the size of the table header
 * @param smallSize    the size of the footer, the page number and the letterhead lines
 * @param textColor    the text colour
 * @param mutedColor   the colour of secondary text (the subtitle, the footer)
 * @param accentColor  the colour of the line under the letterhead
 * @param headerFill   the table header background; white means no fill and a thick line under it
 * @param headerText   the table header text colour
 * @param totalsFill   the totals row background; white means no fill and two lines, above and below it
 * @param totalsText   the totals row text colour
 * @param stripeFill   the background of the alternating rows
 * @param ruleColor    the colour of the table lines
 * @param grid         a full grid around every cell, or only a horizontal line under each row
 * @param stripes      shade every second row
 */
public record PdfStyle(float margin,
                       float titleSize, float subtitleSize, float headingSize,
                       float bodySize, float headerSize, float smallSize,
                       int textColor, int mutedColor, int accentColor,
                       int headerFill, int headerText,
                       int totalsFill, int totalsText,
                       int stripeFill, int ruleColor,
                       boolean grid, boolean stripes) {

    static final int WHITE = 0xFFFFFF;

    /** The smallest font size that stays readable on paper. */
    public static final float MIN_FONT_SIZE = 6f;

    public PdfStyle {
        if (margin < 0) {
            throw new IllegalArgumentException("margin must not be negative.");
        }
        for (float size : new float[]{titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize}) {
            if (size < MIN_FONT_SIZE) {
                throw new IllegalArgumentException("Font sizes must be at least " + MIN_FONT_SIZE + " points.");
            }
        }
    }

    /** The default style, sized for A4. */
    public static PdfStyle standard() {
        return new PdfStyle(36f,
                16f, 11f, 11f,
                10f, 10f, 8f,
                0x000000, 0x5F6B76, 0x2C3E50,
                0xE6EAED, 0x1F2D3A,
                0xDDE3E8, 0x1F2D3A,
                0xF5F7F8, 0x8A949E,
                true, false);
    }

    /** The default style fitted to the paper size: smaller on narrow paper, with a smaller margin on short paper. */
    public static PdfStyle forPaper(Paper paper) {
        PdfStyle style = standard();
        if (paper.roll()) {
            // لفة الإيصالات ضيقة: خط أصغر، وهامش صغير لأن الطابعة نفسها سايبة هامش من الجنبين.
            return style.scaled(paper.width() < 200f ? 0.78f : 0.85f).withMargin(8f);
        }
        if (paper.width() < 500f) {
            style = style.scaled(0.88f);
        }
        return Math.min(paper.width(), paper.height()) < 450f ? style.withMargin(26f) : style;
    }

    /** All font sizes multiplied by {@code factor}, never below {@link #MIN_FONT_SIZE}. */
    public PdfStyle scaled(float factor) {
        return new PdfStyle(margin,
                scale(titleSize, factor), scale(subtitleSize, factor), scale(headingSize, factor),
                scale(bodySize, factor), scale(headerSize, factor), scale(smallSize, factor),
                textColor, mutedColor, accentColor, headerFill, headerText, totalsFill, totalsText,
                stripeFill, ruleColor, grid, stripes);
    }

    private static float scale(float size, float factor) {
        return Math.max(MIN_FONT_SIZE, size * factor);
    }

    public PdfStyle withMargin(float points) {
        return new PdfStyle(points, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, accentColor, headerFill, headerText, totalsFill, totalsText,
                stripeFill, ruleColor, grid, stripes);
    }

    public PdfStyle withGrid(boolean value) {
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, accentColor, headerFill, headerText, totalsFill, totalsText,
                stripeFill, ruleColor, value, stripes);
    }

    public PdfStyle withStripes(boolean value) {
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, accentColor, headerFill, headerText, totalsFill, totalsText,
                stripeFill, ruleColor, grid, value);
    }

    /**
     * The table header background and text colour, for example {@code withHeaderColors(0x2C3E50, 0xFFFFFF)} for a
     * dark header.
     */
    public PdfStyle withHeaderColors(int fill, int text) {
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, accentColor, fill, text, totalsFill, totalsText,
                stripeFill, ruleColor, grid, stripes);
    }

    public PdfStyle withTotalsColors(int fill, int text) {
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, accentColor, headerFill, headerText, fill, text,
                stripeFill, ruleColor, grid, stripes);
    }

    public PdfStyle withAccentColor(int color) {
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, color, headerFill, headerText, totalsFill, totalsText,
                stripeFill, ruleColor, grid, stripes);
    }

    /**
     * A ready set of matching colours: the table header, the totals row, the line under the letterhead, the
     * alternating rows and the table lines. The sizes and margins stay as they are.
     */
    public PdfStyle withColorSet(ColorSet set) {
        java.util.Objects.requireNonNull(set, "set");
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, set.accent(), set.headerFill(), set.headerText(), set.totalsFill(),
                set.totalsText(), set.stripe(), set.rule(), grid, stripes);
    }

    /**
     * The colours of a set, worked out from one colour of the program's own (a brand colour, {@code 0xRRGGBB}):
     * the table header is filled with it, with white or dark text, whichever reads better; the totals row and
     * the alternating rows take light tints of it; and the line under the letterhead, the totals text and the
     * table lines take it, darkened first if it is too light to read on white. So any colour gives a readable
     * page, a pale yellow too.
     *
     * @throws IllegalArgumentException if {@code rgb} is not between 0x000000 and 0xFFFFFF
     */
    public PdfStyle withBaseColor(int rgb) {
        if (rgb < 0 || rgb > WHITE) {
            throw new IllegalArgumentException("A colour is 0x000000 to 0xFFFFFF: " + rgb);
        }
        // رأس الجدول لون البرنامج نفسه، ونصه الأوضح من الأبيض والغامق: لون متوسط ما بيوصلش 4.5 مع أي واحد منهم.
        int headerInk = contrast(rgb, WHITE) >= contrast(rgb, DARK_INK) ? WHITE : DARK_INK;
        int totalsTint = mix(rgb, WHITE, 0.82f);
        // اللون نفسه لو يتقري على الأبيض وعلى خلفية الإجمالي، وإلا بيغمق لحد ما يتقري.
        int ink = rgb;
        for (int i = 0; i < 40 && contrast(ink, totalsTint) < READABLE; i++) {
            ink = mix(ink, 0x000000, 0.1f);
        }
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, ink, rgb, headerInk, totalsTint, ink,
                mix(rgb, WHITE, 0.94f), mix(ink, WHITE, 0.55f), grid, stripes);
    }

    /** The contrast below which text is hard to read (WCAG AA for body text). */
    static final float READABLE = 4.5f;
    private static final int DARK_INK = 0x1F2D3A;

    /** {@code from} moved toward {@code to}: 0 = {@code from}, 1 = {@code to}. */
    static int mix(int from, int to, float amount) {
        int result = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = from >> shift & 0xFF;
            int b = to >> shift & 0xFF;
            result |= Math.round(a + (b - a) * amount) << shift;
        }
        return result;
    }

    /** The WCAG contrast ratio of two colours: 1 (the same) to 21 (black on white). */
    static float contrast(int first, int second) {
        double a = luminance(first);
        double b = luminance(second);
        return (float) ((Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05));
    }

    private static double luminance(int rgb) {
        double sum = 0;
        double[] weights = {0.2126, 0.7152, 0.0722};
        for (int i = 0; i < 3; i++) {
            double channel = (rgb >> (16 - 8 * i) & 0xFF) / 255.0;
            sum += weights[i] * (channel <= 0.03928 ? channel / 12.92 : Math.pow((channel + 0.055) / 1.055, 2.4));
        }
        return sum;
    }

    /**
     * Saves ink: no fill at all. The header and the totals use lines instead of backgrounds, and no rows are
     * shaded.
     */
    public PdfStyle inkSaver() {
        return new PdfStyle(margin, titleSize, subtitleSize, headingSize, bodySize, headerSize, smallSize,
                textColor, mutedColor, accentColor, WHITE, textColor, WHITE, textColor,
                WHITE, ruleColor, grid, false);
    }
}
