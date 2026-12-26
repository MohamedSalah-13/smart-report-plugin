package com.smart.report.pdf;

import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSNumber;
import org.apache.pdfbox.pdfparser.PDFStreamParser;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The widths of a table's columns on sheets nobody wrote by hand. {@link WideTableTest} and {@link ColumnFitTest}
 * hold the cases real sheets showed, one release after another; this test draws a few hundred random sheets (columns
 * of words, figures, codes and dates in Arabic and Latin, headings short and long, on A4 and A5 either way up, at
 * any text scale) and checks on each of them only what the code promises of every table:
 *
 * <ul>
 *     <li>the columns fill the line between the margins, and a column is given a width for its words;</li>
 *     <li>the same sheet is laid out the same every time;</li>
 *     <li>no word is cut while the page is wide enough for the widest word of every column, at the smallest type
 *         the table may be set in; and when it is too narrow for that with the headings, a heading is cut before a
 *         figure, the heading of a column left empty last of them;</li>
 *     <li>the type is never set below {@link PdfStyle#MIN_FONT_SIZE}, and below {@link TablePart#COMFORT_FLOOR}
 *         of its size only when the words themselves need it;</li>
 *     <li>a row across the table, a caption over several columns and the scale of the weights widen nothing.</li>
 * </ul>
 *
 * <p><b>How a sheet is read.</b> Nothing is taken from inside {@link TablePart}: the widths are those of the cells
 * it rules on a page, the type is the size it sets, and a cut word is a row of one word that takes two lines
 * ({@link Piece#lineCount}).</p>
 *
 * <p><b>Repeating a failure.</b> Sheet {@code i} is drawn from the seed {@code SEED + i} alone, and a failure prints
 * that seed and the sheet as the calls that build it, ready for a test of its own in {@link WideTableTest}. Where
 * the console shows the Arabic of it as "?", the report under {@code target/surefire-reports} has the letters. To
 * lay out that one sheet again, or to look further than the build does:</p>
 *
 * <pre>
 * ./mvnw -pl smart-report-pdf test -Dtest=ColumnWidthPropertyTest \
 *     -Dcolumn.widths.seed=20261631 -Dcolumn.widths.sheets=1
 * ./mvnw -pl smart-report-pdf test -Dtest=ColumnWidthPropertyTest -Dcolumn.widths.sheets=20000
 * </pre>
 */
class ColumnWidthPropertyTest {

    /** The seed of the first sheet. Fixed, so every build lays out the same sheets. */
    private static final long SEED = Long.getLong("column.widths.seed", 20_261_225L);
    private static final int SHEETS = Integer.getInteger("column.widths.sheets", 300);
    /** From this many sheets on, the sheets drawn must reach every rule: fewer are a sheet being looked at again. */
    private static final int ENOUGH_TO_REACH_EVERY_RULE = 200;

    /** Between two widths read back from a page, where they are written to five decimals. */
    private static final float DRAWN = 0.01f;
    /** Between two type sizes read back from a page, as a share of the size. */
    private static final float TYPE = 0.001f;
    /** A line width no table rules with, set between two pieces drawn on one page to tell what each of them drew. */
    private static final float NEXT_PIECE = 4321f;

    private static final Paper[] PAPERS = {Paper.A4, Paper.A4.landscape(), Paper.A5, Paper.A5.landscape()};

    private static PDDocument pdf;
    private static FontSet fonts;
    /** One typesetter for the sheets of each direction, as a document has one. */
    private static Typesetter leftToRight;
    private static Typesetter rightToLeft;
    /** The sheets laid out so far: each is drawn and laid out once, for every check. */
    private static final List<Seen> SEEN = new ArrayList<>();

    @BeforeAll
    static void openTheFonts() throws IOException {
        pdf = new PDDocument();
        // A letter the fonts lack stops the test, as it stops a document, instead of being measured as "?".
        fonts = FontSet.load(pdf, null, true);
        leftToRight = new Typesetter(fonts, false);
        rightToLeft = new Typesetter(fonts, true);
    }

    @AfterAll
    static void closeTheFonts() throws IOException {
        SEEN.clear();
        fonts.close();
        pdf.close();
    }

    // ===================== ColumnFit alone =====================

    /**
     * What {@link ColumnFit#fit} says of itself, on widths no table was measured for: each column takes its share
     * of the width by weight, or its narrowest width if that is more, and what the held columns leave is shared by
     * the weights of the others. When even the narrowest widths are wider than the table, it is shared in their
     * proportion.
     */
    @Test
    void aColumnTakesItsShareByWeightOrItsNarrowestWidthIfThatIsMore() {
        Random random = new Random(SEED);
        for (int round = 0; round < 20_000; round++) {
            int columns = 1 + random.nextInt(20);
            boolean points = random.nextBoolean();
            boolean wideWords = random.nextInt(4) == 0;
            float[] weights = new float[columns];
            float[] narrowest = new float[columns];
            for (int i = 0; i < columns; i++) {
                weights[i] = points ? 20 + random.nextInt(181) : 0.5f + random.nextInt(36) * 0.1f;
                // An empty column asks for nothing; the others for their padding and a word.
                narrowest[i] = random.nextInt(10) == 0 ? 0f : 9f + random.nextFloat() * (wideWords ? 200f : 50f);
            }
            float total = 100f + random.nextFloat() * 700f;

            float[] widths = ColumnFit.fit(weights, narrowest, total);

            int at = round;
            Supplier<String> input = () -> "\nseed " + SEED + ", round " + at + ": fit(" + Arrays.toString(weights)
                    + ", " + Arrays.toString(narrowest) + ", " + total + ") = " + Arrays.toString(widths);
            assertEquals(total, total(widths), DRAWN, () -> "the widths add up to the table" + input.get());
            float needed = total(narrowest);
            if (needed >= total) {
                for (int i = 0; i < columns; i++) {
                    assertEquals(total * narrowest[i] / needed, widths[i], DRAWN, () -> "too narrow for every"
                            + " column: shared in the proportion of their narrowest widths" + input.get());
                }
                continue;
            }
            // What one point of weight is worth, read from a column that got more than its narrowest width.
            float worth = Float.NaN;
            for (int i = 0; i < columns; i++) {
                int column = i;
                assertTrue(widths[i] >= narrowest[i],
                        () -> "column " + column + " is narrower than its narrowest width" + input.get());
                if (Float.isNaN(worth) && widths[i] > narrowest[i]) {
                    worth = widths[i] / weights[i];
                }
            }
            for (int i = 0; i < columns && !Float.isNaN(worth); i++) {
                int column = i;
                assertEquals(Math.max(narrowest[i], worth * weights[i]), widths[i], DRAWN, () -> "column " + column
                        + " takes its share by weight, or its narrowest width if that is more" + input.get());
            }
        }
    }

    // ===================== whole tables =====================

    /**
     * {@link ColumnFit} shares out the whole line, whatever the rule that chose the narrowest widths, and a column
     * with a word is given a width for it: the heading's too, where the cells under it are left empty to write in.
     * Such a column was once left no width on a page too narrow for the headings, and its heading was drawn over the
     * column next to it: a name, seven columns of "1,234,567.00" and an empty "Signature" on A5 was such a sheet.
     *
     * <p>While the page holds the cells and the headings of the empty columns, those headings are whole
     * ({@link Promise#holdsTheHeadingsOfEmptyColumns}).</p>
     */
    @Test
    void theColumnsFillTheLineAndAColumnIsGivenAWidthForItsWords() {
        int[] empty = new int[2];
        onEverySheet(seen -> {
            float[] widths = seen.laid().widths();
            Promise promise = seen.promise();

            assertEquals(seen.frame().width(), total(widths), DRAWN,
                    () -> "the columns add up to the line between the margins: " + Arrays.toString(widths));
            for (int i = 0; i < widths.length; i++) {
                int column = i + 1;
                assertTrue(widths[i] >= 0 && Float.isFinite(widths[i]),
                        () -> "column " + column + " has no width a cell can have: " + Arrays.toString(widths));
                assertTrue(widths[i] > 0 || promise.words()[i] == 0,
                        () -> "column " + column + " holds a word and has no width: " + Arrays.toString(widths));
            }
            if (promise.holdsEveryWord() || !promise.hasAnEmptyColumn()) {
                return;
            }
            if (!promise.holdsTheHeadingsOfEmptyColumns()) {
                empty[1]++;
                return;
            }
            empty[0]++;
            for (int i = 0; i < widths.length; i++) {
                float word = promise.words()[i];
                if (promise.cellWords()[i] == 0 && word > 0 && promise.keeps(word)) {
                    int column = i + 1;
                    float needed = word * seen.laid().least() + 2 * TablePart.PAD_X;
                    assertTrue(widths[i] >= needed, () -> "the heading of column " + column + ", left empty, needs "
                            + needed + " points to be whole: " + Arrays.toString(widths));
                }
            }
        });
        if (SHEETS >= ENOUGH_TO_REACH_EVERY_RULE) {
            assertTrue(empty[0] > 0 && empty[1] > 0, "the sheets drawn no longer have a column left empty on a page"
                    + " too narrow for the headings, with room for its own and without: " + Arrays.toString(empty));
        }
    }

    /**
     * The table built again from its seed, and measured by a typesetter that has measured nothing yet: the widths
     * of the words a typesetter keeps from the sheets before must not show in the result.
     */
    @Test
    void theSameSheetIsLaidOutTheSameEveryTime() {
        onEverySheet(seen -> {
            Sheet again = Draft.sheet(seen.sheet().seed());
            Laid second = lay(again.table(), again.frame(new Typesetter(fonts, again.rtl())), again.totalsType(),
                    false);

            assertArrayEquals(seen.laid().widths(), second.widths(), "the same sheet, the same widths");
        });
    }

    /**
     * The promise the three releases were about ({@link TablePart#fittingScale}): while the page holds the widest
     * word of every column at some type the table may be set in, no word is cut, the headings' among them. When it
     * holds them only without the headings, a heading is cut before a figure. Narrower than that, the widths are
     * shared out and nothing is promised.
     *
     * <p>A word is known to be whole from a row that holds it alone: such a row is one line unless its word is cut.
     * So every word of every column is set again in a row of its own under the table's rows, and each heading is
     * left its widest word. Both hold only words the column had already, so they change no width - which is checked
     * first, being the ground the rest stands on.</p>
     *
     * <p>A column is kept for its widest word up to half the table ({@link TablePart#narrowest}): a word wider
     * than that may be cut on any page, and is not looked at.</p>
     */
    @Test
    void noWordIsCutWhileThePageIsWideEnoughForTheWidestWordOfEveryColumn() {
        int[] reached = new int[Reach.values().length];
        onEverySheet(seen -> {
            Promise promise = seen.promise();
            Probed probed = Probed.of(seen.sheet(), seen.frame());
            Part part = TablePart.table(probed.table(), seen.frame());
            Laid laid = read(part, probed.table(), seen.frame(), seen.sheet().totalsType(), false);
            assertArrayEquals(seen.laid().widths(), laid.widths(), "a word of a column set again in a row of its"
                    + " own, and a heading left its widest word, change no width: the ground this test stands on");

            boolean headings = promise.holdsEveryWord();
            if (!headings && !promise.holdsTheCells()) {
                reached[Reach.TOO_NARROW.ordinal()]++;
                return;
            }
            reached[(headings ? Reach.EVERY_WORD : Reach.HEADINGS_CUT).ordinal()]++;
            if (seen.laid().least() < 1f - TYPE) {
                reached[Reach.SET_SMALLER.ordinal()]++;
            }
            float[] words = headings ? promise.words() : promise.cellWords();
            boolean everyColumnKept = true;
            for (float word : words) {
                everyColumnKept &= promise.keeps(word);
            }
            if (!everyColumnKept) {
                reached[Reach.WIDER_THAN_HALF.ordinal()]++;
            }
            Supplier<String> drawn = () -> "\ncolumns " + Arrays.toString(laid.widths()) + " points wide, the type at "
                    + seen.laid().least() + " of its size";

            Pieces pieces = part.pieces();
            Piece heading = part.header();
            if (heading == null && probed.table().headerShown()) {
                heading = pieces.next();
            }
            if (headings && everyColumnKept && heading != null) {
                assertEquals(1, heading.lineCount(), () -> "a heading's widest word is cut: "
                        + probed.table().columns().stream().map(PdfTable.Column::header).toList() + drawn.get());
            }
            List<Piece> rows = new ArrayList<>();
            for (int row = 0; row < probed.table().rows().size(); row++) {
                rows.add(pieces.next());
            }
            for (Probe probe : probed.probes()) {
                if (promise.keeps(words[probe.column()])) {
                    assertEquals(1, rows.get(probe.row()).lineCount(), () -> quote(probe.word()) + " of column "
                            + (probe.column() + 1) + (probe.total() ? ", in a totals row," : "") + " is cut"
                            + drawn.get());
                }
            }
        });
        if (SHEETS >= ENOUGH_TO_REACH_EVERY_RULE) {
            for (Reach reach : Reach.values()) {
                assertTrue(reached[reach.ordinal()] >= SHEETS * reach.share, "the sheets drawn no longer reach \""
                        + reach + "\": " + reached[reach.ordinal()] + " of " + SHEETS + " " + Arrays.toString(reached)
                        + ". A change to the sheets drawn must keep every rule in reach, or this test says nothing"
                        + " of it.");
            }
        }
    }

    /** Which rule a sheet reached; {@code share} is the least part of the sheets that must reach it. */
    private enum Reach {
        /** Wide enough for every word, the headings' among them. */
        EVERY_WORD(0.5f),
        /** Wide enough for the cells' words only: a heading is cut before a figure. */
        HEADINGS_CUT(0.02f),
        /** Too narrow even for that: the widths are shared out. */
        TOO_NARROW(0.03f),
        /** Wide enough, at a smaller type than the document's. */
        SET_SMALLER(0.1f),
        /** Wide enough, with a word wider than half the table. */
        WIDER_THAN_HALF(0.005f);

        private final float share;

        Reach(float share) {
            this.share = share;
        }
    }

    /**
     * {@link TablePart#fittingScale} and {@link TablePart#COMFORT_FLOOR}: one scale for the whole table, never
     * above the document's type and never below the smallest size that reads; and a table whose widest words fit
     * at the document's type is set smaller only to give a column of words its two lines, down to the comfort
     * floor and no further.
     */
    @Test
    void theTypeIsNeverSetSmallerThanItsRulesAllow() {
        onEverySheet(seen -> {
            Laid laid = seen.laid();
            if (Float.isNaN(laid.least())) {
                return; // A table of empty cells sets no type.
            }
            Supplier<String> type = () -> "the type is set at " + laid.least() + " to " + laid.most()
                    + " of its size, the smallest " + laid.smallestType() + " points";
            assertEquals(laid.least(), laid.most(), TYPE, () -> "one scale for the whole table: " + type.get());
            assertTrue(laid.most() <= 1f + TYPE, () -> "never larger than the document's type: " + type.get());
            assertTrue(laid.smallestType() >= PdfStyle.MIN_FONT_SIZE - TYPE,
                    () -> "never below the smallest size that reads: " + type.get());
            if (seen.promise().holdsEveryWordAtFullSize()) {
                assertTrue(laid.least() >= Math.max(seen.promise().floor(), TablePart.COMFORT_FLOOR) - TYPE,
                        () -> "its widest words fit at the document's type, so it is set smaller only for two lines"
                                + " of words, and not below the comfort floor: " + type.get());
            }
        });
    }

    /**
     * What {@link PdfTable} says does not count: a row across the table and the caption of a spanning row "do not
     * make any column wider", and a weight is "relative to the other columns", so twice every weight is the same
     * table.
     */
    @Test
    void aRowAcrossACaptionOverSeveralColumnsAndTheScaleOfTheWeightsWidenNothing() {
        int[] captioned = new int[1];
        onEverySheet(seen -> {
            Sheet sheet = seen.sheet();
            PdfTable table = sheet.table();
            String[] headings = table.columns().stream().map(PdfTable.Column::header).toArray(String[]::new);

            PdfTable bare = sheet.columns(headings, 2f);
            boolean captions = false;
            for (PdfTable.Row row : table.rows()) {
                captions |= row.across() || row.span() > 1;
                if (!row.across()) {
                    add(bare, row, false);
                }
            }
            captioned[0] += captions ? 1 : 0;

            assertArrayEquals(seen.laid().widths(), lay(bare, seen.frame(), sheet.totalsType(), false).widths(),
                    "the rows across the table taken out, the captions emptied and every weight twice what it was:"
                            + " the same widths");
        });
        if (SHEETS >= ENOUGH_TO_REACH_EVERY_RULE) {
            assertTrue(captioned[0] >= SHEETS / 5, "the sheets drawn no longer have captions: " + captioned[0]);
        }
    }

    // ===================== reading a table off the page =====================

    /** A sheet and what every check reads of it. */
    private record Seen(Sheet sheet, Frame frame, Promise promise, Laid laid) {
    }

    @FunctionalInterface
    private interface Check {
        void on(Seen seen) throws Exception;
    }

    /** Runs {@code check} on every sheet; what fails says which sheet, as the calls that build it. */
    private static void onEverySheet(Check check) {
        for (int i = 0; i < SHEETS; i++) {
            Sheet sheet = i < SEEN.size() ? SEEN.get(i).sheet() : Draft.sheet(SEED + i);
            try {
                if (i == SEEN.size()) {
                    Frame frame = sheet.frame(sheet.rtl() ? rightToLeft : leftToRight);
                    SEEN.add(new Seen(sheet, frame, Promise.of(sheet, frame),
                            lay(sheet.table(), frame, sheet.totalsType(), true)));
                }
                check.on(SEEN.get(i));
            } catch (Exception | AssertionError failure) {
                String what = failure instanceof AssertionError ? failure.getMessage()
                        : "laying it out threw " + failure;
                throw new AssertionError(what + "\n\n" + sheet.describe(), failure);
            }
        }
    }

    /**
     * A table laid out, read off what it draws.
     *
     * @param widths       the width of each column, as its cell is ruled
     * @param least        the smallest type it sets over the document's type for the same row, or NaN if what was
     *                     drawn of it has no text
     * @param most         the largest
     * @param smallestType the smallest type it sets, in points
     */
    private record Laid(float[] widths, float least, float most, float smallestType) {
    }

    private static Laid lay(PdfTable table, Frame frame, float totalsType, boolean type) throws Exception {
        return read(TablePart.table(table, frame), table, frame, totalsType, type);
    }

    /**
     * Draws on one page what shows the widths of a table laid out: its heading, or without one its first row
     * with a cell in every column. It is drawn ruled and without its text - a slice of none of its lines - because
     * setting text is most of the time a drawing takes.
     *
     * @param type draw its heading, its first row and its first totals row with their text too, for the type each
     *             is set in
     */
    private static Laid read(Part part, PdfTable table, Frame frame, float totalsType, boolean type)
            throws Exception {
        Pieces pieces = part.pieces();
        Piece heading = part.header();
        if (heading == null && table.headerShown()) {
            heading = pieces.next(); // Taller than a third of the page: drawn once, before the rows.
        }
        List<Piece> drawn = new ArrayList<>();
        List<Float> documentType = new ArrayList<>();
        if (heading != null) {
            drawn.add(heading.slice(0, 0));
            documentType.add(frame.style().headerSize());
            if (type) {
                drawn.add(heading);
                documentType.add(frame.style().headerSize());
            }
        }
        boolean grid = heading != null;
        boolean row = !type;
        boolean totals = !type || table.rows().stream().noneMatch(PdfTable.Row::total);
        for (PdfTable.Row next : table.rows()) {
            if (grid && row && totals) {
                break;
            }
            Piece piece = pieces.next();
            float size = next.total() ? totalsType : frame.style().bodySize();
            if (!grid && !next.across() && next.span() == 1) {
                grid = true;
                drawn.add(piece.slice(0, 0));
                documentType.add(size);
            }
            if (!(next.total() ? totals : row)) {
                totals |= next.total();
                row |= !next.total();
                drawn.add(piece);
                documentType.add(size);
            }
        }
        List<Ink> inks = Ink.of(drawn, table.columns().size());
        float[] widths = null;
        float least = Float.NaN;
        float most = Float.NaN;
        float smallestType = Float.NaN;
        for (int i = 0; i < inks.size(); i++) {
            if (widths == null) {
                widths = inks.get(i).grid();
            }
            for (float size : inks.get(i).sizes()) {
                float scale = size / documentType.get(i);
                least = Float.isNaN(least) ? scale : Math.min(least, scale);
                most = Float.isNaN(most) ? scale : Math.max(most, scale);
                smallestType = Float.isNaN(smallestType) ? size : Math.min(smallestType, size);
            }
        }
        assertNotNull(widths, "neither the heading nor a row rules a cell for every column");
        return new Laid(widths, least, most, smallestType);
    }

    /**
     * What one piece puts on a page.
     *
     * @param grid  the widths of the cells it rules, when it rules one for every column; or {@code null}
     * @param sizes the type sizes it sets
     */
    private record Ink(float[] grid, List<Float> sizes) {

        /** Draws the pieces one after another on a page that goes nowhere, and reads back what each drew. */
        static List<Ink> of(List<Piece> pieces, int columns) throws IOException {
            PDPage page = new PDPage();
            Canvas canvas = new Canvas(pdf);
            canvas.start(page);
            try {
                for (Piece piece : pieces) {
                    piece.draw(canvas, 800f);
                    canvas.lineWidth(NEXT_PIECE);
                }
            } finally {
                canvas.close();
            }
            List<Ink> inks = new ArrayList<>();
            float[] grid = null;
            List<Float> sizes = new ArrayList<>();
            List<Float> operands = new ArrayList<>();
            List<Float> ruled = new ArrayList<>();
            PDFStreamParser parser = new PDFStreamParser(page);
            for (Object token = parser.parseNextToken(); token != null; token = parser.parseNextToken()) {
                if (token instanceof COSNumber number) {
                    operands.add(number.floatValue());
                    continue;
                }
                if (!(token instanceof Operator operator)) {
                    continue;
                }
                switch (operator.getName()) {
                    case "re" -> ruled.add(operands.get(2));
                    case "Tf" -> sizes.add(operands.get(operands.size() - 1));
                    // The cells of a row are ruled in one stroke, in the order of the columns; a fill is a background.
                    case "S" -> {
                        if (grid == null && ruled.size() == columns) {
                            grid = new float[columns];
                            for (int i = 0; i < columns; i++) {
                                grid[i] = ruled.get(i);
                            }
                        }
                        ruled.clear();
                    }
                    case "f" -> ruled.clear();
                    case "w" -> {
                        if (operands.get(0) == NEXT_PIECE) {
                            inks.add(new Ink(grid, sizes));
                            grid = null;
                            sizes = new ArrayList<>();
                        }
                    }
                    default -> {
                    }
                }
                operands.clear();
            }
            assertEquals(pieces.size(), inks.size(), "every piece drawn is read back");
            return inks;
        }
    }

    // ===================== what a sheet is promised =====================

    /**
     * What the page of a sheet can hold, measured as {@link TablePart} measures it: the widest word of each column
     * at the type it is drawn in, before any scale.
     *
     * @param words     the widest word of each column, its heading's among them; zero for a column with no word
     * @param cellWords the same without the headings
     * @param floor     the smallest scale the table may be set at: the smallest type that reads over the smallest
     *                  type of the table
     * @param width     the line between the margins
     */
    private record Promise(float[] words, float[] cellWords, float floor, float width) {

        static Promise of(Sheet sheet, Frame frame) throws Exception {
            PdfTable table = sheet.table();
            PdfStyle style = frame.style();
            int columns = table.columns().size();
            float[] cellWords = new float[columns];
            for (PdfTable.Row row : table.rows()) {
                // A row across the table has no cell, and a caption over several columns is in none of them.
                for (int i = row.span() > 1 ? 1 : 0; i < columns && !row.across(); i++) {
                    float word = frame.text().widestWord(row.cells()[i], row.total() || i == sheet.boldColumn(),
                            row.total() ? sheet.totalsType() : style.bodySize());
                    cellWords[i] = Math.max(cellWords[i], word);
                }
            }
            float[] words = cellWords.clone();
            float smallest = Math.min(style.bodySize(), sheet.totalsType());
            if (table.headerShown()) {
                smallest = Math.min(smallest, style.headerSize());
                for (int i = 0; i < columns; i++) {
                    String heading = table.columns().get(i).header();
                    words[i] = Math.max(words[i], frame.text().widestWord(heading, true, style.headerSize()));
                }
            }
            return new Promise(words, cellWords, PdfStyle.MIN_FONT_SIZE / smallest, frame.width());
        }

        /** The page holds the widest word of every column, headings too, at a type the table may be set in. */
        boolean holdsEveryWord() {
            return holds(words, 1f) || holds(words, Math.min(1f, floor));
        }

        /** The same for the words of the cells alone. */
        boolean holdsTheCells() {
            return holds(cellWords, 1f) || holds(cellWords, Math.min(1f, floor));
        }

        /** The cells and, whole, the heading of every column left empty: nothing but its heading is in it. */
        boolean holdsTheHeadingsOfEmptyColumns() {
            float[] kept = cellWords.clone();
            for (int i = 0; i < kept.length; i++) {
                kept[i] = cellWords[i] > 0 ? cellWords[i] : words[i];
            }
            return holds(kept, 1f) || holds(kept, Math.min(1f, floor));
        }

        boolean hasAnEmptyColumn() {
            for (int i = 0; i < words.length; i++) {
                if (words[i] > 0 && cellWords[i] == 0) {
                    return true;
                }
            }
            return false;
        }

        boolean holdsEveryWordAtFullSize() {
            return holds(words, 1f);
        }

        private boolean holds(float[] widest, float scale) {
            return total(TablePart.narrowest(widest, scale, width)) <= width;
        }

        /** A column whose widest word is this one is kept for it at any scale: narrower than half the table. */
        boolean keeps(float word) {
            return TablePart.narrowest(new float[]{word}, 1f, width)[0] + TablePart.SHRUNK_ROOM < width / 2;
        }
    }

    /** A word of a column, alone in a row of its own under the rows of the table. */
    private record Probe(int row, int column, String word, boolean total) {
    }

    /**
     * The sheet's table with what shows a cut word: each heading left its widest word, and under the rows every
     * word of every column in a row of its own, in a totals row if it came from one.
     */
    private record Probed(PdfTable table, List<Probe> probes) {

        static Probed of(Sheet sheet, Frame frame) throws Exception {
            PdfTable source = sheet.table();
            int columns = source.columns().size();
            String[] headings = new String[columns];
            for (int i = 0; i < columns; i++) {
                headings[i] = "";
                float widest = 0;
                for (String word : words(source.columns().get(i).header())) {
                    float width = frame.text().widestWord(word, true, frame.style().headerSize());
                    if (width > widest) {
                        widest = width;
                        headings[i] = word;
                    }
                }
            }
            PdfTable table = sheet.columns(headings, 1f);
            for (PdfTable.Row row : source.rows()) {
                add(table, row, true);
            }
            List<Probe> probes = new ArrayList<>();
            for (int i = 0; i < columns; i++) {
                Set<String> seen = new HashSet<>();
                for (PdfTable.Row row : source.rows()) {
                    if (row.across() || row.span() > 1 && i == 0) {
                        continue;
                    }
                    for (String word : words(row.cells()[i])) {
                        if (!seen.add((row.total() ? "total " : "row ") + word)) {
                            continue;
                        }
                        String[] cells = new String[columns];
                        cells[i] = word;
                        if (row.total()) {
                            table.totals(cells);
                        } else {
                            table.row(cells);
                        }
                        probes.add(new Probe(table.rows().size() - 1, i, word, row.total()));
                    }
                }
            }
            return new Probed(table, probes);
        }
    }

    /**
     * The words of a cell as its column measures them ({@link Typesetter#widestWord}): cut at the spaces, the first
     * of each line with the spaces before it, which are part of the line.
     */
    private static List<String> words(String cell) {
        List<String> words = new ArrayList<>();
        for (String line : cell.split("\n")) {
            String text = line.strip();
            if (text.isEmpty()) {
                continue;
            }
            String indent = line.substring(0, line.indexOf(text.charAt(0)));
            String[] split = text.split(" +");
            for (int i = 0; i < split.length; i++) {
                words.add(i == 0 ? indent + split[i] : split[i]);
            }
        }
        return words;
    }

    /** Adds {@code row} to {@code table} as it was added to its own; without its caption, if it has one, on demand. */
    private static void add(PdfTable table, PdfTable.Row row, boolean caption) {
        String[] cells = row.cells();
        if (row.across()) {
            table.rowAcross(cells[0], false);
        } else if (row.span() > 1) {
            String[] given = new String[cells.length - row.span() + 1];
            given[0] = caption ? cells[0] : "";
            System.arraycopy(cells, row.span(), given, 1, given.length - 1);
            if (row.total()) {
                table.totalsSpanning(row.span(), given);
            } else {
                table.rowSpanning(row.span(), given);
            }
        } else if (row.total()) {
            table.totals(cells);
        } else {
            table.row(cells);
        }
    }

    private static float total(float[] values) {
        float sum = 0;
        for (float value : values) {
            sum += value;
        }
        return sum;
    }

    private static String quote(String text) {
        return '"' + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + '"';
    }

    // ===================== a sheet =====================

    /**
     * One sheet: a table, and the document it is the only part of.
     *
     * @param totalsSize {@link PdfOptions#withTotalsFontSize}, or zero for the size of the rows
     * @param boldColumn the column a cell rule sets in bold, or -1
     */
    private record Sheet(long seed, Paper paper, boolean rtl, float textScale, float totalsSize, int boldColumn,
                         PdfTable table) {

        /** The style {@link PdfDocument} gives a document on this paper at this text scale. */
        PdfStyle style() {
            PdfStyle style = PdfStyle.forPaper(paper);
            return textScale == 1f ? style : style.scaled(textScale);
        }

        float totalsType() {
            return totalsSize > 0 ? totalsSize : style().bodySize();
        }

        /** What {@link PageWriter} measures the parts of that document on: the line between its margins. */
        Frame frame(Typesetter text) {
            PdfStyle style = style();
            float left = style.margin();
            float right = paper.width() - style.margin();
            return new Frame(text, style, rtl, left, right, right - left, paper.height() - 2 * style.margin(),
                    paper.height(), 0, totalsSize, false);
        }

        /** The table's columns with other headings and every weight times {@code weights}, and no row yet. */
        PdfTable columns(String[] headings, float weights) {
            PdfTable copy = PdfTable.create();
            if (!table.headerShown()) {
                copy.withoutHeader();
            }
            for (int i = 0; i < headings.length; i++) {
                PdfTable.Column column = table.columns().get(i);
                copy.column(headings[i], column.weight() * weights, column.align());
            }
            return bold(copy, boldColumn);
        }

        /** The sheet as the calls that build it. */
        String describe() {
            StringBuilder out = new StringBuilder("sheet of seed ").append(seed).append(" (-Dcolumn.widths.seed=")
                    .append(seed).append(" -Dcolumn.widths.sheets=1 lays it out alone):\n");
            out.append("PdfTable table = PdfTable.create()");
            if (!table.headerShown()) {
                out.append(".withoutHeader()");
            }
            for (PdfTable.Column column : table.columns()) {
                out.append("\n        .column(").append(quote(column.header())).append(", ").append(column.weight())
                        .append("f, Align.").append(column.align()).append(')');
            }
            if (boldColumn >= 0) {
                out.append("\n        .cellStyle((row, column, text) -> column == ").append(boldColumn)
                        .append(" ? CellStyle.bold() : CellStyle.PLAIN)");
            }
            for (PdfTable.Row row : table.rows()) {
                String[] cells = row.cells();
                if (row.across()) {
                    out.append("\n        .rowAcross(").append(quote(cells[0])).append(", false)");
                    continue;
                }
                out.append("\n        .").append(row.span() > 1 ? row.total() ? "totalsSpanning(" : "rowSpanning("
                        : row.total() ? "totals(" : "row(");
                if (row.span() > 1) {
                    out.append(row.span()).append(", ").append(quote(cells[0])).append(cells.length > row.span()
                            ? ", " : "");
                }
                for (int i = row.span() > 1 ? row.span() : 0; i < cells.length; i++) {
                    out.append(quote(cells[i])).append(i < cells.length - 1 ? ", " : "");
                }
                out.append(')');
            }
            out.append(";\nPdfDocument.").append(rtl ? "rtl" : "ltr").append("(Paper.").append(paper.name())
                    .append(paper.isLandscape() ? ".landscape()" : "").append(").table(table)");
            if (textScale != 1f || totalsSize > 0) {
                out.append(".options(o -> o").append(textScale != 1f ? ".withTextScale(" + textScale + "f)" : "")
                        .append(totalsSize > 0 ? ".withTotalsFontSize(" + totalsSize + "f)" : "").append(')');
            }
            return out.append(';').toString();
        }
    }

    private static PdfTable bold(PdfTable table, int column) {
        return column < 0 ? table
                : table.cellStyle((row, at, text) -> at == column ? CellStyle.bold() : CellStyle.PLAIN);
    }

    // ===================== drawing a sheet from a seed =====================

    private enum Kind { AMOUNT, COUNT, CODE, DATE, WORDS }

    /** A sheet drawn from one seed: everything on it comes from that number. */
    private static final class Draft {

        private static final String[] ARABIC = {"البند", "الكمية", "السعر", "الإجمالي", "الخصم", "الوحدة", "الباركود",
                "الصنف", "المخزن", "التاريخ", "البيان", "مدين", "دائن", "الرصيد", "ملاحظات", "الضريبة", "نقدية",
                "محفظة", "بنك", "إيجار", "كهرباء", "رواتب", "مصروفات", "إيرادات", "مبيعات", "مشتريات", "مرتجعات",
                "العميل", "المورد", "الفاتورة", "سكر", "أبيض", "ناعم", "لبن", "جهينة", "كامل", "الدسم", "لتر", "كرتونة",
                "زيت", "عباد", "الشمس", "أرز", "مصري", "فاخر", "كيلو", "شركة", "الدلتا", "للسكر", "مياه", "معدنية",
                "من", "في", "على", "رقم", "عبوة", "قطعة", "لا", "الأول", "آخر", "مؤجل", "بيبسي", "مل"};
        private static final String[] LATIN = {"Item", "Qty", "Price", "Total", "Discount", "Unit", "Barcode", "Name",
                "Store", "Date", "Notes", "Debit", "Credit", "Balance", "Tax", "Cash", "Wallet", "Bank", "Rent",
                "Power", "Wages", "Expenses", "Sales", "Returns", "Customer", "Supplier", "Invoice", "Fine", "white",
                "sugar", "Juhayna", "full", "cream", "milk", "one", "litre", "carton", "Mineral", "water", "kg", "by",
                "the", "Delta", "Sugar", "Company", "of", "in", "No.", "Pack", "Cola", "ml"};
        private static final String[] LONG_ARABIC = {"والتسويات", "الاستثنائية", "المستحقات", "والاستقطاعات",
                "الاستهلاكات", "والمتحصلات", "المستودعات", "بالمرتجعات"};
        private static final String[] LONG_LATIN = {"AdjustmentsAndCorrections", "Reconciliation", "Depreciation",
                "OutstandingBalance", "Miscellaneous", "Reimbursements", "UndeliveredQuantity"};
        private static final String ARABIC_LETTERS = "ابتثجحخدذرزسشصضطظعغفقكلمنهويةىأإآؤئ";
        private static final String LATIN_LETTERS = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";

        private final Random random;
        /** The language of the sheet; a word in the other one turns up all the same. */
        private final boolean arabic;

        private Draft(Random random, boolean arabic) {
            this.random = random;
            this.arabic = arabic;
        }

        static Sheet sheet(long seed) {
            Random random = new Random(seed);
            Paper paper = PAPERS[random.nextInt(PAPERS.length)];
            boolean rtl = random.nextBoolean();
            Draft draft = new Draft(random, random.nextInt(100) < 85 == rtl);
            float textScale = draft.chance(65) ? 1f : ReportLook.MIN_TEXT_SCALE
                    + random.nextFloat() * (ReportLook.MAX_TEXT_SCALE - ReportLook.MIN_TEXT_SCALE);
            float totalsSize = draft.chance(15) ? PdfStyle.MIN_FONT_SIZE + random.nextInt(21) * 0.5f : 0f;
            return draft.sheet(seed, paper, rtl, textScale, totalsSize);
        }

        private Sheet sheet(long seed, Paper paper, boolean rtl, float textScale, float totalsSize) {
            // A sheet is made for its paper: up to a column for every 40 points of it, and now and then far more.
            int most = Math.round(paper.width() / 40);
            int columns = chance(45) ? between(1, most / 3) : chance(60) ? between(most / 3 + 1, 2 * most / 3)
                    : chance(80) ? between(2 * most / 3 + 1, most) : between(most + 1, 2 * most);
            // What the sheet is like: how many of its columns are figures, how long its headings and how it weighs.
            int figures = random.nextInt(101);
            int longHeadings = new int[]{0, 0, 10, 40, 100}[random.nextInt(5)];
            int weighing = random.nextInt(3);
            Kind[] kinds = new Kind[columns];
            int[] sizes = new int[columns];
            PdfTable table = PdfTable.create();
            if (chance(10)) {
                table.withoutHeader();
            }
            for (int i = 0; i < columns; i++) {
                kinds[i] = chance(figures) ? chance(70) ? Kind.AMOUNT : Kind.COUNT
                        : chance(60) ? Kind.WORDS : chance(60) ? Kind.CODE : Kind.DATE;
                // Digits of a figure, or how long the text of a column of words runs.
                sizes[i] = kinds[i] == Kind.WORDS ? random.nextInt(3) : between(1, 7);
                float weight = weighing == 0 ? 1f : weighing == 1 ? 0.5f + random.nextInt(36) * 0.1f : between(20, 200);
                table.column(heading(kinds[i], longHeadings), weight, align(kinds[i]));
            }
            int boldColumn = chance(10) ? random.nextInt(columns) : -1;
            bold(table, boldColumn);
            // A column left empty to write in: a signature, a note. Drawn apart, so the other sheets stay as they were.
            Random pen = new Random(~seed);
            int toWriteIn = pen.nextInt(100) < 20 ? pen.nextInt(columns) : -1;
            int rows = between(1, 7);
            for (int row = 0; row < rows; row++) {
                if (chance(8)) {
                    table.rowAcross(text(between(3, 14)), false);
                }
                if (columns > 1 && chance(8)) {
                    int span = between(2, columns);
                    String[] cells = new String[columns - span + 1];
                    cells[0] = text(between(1, 6));
                    for (int i = 1; i < cells.length; i++) {
                        cells[i] = cell(kinds[span - 1 + i], sizes[span - 1 + i]);
                    }
                    leaveEmpty(cells, toWriteIn < span ? -1 : toWriteIn - span + 1); // The caption is no cell of it.
                    if (chance(30)) {
                        table.totalsSpanning(span, cells);
                    } else {
                        table.rowSpanning(span, cells);
                    }
                }
                String[] cells = new String[columns];
                for (int i = 0; i < columns; i++) {
                    cells[i] = cell(kinds[i], sizes[i]);
                }
                if (row == 0 && chance(6)) {
                    // A word no column can hold: wider than half of most tables.
                    cells[random.nextInt(columns)] = letters(LATIN_LETTERS, between(40, 90));
                }
                leaveEmpty(cells, toWriteIn);
                table.row(cells);
            }
            if (chance(45)) {
                String[] cells = new String[columns];
                for (int i = 0; i < columns; i++) {
                    cells[i] = kinds[i] == Kind.AMOUNT || kinds[i] == Kind.COUNT
                            ? chance(85) ? amount(Math.min(sizes[i] + 1, 10)) : ""
                            : i == 0 ? arabic ? "الإجمالي" : "Total - Line Count: " + rows : "";
                }
                leaveEmpty(cells, toWriteIn);
                table.totals(cells);
            }
            return new Sheet(seed, paper, rtl, textScale, totalsSize, boldColumn, table);
        }

        /** @param column the cell to empty, or -1 for none */
        private static void leaveEmpty(String[] cells, int column) {
            if (column >= 0) {
                cells[column] = "";
            }
        }

        private String heading(Kind kind, int longHeadings) {
            if (chance(3)) {
                return "";
            }
            if (chance(longHeadings)) {
                return longWord();
            }
            if (kind != Kind.WORDS && chance(15)) {
                return String.valueOf(between(1, 12));
            }
            return text(chance(70) ? 1 : between(2, 3));
        }

        private Align align(Kind kind) {
            return switch (kind) {
                case AMOUNT, COUNT -> chance(85) ? Align.END : chance(50) ? Align.CENTER : Align.START;
                case CODE, DATE -> chance(50) ? Align.START : Align.CENTER;
                case WORDS -> chance(85) ? Align.START : chance(60) ? Align.CENTER : Align.END;
            };
        }

        /** A cell of a column; now and then empty, or not given at all. */
        private String cell(Kind kind, int size) {
            if (chance(6)) {
                return chance(50) ? "" : null;
            }
            return switch (kind) {
                case AMOUNT -> amount(size);
                case COUNT -> chance(50) ? String.valueOf(random.nextInt(10_000))
                        : chance(60) ? String.format(Locale.ROOT, "%,.3f", random.nextInt(2_000_000) / 1000.0)
                        : random.nextInt(500) + " " + word();
                case CODE -> code();
                case DATE -> chance(60) ? date() : chance(50) ? date().replace('-', '/') : date() + " " + time();
                case WORDS -> lines(size);
            };
        }

        /** An amount of this many digits before the point, now and then negative in one of the ways ledgers write. */
        private String amount(int digits) {
            long piastres = (long) (random.nextDouble() * Math.pow(10, digits + 2));
            String amount = String.format(Locale.ROOT, "%,.2f", piastres / 100.0);
            return chance(8) ? "-" + amount : chance(4) ? "(" + amount + ")" : chance(3) ? amount + "-" : amount;
        }

        private String code() {
            int pick = random.nextInt(10);
            if (pick < 4) {
                return "622" + String.format(Locale.ROOT, "%010d", (long) (random.nextDouble() * 1e10));
            }
            if (pick < 6) {
                return letters(LATIN_LETTERS, 2).toUpperCase(Locale.ROOT) + between(100, 99_999);
            }
            if (pick < 8) {
                return letters(LATIN_LETTERS, between(3, 8)).toLowerCase(Locale.ROOT) + "-" + between(1, 999);
            }
            return pick < 9 ? "A-" + between(1, 99) + "/" + between(1, 9) : "0100 " + between(100, 999) + " "
                    + between(1000, 9999);
        }

        private String date() {
            return String.format(Locale.ROOT, "%04d-%02d-%02d", between(2019, 2027), between(1, 12), between(1, 28));
        }

        private String time() {
            return String.format(Locale.ROOT, "%02d:%02d", between(0, 23), between(0, 59));
        }

        /**
         * The text of a column of words: a name, a few words or a note, by {@code length}; now and then set in
         * from the start of its line as an item under its group, or on two lines.
         */
        private String lines(int length) {
            int words = length == 0 ? between(1, 2) : length == 1 ? between(2, 5) : between(5, 12);
            String text = (chance(6) ? chance(50) ? "  " : "    " : "") + text(words);
            if (words > 1 && chance(4)) {
                text = text.replaceFirst("(?<=\\S) ", chance(50) ? "\n" : "\n  ");
            }
            return text;
        }

        /** Words a space apart: mostly of the sheet's language, with the other and a number among them. */
        private String text(int words) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < words; i++) {
                text.append(i == 0 ? "" : " ").append(chance(8) ? String.valueOf(random.nextInt(2_000)) : word());
            }
            return text.toString();
        }

        /** A word of the sheet's language, or now and then of the other: one that sheets use, or letters at random. */
        private String word() {
            boolean inArabic = chance(88) == arabic;
            if (chance(65)) {
                String[] known = inArabic ? ARABIC : LATIN;
                return known[random.nextInt(known.length)];
            }
            return letters(inArabic ? ARABIC_LETTERS : LATIN_LETTERS, chance(6) ? between(11, 24) : between(1, 10));
        }

        /** One long word, as a heading written without a space. */
        private String longWord() {
            if (chance(50)) {
                String[] known = arabic ? LONG_ARABIC : LONG_LATIN;
                return known[random.nextInt(known.length)];
            }
            return letters(arabic ? ARABIC_LETTERS : LATIN_LETTERS, between(12, 30));
        }

        private String letters(String alphabet, int count) {
            StringBuilder word = new StringBuilder(count);
            for (int i = 0; i < count; i++) {
                word.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }
            return word.toString();
        }

        private boolean chance(int percent) {
            return random.nextInt(100) < percent;
        }

        private int between(int low, int high) {
            return low + random.nextInt(high - low + 1);
        }
    }
}
