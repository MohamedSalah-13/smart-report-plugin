package com.smart.report.pdf;

import com.smart.report.ReportException;

/**
 * A document was not written because a character in it is in no font: neither the document's font nor the fallback
 * fonts ({@link PdfDocument#failOnMissingGlyphs(boolean)}). The program can show the user which character it is and
 * where; the message is in English, for the log.
 *
 * <pre>{@code
 * } catch (MissingGlyphException e) {
 *     showError("الحرف «" + e.character() + "» لا يُطبع، احذفه من: " + e.text());
 * }
 * }</pre>
 *
 * <p>In a {@link PdfBatch} it is the cause of the batch's {@link ReportException}, which names the document.</p>
 */
public final class MissingGlyphException extends ReportException {

    private static final long serialVersionUID = 1L;

    private final String character;
    private final String text;

    MissingGlyphException(String message, String character, String text) {
        super(message);
        this.character = character;
        this.text = text;
    }

    /** The character as it is written in the text; for a joined Arabic letter, the letter itself. */
    public String character() {
        return character;
    }

    /** The text the character is in (the cell, the item name); a long one is cut around the character. */
    public String text() {
        return text;
    }
}
