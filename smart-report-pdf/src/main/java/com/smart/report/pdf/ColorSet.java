package com.smart.report.pdf;

/**
 * A ready set of matching colours for the table header, the totals row, the line under the letterhead, the
 * alternating rows and the table lines ({@link PdfStyle#withColorSet}). A dark colour with white text has
 * readable contrast, and a light colour prints as light grey on a black-and-white printer. For a colour of the
 * program's own, such as a brand colour, see {@link PdfStyle#withBaseColor}.
 */
public enum ColorSet {

    /** The default: calm grey, a light header with dark text. */
    GREY(0xE6EAED, 0x1F2D3A, 0xDDE3E8, 0x1F2D3A, 0x2C3E50, 0xF5F7F8, 0x8A949E),
    /** Navy: a dark header with white text. */
    NAVY(0x1F3A5F, 0xFFFFFF, 0xD6E0EC, 0x1F3A5F, 0x1F3A5F, 0xF2F5F9, 0x9AA8B8),
    /** Dark green. */
    GREEN(0x1E5631, 0xFFFFFF, 0xD9EADF, 0x1E5631, 0x1E5631, 0xF3F8F4, 0x9DB5A4),
    /** Maroon. */
    MAROON(0x6D1F2C, 0xFFFFFF, 0xEEDADD, 0x6D1F2C, 0x6D1F2C, 0xF9F3F4, 0xB59AA0),
    /** Dark teal. */
    TEAL(0x0F5E63, 0xFFFFFF, 0xD5E9EA, 0x0F5E63, 0x0F5E63, 0xF1F7F7, 0x93B3B5),
    /** Medium blue. */
    BLUE(0x1F6FB5, 0xFFFFFF, 0xD6E6F5, 0x17548A, 0x1F6FB5, 0xF2F7FC, 0x9BB9D6),
    /** Purple. */
    PURPLE(0x5B2C83, 0xFFFFFF, 0xE6DAF0, 0x5B2C83, 0x5B2C83, 0xF7F3FA, 0xB3A0C4),
    /** Charcoal: dark grey, for a sober page that is not the light default. */
    CHARCOAL(0x34404B, 0xFFFFFF, 0xDADDE1, 0x34404B, 0x34404B, 0xF4F5F6, 0x9CA3AA);

    private final int headerFill;
    private final int headerText;
    private final int totalsFill;
    private final int totalsText;
    private final int accent;
    private final int stripe;
    private final int rule;

    ColorSet(int headerFill, int headerText, int totalsFill, int totalsText, int accent, int stripe, int rule) {
        this.headerFill = headerFill;
        this.headerText = headerText;
        this.totalsFill = totalsFill;
        this.totalsText = totalsText;
        this.accent = accent;
        this.stripe = stripe;
        this.rule = rule;
    }

    public int headerFill() {
        return headerFill;
    }

    public int headerText() {
        return headerText;
    }

    public int totalsFill() {
        return totalsFill;
    }

    public int totalsText() {
        return totalsText;
    }

    public int accent() {
        return accent;
    }

    public int stripe() {
        return stripe;
    }

    public int rule() {
        return rule;
    }
}
