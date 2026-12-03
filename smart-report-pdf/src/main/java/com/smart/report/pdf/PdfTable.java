package com.smart.report.pdf;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * A table inside a {@link PdfDocument}: columns with their headers and weights, rows, and totals rows.
 *
 * <p>Columns and cells are written <b>in logical order</b> (the first column is the one the reader starts
 * with), and the document places the first column on the right of an Arabic page and on the left of an
 * English one. The table header repeats at the top of every page the table spans.</p>
 *
 * <p>A column weight is a share of the table width, but no column gets narrower than its longest word: a word
 * is never broken, and text longer than the column width wraps onto more than one line.</p>
 */
public final class PdfTable {

    record Column(String header, float weight, Align align) {
    }

    /**
     * @param withPrevious the row moves to a new page together with the row before it: a subtotal with the last
     *                     row of its group
     * @param grand        the grand total under subtotals, styled so it stands apart from them
     */
    /**
     * @param joinNext    this row and the next one are one unit: no line between them, and they move together
     *                    ({@link #rowJoinedToNext})
     * @param across      the first cell is the row's only text and takes the whole width of the table
     *                    ({@link #rowAcross})
     * @param span        how many columns the first cell covers ({@link #rowSpanning}); 1 for an ordinary row
     * @param details     the lines under the row, one cell per {@link #detailColumn} ({@link #details})
     * @param detailTitle what heads the first column of the lines, or blank for that column's own heading
     */
    record Row(int index, String[] cells, boolean total, boolean withPrevious, boolean grand, boolean joinNext,
               boolean across, int span, List<String[]> details, String detailTitle) {

        Row(int index, String[] cells, boolean total, boolean withPrevious, boolean grand, boolean joinNext,
            boolean across) {
            this(index, cells, total, withPrevious, grand, joinNext, across, 1, List.of(), "");
        }

        Row withDetails(String title, List<String[]> lines) {
            return new Row(index, cells, total, withPrevious, grand, joinNext, across, span, lines, title);
        }
    }

    /**
     * A cell style rule. It is called for every cell in the data and totals rows (not the header), and returns
     * {@link CellStyle#PLAIN} for a cell that keeps its row style.
     */
    @FunctionalInterface
    public interface CellRule {

        /**
         * @param row    the zero-based row number in the order the rows were added, totals rows included
         * @param column the zero-based column number in logical order (the first column added)
         * @param text   the cell text as written
         */
        CellStyle style(int row, int column, String text);
    }

    private final List<Column> columns = new ArrayList<>();
    private final List<Column> detailColumns = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private final List<CellRule> rules = new ArrayList<>();
    private boolean headerShown = true;
    private float totalSizeBoost;

    private PdfTable() {
    }

    public static PdfTable create() {
        return new PdfTable();
    }

    /** A column with weight 1, aligned to the start of the line. */
    public PdfTable column(String header) {
        return column(header, 1f, Align.START);
    }

    /** A column aligned to the start of the line. */
    public PdfTable column(String header, float weight) {
        return column(header, weight, Align.START);
    }

    /**
     * @param weight the column's share of the table width, relative to the other columns (22, 14 and 64, for
     *               example)
     * @param align  the alignment of the column cells; the column header is always centred
     */
    public PdfTable column(String header, float weight, Align align) {
        if (!(weight > 0)) {
            throw new IllegalArgumentException("Column weight must be positive.");
        }
        if (!rows.isEmpty()) {
            throw new IllegalStateException("Add every column before the first row.");
        }
        columns.add(new Column(header == null ? "" : header, weight, align == null ? Align.START : align));
        return this;
    }

    /**
     * A data row: one cell per column, in order. A shorter row is filled up with empty cells, and {@code null} is
     * an empty cell.
     */
    public PdfTable row(String... cells) {
        rows.add(new Row(rows.size(), fitted(cells), false, joined(), false, false, false));
        return this;
    }

    /**
     * A data row whose first cell covers the first {@code span} columns: a caption that names the row across the
     * columns it has nothing in, such as the balance brought forward across the date, the kind and the reference of
     * an account statement, with its amount under the balance. The cells after the first fill the columns after the
     * span, one each; a shorter row is filled up with empty cells. The caption wraps at the width of its columns and
     * does not make any of them wider, so a single word longer than that width is broken. For {@link #cellStyle} it
     * is column 0.
     *
     * @param cells the caption, then one cell per column after the span
     * @throws IllegalArgumentException if {@code span} is not between 1 and the number of columns, or the row has
     *                                  more cells than the columns it reaches
     */
    public PdfTable rowSpanning(int span, String... cells) {
        rows.add(spanning(span, cells, false));
        return this;
    }

    /**
     * A totals row whose first cell covers the first {@code span} columns ({@link #rowSpanning}): the closing line
     * of an account statement, its caption across the columns before the balance and its figure under it.
     */
    public PdfTable totalsSpanning(int span, String... cells) {
        rows.add(spanning(span, cells, true));
        return this;
    }

    private Row spanning(int span, String[] cells, boolean total) {
        if (columns.isEmpty()) {
            throw new IllegalStateException("Add the table's columns before its rows.");
        }
        if (span < 1 || span > columns.size()) {
            throw new IllegalArgumentException(
                    "A first cell covers 1 to " + columns.size() + " columns, not " + span + ".");
        }
        int reach = columns.size() - span + 1;
        int given = cells == null ? 0 : cells.length;
        if (given > reach) {
            throw new IllegalArgumentException("A row whose first cell covers " + span + " columns has at most "
                    + reach + " cells, not " + given + ".");
        }
        String[] out = new String[columns.size()];
        java.util.Arrays.fill(out, "");
        for (int i = 0; i < given; i++) {
            String cell = cells[i] == null ? "" : cells[i];
            out[i == 0 ? 0 : span - 1 + i] = cell;
        }
        return new Row(rows.size(), out, total, joined(), false, false, false, span, List.of(), "");
    }

    /**
     * A column of the lines under a row ({@link #details}): the items of an invoice under the invoice's row on an
     * account statement. The lines have columns of their own, measured over every row's lines together, so the
     * quantities of two invoices a page apart stand in one column. Add every one before the first row.
     *
     * @param weight the column's share of the lines' width
     * @param align  the alignment of the column's cells and heading: {@link Align#END} for a figure
     */
    public PdfTable detailColumn(String header, float weight, Align align) {
        if (!(weight > 0)) {
            throw new IllegalArgumentException("Column weight must be positive.");
        }
        if (!rows.isEmpty()) {
            throw new IllegalStateException("Add every column of the lines before the first row.");
        }
        detailColumns.add(new Column(header == null ? "" : header, weight, align == null ? Align.START : align));
        return this;
    }

    /**
     * The lines under the row just added, one cell per {@link #detailColumn}: what an invoice holds, under the
     * invoice's row. They are set in from the row's start, behind a bar in the table header's colour on a light
     * shade of the totals row's colour (the bar alone, saving ink), with headings of their own in smaller type.
     *
     * <ul>
     *   <li>The row and its lines are one unit: they move to a new page together when the rest of the page has no
     *       room for them and a page has. Lines longer than a page start where the row is and carry on at the top
     *       of the next, their headings repeated there. The row itself is never split between two pages.</li>
     *   <li>{@code title} takes the place of the first column's heading - "items of invoice 197" - so lines that
     *       carry on on another page than their row still say whose they are. Blank keeps the heading.</li>
     *   <li>A shorter line is filled up with empty cells, and {@code null} is an empty cell. No lines leave the row
     *       as it was, and the table too: nothing is asked of it.</li>
     * </ul>
     *
     * @throws IllegalStateException    if there is no row yet, the last row is a totals row or a row across the
     *                                  table, it already has lines, or the table has no {@link #detailColumn}
     * @throws IllegalArgumentException if a line has more cells than the lines have columns
     */
    public PdfTable details(String title, List<String[]> lines) {
        Objects.requireNonNull(lines, "lines");
        if (lines.isEmpty()) {
            return this;
        }
        if (rows.isEmpty()) {
            throw new IllegalStateException("The lines belong to a row: add the row first.");
        }
        if (detailColumns.isEmpty()) {
            throw new IllegalStateException("Add the columns of the lines (detailColumn) before the first row.");
        }
        Row last = rows.get(rows.size() - 1);
        if (last.total() || last.across()) {
            throw new IllegalStateException("Lines go under a data row, not a totals row or a row across the table.");
        }
        if (!last.details().isEmpty()) {
            throw new IllegalStateException("The row already has its lines.");
        }
        List<String[]> kept = new ArrayList<>(lines.size());
        for (String[] line : lines) {
            int given = line == null ? 0 : line.length;
            if (given > detailColumns.size()) {
                throw new IllegalArgumentException("A line has " + given + " cells but the lines have "
                        + detailColumns.size() + " columns.");
            }
            String[] out = new String[detailColumns.size()];
            for (int i = 0; i < out.length; i++) {
                String cell = i < given ? line[i] : null;
                out[i] = cell == null ? "" : cell;
            }
            kept.add(out);
        }
        rows.set(rows.size() - 1, last.withDetails(title == null ? "" : title.strip(), List.copyOf(kept)));
        return this;
    }

    /**
     * One row per item; {@code cells} turns the item into its cells. This is where amounts and dates are
     * formatted.
     */
    public <T> PdfTable rows(Iterable<T> items, Function<? super T, String[]> cells) {
        for (T item : items) {
            row(cells.apply(item));
        }
        return this;
    }

    /** A totals row: bold text on a distinct background, with its cells exactly under their columns. */
    public PdfTable totals(String... cells) {
        rows.add(new Row(rows.size(), fitted(cells), true, joined(), false, false, false));
        return this;
    }

    /**
     * A subtotal row under a group of rows. It looks like {@link #totals}, but it never lands alone at the top of
     * a new page: if the rest of the page has no room for it, the last row before it moves with it. A report of
     * groups - each invoice's lines with the invoice's total - puts one under every group and closes with
     * {@link #grandTotal}.
     *
     * @throws IllegalStateException if the table has no row yet: a subtotal goes under the rows it adds up
     */
    public PdfTable subtotal(String... cells) {
        if (rows.isEmpty()) {
            throw new IllegalStateException("A subtotal goes under the rows it adds up.");
        }
        rows.add(new Row(rows.size(), fitted(cells), true, true, false, false, false));
        return this;
    }

    /**
     * The grand total of a table that has subtotals ({@link #subtotal}). It looks like {@link #totals}, with a
     * thick line above it and a double line below it, as in an accounting ledger, so it is not confused with the
     * last subtotal right above it.
     */
    public PdfTable grandTotal(String... cells) {
        rows.add(new Row(rows.size(), fitted(cells), true, joined(), true, false, false));
        return this;
    }

    /**
     * A style for specific cells: {@code (row, column, text) -> column == 2 && text.startsWith("-")
     * ? CellStyle.color(0xC62828) : CellStyle.PLAIN}. Several rules are combined in order, and a later rule wins
     * for whatever it sets.
     */
    public PdfTable cellStyle(CellRule rule) {
        rules.add(Objects.requireNonNull(rule, "rule"));
        return this;
    }

    /**
     * Negative amounts in red ({@link CellStyle#RED}) in these columns (zero-based, in logical order), or in all
     * columns when none are given. A negative is a number that starts with {@code -} or {@code −}, ends with
     * {@code -} ({@code 1,200.00-}), or is in brackets ({@code (1,200.00)}) as in accounting ledgers.
     */
    public PdfTable negativeInRed(int... columns) {
        int[] chosen = columns == null ? new int[0] : columns.clone();
        return cellStyle((row, column, text) -> {
            boolean wanted = chosen.length == 0;
            for (int c : chosen) {
                wanted |= c == column;
            }
            return wanted && negative(text) ? CellStyle.color(CellStyle.RED) : CellStyle.PLAIN;
        });
    }

    /** The text of a negative number: {@code -5}, {@code −5}, {@code 5-}, {@code (5)}, with Latin or Arabic digits. */
    static boolean negative(String text) {
        if (text == null) {
            return false;
        }
        String value = text.strip();
        if (value.length() < 2 || value.codePoints().noneMatch(Character::isDigit)) {
            return false;
        }
        char first = value.charAt(0);
        char last = value.charAt(value.length() - 1);
        return first == '-' || first == '\u2212' || last == '-' || last == '\u2212' || first == '(' && last == ')';
    }

    /** The cell style from all the rules. */
    CellStyle styleOf(Row row, int column) {
        CellStyle style = CellStyle.PLAIN;
        for (CellRule rule : rules) {
            style = style.under(rule.style(row.index(), column, row.cells()[column]));
        }
        return style;
    }

    /**
     * A row with no line under it, always on the same page as the row after it. For example, on a receipt the
     * item name is on its own line, with the quantity, price and total under it.
     */
    PdfTable rowJoinedToNext(String... cells) {
        rows.add(new Row(rows.size(), fitted(cells), false, joined(), false, true, false));
        return this;
    }

    /**
     * A row of one text across the whole width of the table, at the start side, wrapped at that width: a group's
     * heading above its rows, or the description of a movement on a receipt roll above its amounts. It does not
     * make any column wider. It is a row like the others for {@link #cellStyle}: a rule for its index (column 0)
     * can set it in bold.
     *
     * @param joinNext no line under it, and always on the same page as the row after it: a heading is never left
     *                 alone at the foot of a page
     */
    public PdfTable rowAcross(String text, boolean joinNext) {
        rows.add(new Row(rows.size(), fitted(new String[]{text}), false, joined(), false, joinNext, true));
        return this;
    }

    /** The next row moves with the row before it if that row is a {@link #rowJoinedToNext}. */
    private boolean joined() {
        return !rows.isEmpty() && rows.get(rows.size() - 1).joinNext();
    }

    /** A table with no header, for summaries (a label and its value), for example. */
    public PdfTable withoutHeader() {
        this.headerShown = false;
        return this;
    }

    /** Makes the totals row font larger by this many points, for the number the reader is looking for. */
    PdfTable totalSizeBoost(float points) {
        this.totalSizeBoost = points;
        return this;
    }

    private String[] fitted(String[] cells) {
        if (columns.isEmpty()) {
            throw new IllegalStateException("Add the table's columns before its rows.");
        }
        int given = cells == null ? 0 : cells.length;
        if (given > columns.size()) {
            throw new IllegalArgumentException(
                    "The row has " + given + " cells but the table has " + columns.size() + " columns.");
        }
        String[] out = new String[columns.size()];
        for (int i = 0; i < out.length; i++) {
            String cell = i < given ? cells[i] : null;
            out[i] = cell == null ? "" : cell;
        }
        return out;
    }

    List<Column> columns() {
        return columns;
    }

    List<Column> detailColumns() {
        return detailColumns;
    }

    List<Row> rows() {
        return rows;
    }

    boolean headerShown() {
        return headerShown;
    }

    float totalSizeBoost() {
        return totalSizeBoost;
    }
}
