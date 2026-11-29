package com.smart.report.pdf;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * A statement of figures in lines, where the kind of each line is what matters: a profit and loss statement, a
 * summary of a trial balance, a cash flow page. The program supplies every label and every amount already
 * formatted; the document computes nothing.
 *
 * <pre>{@code
 * PdfDocument document = FinancialStatement.builder(true)
 *         .letterhead("مؤسسة النور")
 *         .title("قائمة الدخل").subtitle("من 2026-01-01 إلى 2026-11-30")
 *         .columns("البيان", "هذه الفترة", "الفترة السابقة")
 *         .heading("الإيرادات")
 *         .row("المبيعات", "120,000.00", "98,000.00")
 *         .row("مردودات المبيعات", "-2,000.00", "-1,500.00")
 *         .subtotal("صافي المبيعات", "118,000.00", "96,500.00")
 *         .heading("المصروفات")
 *         .row("الإيجار", "12,000.00", "12,000.00")
 *         .subtotal("إجمالي المصروفات", "12,000.00", "12,000.00")
 *         .result("صافي الربح", "106,000.00", "84,500.00")
 *         .build().toPdf(Paper.A4);
 * }</pre>
 *
 * <ul>
 *   <li>{@link Builder#heading}: the name of a section, in bold across the page, kept with the line after it.</li>
 *   <li>{@link Builder#row}: a plain line.</li>
 *   <li>{@link Builder#subtotal}: the total of the lines above it, on a band, never alone at the top of a page.</li>
 *   <li>{@link Builder#result}: the figure the reader looks for, with a thick line above it and a double line
 *       below it, as in a ledger.</li>
 * </ul>
 *
 * <p>Negative amounts are drawn in red. A line whose number of amounts is not the number of amount columns is
 * refused when it is added, with its label in the message: a missing amount would shift every later figure one
 * column.</p>
 */
public final class FinancialStatement {

    private enum Kind { HEADING, ROW, SUBTOTAL, RESULT }

    private record Line(Kind kind, String label, String[] amounts) {
    }

    private final boolean rightToLeft;
    private final String letterheadName;
    private final List<String> letterheadLines;
    private final String title;
    private final String subtitle;
    private final String[] headings;
    private final List<Line> lines;

    private FinancialStatement(Builder builder) {
        this.rightToLeft = builder.rightToLeft;
        this.letterheadName = builder.letterheadName;
        this.letterheadLines = List.copyOf(builder.letterheadLines);
        this.title = builder.title;
        this.subtitle = builder.subtitle;
        this.headings = builder.headings.clone();
        this.lines = List.copyOf(builder.lines);
    }

    /** @param rightToLeft an Arabic statement, or English */
    public static Builder builder(boolean rightToLeft) {
        return new Builder(rightToLeft);
    }

    /** The number of lines of every kind. */
    public int size() {
        return lines.size();
    }

    /** The statement on the paper: A4 or A5; on a thermal roll each line still takes one row. */
    public PdfDocument toPdf(Paper paper) {
        Objects.requireNonNull(paper, "paper");
        PdfDocument document = rightToLeft ? PdfDocument.rtl(paper) : PdfDocument.ltr(paper);
        if (!letterheadName.isBlank() || !letterheadLines.isEmpty()) {
            document.letterhead(letterheadName, letterheadLines.toArray(String[]::new));
        }
        document.style(PdfStyle.forPaper(paper).withGrid(false));
        if (!title.isBlank()) {
            document.title(title);
        }
        if (!subtitle.isBlank()) {
            document.subtitle(subtitle);
        }
        PdfTable table = PdfTable.create().column(headings[0], 4f);
        for (int i = 1; i < headings.length; i++) {
            table.column(headings[i], 1.6f, Align.END);
        }
        if (allBlank(headings)) {
            table.withoutHeader();
        }
        Set<Integer> bold = new HashSet<>();
        int index = 0;
        for (Line line : lines) {
            String[] cells = new String[headings.length];
            cells[0] = line.label();
            System.arraycopy(line.amounts(), 0, cells, 1, line.amounts().length);
            switch (line.kind()) {
                case HEADING -> {
                    // عنوان القسم مع أول سطر فيه: ما يفضلش لوحده في آخر الصفحة.
                    table.rowAcross(line.label(), true);
                    bold.add(index);
                }
                case ROW -> table.row(cells);
                // أول الجدول مفيهوش صف قبله يتحرك معاه.
                case SUBTOTAL -> {
                    if (index == 0) {
                        table.totals(cells);
                    } else {
                        table.subtotal(cells);
                    }
                }
                case RESULT -> table.grandTotal(cells);
            }
            index++;
        }
        table.cellStyle((row, column, text) -> {
            CellStyle style = bold.contains(row) ? CellStyle.bold() : CellStyle.PLAIN;
            return column > 0 && PdfTable.negative(text) ? style.andColor(CellStyle.RED) : style;
        });
        document.table(table);
        return document;
    }

    private static boolean allBlank(String[] values) {
        for (String value : values) {
            if (!value.isBlank()) {
                return false;
            }
        }
        return true;
    }

    public static final class Builder {
        private final boolean rightToLeft;
        private String letterheadName = "";
        private final List<String> letterheadLines = new ArrayList<>();
        private String title = "";
        private String subtitle = "";
        /** The label column's heading, then one heading per amount column. */
        private String[] headings = {"", ""};
        private final List<Line> lines = new ArrayList<>();

        private Builder(boolean rightToLeft) {
            this.rightToLeft = rightToLeft;
        }

        public Builder letterhead(String name, String... lines) {
            this.letterheadName = name == null ? "" : name;
            this.letterheadLines.clear();
            if (lines != null) {
                for (String line : lines) {
                    if (line != null && !line.isBlank()) {
                        letterheadLines.add(line);
                    }
                }
            }
            return this;
        }

        public Builder title(String value) {
            this.title = value == null ? "" : value;
            return this;
        }

        /** The line under the title: the period, the branch. */
        public Builder subtitle(String value) {
            this.subtitle = value == null ? "" : value;
            return this;
        }

        /**
         * The columns: the heading of the labels, then one to three amount columns («هذه الفترة», «الفترة
         * السابقة», «الفرق»). Without this call the statement has one amount column and no header row. Name them
         * before the first line.
         *
         * @throws IllegalArgumentException if there are no amount columns or more than three
         * @throws IllegalStateException    if a line was already added
         */
        public Builder columns(String labels, String... amounts) {
            Objects.requireNonNull(amounts, "amounts");
            if (!lines.isEmpty()) {
                throw new IllegalStateException("Name the columns before the first line.");
            }
            if (amounts.length < 1 || amounts.length > 3) {
                throw new IllegalArgumentException("A statement has one to three amount columns: " + amounts.length);
            }
            String[] all = new String[amounts.length + 1];
            all[0] = labels == null ? "" : labels;
            for (int i = 0; i < amounts.length; i++) {
                all[i + 1] = amounts[i] == null ? "" : amounts[i];
            }
            this.headings = all;
            return this;
        }

        /** The name of a section: «الإيرادات», "Expenses". */
        public Builder heading(String label) {
            lines.add(new Line(Kind.HEADING, Objects.requireNonNull(label, "label"), new String[0]));
            return this;
        }

        /** A plain line: a label and one amount per amount column. */
        public Builder row(String label, String... amounts) {
            return add(Kind.ROW, label, amounts);
        }

        /** The total of the lines above it. */
        public Builder subtotal(String label, String... amounts) {
            return add(Kind.SUBTOTAL, label, amounts);
        }

        /** The result the statement is read for: the net profit, the closing cash. */
        public Builder result(String label, String... amounts) {
            return add(Kind.RESULT, label, amounts);
        }

        private Builder add(Kind kind, String label, String[] amounts) {
            Objects.requireNonNull(label, "label");
            int expected = headings.length - 1;
            if (amounts == null || amounts.length != expected) {
                throw new IllegalArgumentException("The line \"" + label + "\" has "
                        + (amounts == null ? 0 : amounts.length) + " amount(s), and the statement has " + expected
                        + " amount column(s).");
            }
            String[] kept = new String[amounts.length];
            for (int i = 0; i < amounts.length; i++) {
                kept[i] = amounts[i] == null ? "" : amounts[i];
            }
            lines.add(new Line(kind, label, kept));
            return this;
        }

        public FinancialStatement build() {
            return new FinancialStatement(this);
        }
    }
}
