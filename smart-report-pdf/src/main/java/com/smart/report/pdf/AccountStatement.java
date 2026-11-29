package com.smart.report.pdf;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An account statement ready to draw ({@link #toPdf}): the statement header, key figures (opening balance, total
 * debit and total credit), the transactions with the balance after each one, and the closing balance. All values
 * are text formatted in the program's language; a negative balance is printed in red.
 *
 * <pre>{@code
 * AccountStatement statement = AccountStatement.builder(true)
 *         .letterhead("مؤسسة النور").title("كشف حساب عميل")
 *         .field("العميل", "أحمد علي").field("الفترة", "2026-11-01 : 2026-11-30")
 *         .figure("رصيد أول المدة", "1,000.00").figure("إجمالى المدين", "2,500.00")
 *         .line("2026-11-02", "فاتورة 1751", "2,500.00", "", "3,500.00")
 *         .line("2026-11-10", "سند قبض 88", "", "4,000.00", "-500.00")
 *         .closing("الرصيد الختامى", "-500.00")
 *         .build();
 * PdfDocument document = statement.toPdf(Paper.A4);
 * }</pre>
 */
public final class AccountStatement {

    private final boolean rightToLeft;
    private final String letterheadName;
    private final List<String> letterheadLines;
    private final String title;
    private final List<String[]> fields;
    private final List<String[]> figures;
    private final List<Line> lines;
    private final String[] closing;
    private final String[] headers;
    private final String[] opening;
    private final List<String> extraHeaders;

    /** حركة: خاناتها الخمسة، وقيم الأعمدة الإضافية، وأصناف مستندها لو الكشف بالأصناف. */
    private record Line(String[] cells, List<String> extras, List<String> details) {
    }

    private AccountStatement(Builder builder) {
        this.rightToLeft = builder.rightToLeft;
        this.letterheadName = builder.letterheadName;
        this.letterheadLines = List.copyOf(builder.letterheadLines);
        this.title = builder.title;
        this.fields = List.copyOf(builder.fields);
        this.figures = List.copyOf(builder.figures);
        List<Line> kept = new ArrayList<>(builder.lines.size());
        for (Line line : builder.lines) {
            kept.add(new Line(line.cells(), List.copyOf(line.extras()), List.copyOf(line.details())));
        }
        this.lines = List.copyOf(kept);
        this.opening = builder.opening;
        this.extraHeaders = List.copyOf(builder.extraHeaders);
        this.closing = builder.closing;
        this.headers = builder.headers.clone();
    }

    /** لون أصناف المستند تحت حركته: أهدى من الحركات، وبيتقري على الأبيض. */
    private static final int DETAIL_COLOR = 0x5F6B76;

    private static String[] blanks(int count) {
        String[] cells = new String[count];
        java.util.Arrays.fill(cells, "");
        return cells;
    }

    public static Builder builder(boolean rightToLeft) {
        return new Builder(rightToLeft);
    }

    /** The number of transactions. */
    public int size() {
        return lines.size();
    }

    /**
     * The statement on the paper. On A4 / A5 it is a table of five columns, and the extra ones if named. On a
     * thermal roll each transaction takes two lines (the date and description, with debit, credit and balance
     * under them) so it fits the width.
     */
    public PdfDocument toPdf(Paper paper) {
        Objects.requireNonNull(paper, "paper");
        PdfDocument document = rightToLeft ? PdfDocument.rtl(paper) : PdfDocument.ltr(paper);
        if (!letterheadName.isBlank() || !letterheadLines.isEmpty()) {
            document.letterhead(letterheadName, letterheadLines.toArray(String[]::new));
        }
        document.style(PdfStyle.forPaper(paper).withGrid(!paper.roll()));
        if (!title.isBlank()) {
            document.title(title);
        }
        for (String[] field : fields) {
            document.field(field[0], field[1]);
        }
        for (String[] figure : figures) {
            document.field(figure[0], figure[1]);
        }
        PdfTable table = PdfTable.create();
        // صفوف لها شكلها: رصيد أول المدة عريض، وأصناف المستند بلون أهدى.
        java.util.Set<Integer> bold = new java.util.HashSet<>();
        java.util.Set<Integer> muted = new java.util.HashSet<>();
        int balanceColumn;
        int rows = 0;
        if (paper.roll()) {
            balanceColumn = 2;
            table.column(headers[2], 1f, Align.END).column(headers[3], 1f, Align.END)
                    .column(headers[4], 1.2f, Align.END);
            if (opening != null) {
                table.rowAcross(opening[0], true);
                table.row("", "", opening[1]);
                bold.add(rows);
                bold.add(rows + 1);
                rows += 2;
            }
            for (Line line : lines) {
                String[] cells = line.cells();
                StringBuilder head = new StringBuilder((cells[0] + "  " + cells[1]).strip());
                for (int i = 0; i < extraHeaders.size(); i++) {
                    if (!line.extras().get(i).isBlank()) {
                        head.append("  ").append(extraHeaders.get(i)).append(": ").append(line.extras().get(i));
                    }
                }
                table.rowAcross(head.toString(), true);
                // زي الصفحة: الحركة ما تفضلش في آخر صفحة لفة طويلة وأصنافها في اللي بعدها.
                if (line.details().isEmpty()) {
                    table.row(cells[2], cells[3], cells[4]);
                } else {
                    table.rowJoinedToNext(cells[2], cells[3], cells[4]);
                }
                rows += 2;
                for (String detail : line.details()) {
                    table.rowAcross(detail, false);
                    muted.add(rows++);
                }
            }
        } else {
            balanceColumn = 4;
            table.column(headers[0], 1.4f).column(headers[1], 3f).column(headers[2], 1.3f, Align.END)
                    .column(headers[3], 1.3f, Align.END).column(headers[4], 1.4f, Align.END);
            for (String extra : extraHeaders) {
                table.column(extra, 1.3f, Align.END);
            }
            int width = 5 + extraHeaders.size();
            if (opening != null) {
                String[] cells = blanks(width);
                cells[1] = opening[0];
                cells[4] = opening[1];
                table.row(cells);
                bold.add(rows++);
            }
            for (Line line : lines) {
                String[] cells = blanks(width);
                System.arraycopy(line.cells(), 0, cells, 0, 5);
                for (int i = 0; i < extraHeaders.size(); i++) {
                    cells[5 + i] = line.extras().get(i);
                }
                // الحركة ما تفضلش لوحدها في آخر الصفحة وأصنافها في اللي بعدها.
                if (line.details().isEmpty()) {
                    table.row(cells);
                } else {
                    table.rowJoinedToNext(cells);
                }
                rows++;
                for (String detail : line.details()) {
                    // بعرض الجدول كله: في خانة البيان الضيقة السطر بيلتف والإجمالي بينزل لوحده.
                    table.rowAcross(detail, false);
                    muted.add(rows++);
                }
            }
        }
        int balance = balanceColumn;
        table.cellStyle((row, column, text) -> {
            if (muted.contains(row)) {
                return CellStyle.color(DETAIL_COLOR);
            }
            CellStyle style = bold.contains(row) ? CellStyle.bold() : CellStyle.PLAIN;
            return column == balance && PdfTable.negative(text) ? style.andColor(CellStyle.RED) : style;
        });
        document.table(table);
        if (closing != null) {
            // الرصيد الختامي السالب بالأحمر زي الأرصدة اللي في الجدول.
            document.summaryTotalNegativeInRed(closing[0], closing[1]);
        }
        return document;
    }

    public static final class Builder {
        private final boolean rightToLeft;
        private String letterheadName = "";
        private final List<String> letterheadLines = new ArrayList<>();
        private String title = "";
        private final List<String[]> fields = new ArrayList<>();
        private final List<String[]> figures = new ArrayList<>();
        private final List<Line> lines = new ArrayList<>();
        private String[] closing;
        private String[] opening;
        private final List<String> extraHeaders = new ArrayList<>();
        private final String[] headers;

        private Builder(boolean rightToLeft) {
            this.rightToLeft = rightToLeft;
            this.headers = rightToLeft
                    ? new String[]{"التاريخ", "البيان", "مدين", "دائن", "الرصيد"}
                    : new String[]{"Date", "Description", "Debit", "Credit", "Balance"};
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

        /** The statement header: the customer, the account number, the period. */
        public Builder field(String label, String value) {
            fields.add(new String[]{Objects.requireNonNull(label, "label"), value == null ? "" : value});
            return this;
        }

        /** A key figure above the transactions: the opening balance, the total debit, the total credit. */
        public Builder figure(String label, String value) {
            figures.add(new String[]{Objects.requireNonNull(label, "label"), value == null ? "" : value});
            return this;
        }

        /**
         * A transaction: the date, the description, the debit, the credit (one of them is usually empty), and the
         * balance after it.
         */
        public Builder line(String date, String description, String debit, String credit, String balance) {
            List<String> extras = new ArrayList<>();
            for (int i = 0; i < extraHeaders.size(); i++) {
                extras.add("");
            }
            lines.add(new Line(new String[]{blank(date), blank(description), blank(debit), blank(credit),
                    blank(balance)}, extras, new ArrayList<>()));
            return this;
        }

        /**
         * The balance brought forward, as the first row of the table, in bold: «رصيد أول المدة» and its amount in
         * the balance column. (A {@link #figure} shows it above the table instead.)
         */
        public Builder opening(String label, String balance) {
            this.opening = new String[]{Objects.requireNonNull(label, "label"), blank(balance)};
            return this;
        }

        /**
         * Up to two more amount columns after the balance, with their headings: the value in the books' currency
         * for a party in a foreign currency, or a discount. Name them before the first {@link #line}; each line
         * takes its values with {@link #extras}. On a roll they are written beside the description.
         *
         * @throws IllegalArgumentException for more than two columns or a blank heading
         * @throws IllegalStateException    if a line was already added
         */
        public Builder extraColumns(String... headings) {
            Objects.requireNonNull(headings, "headings");
            if (!lines.isEmpty()) {
                throw new IllegalStateException("Name the extra columns before the first line.");
            }
            if (headings.length > 2) {
                throw new IllegalArgumentException("A statement takes at most two extra columns: " + headings.length);
            }
            extraHeaders.clear();
            for (String heading : headings) {
                if (heading == null || heading.isBlank()) {
                    throw new IllegalArgumentException("An extra column needs a heading.");
                }
                extraHeaders.add(heading);
            }
            return this;
        }

        /**
         * The values of the {@link #extraColumns} for the line just added, in the order of the columns.
         *
         * @throws IllegalStateException    if there is no line yet
         * @throws IllegalArgumentException if the number of values is not the number of extra columns
         */
        public Builder extras(String... values) {
            Line last = last("extras");
            if (values == null || values.length != extraHeaders.size()) {
                throw new IllegalArgumentException("This statement has " + extraHeaders.size()
                        + " extra column(s), not " + (values == null ? 0 : values.length) + ".");
            }
            for (int i = 0; i < values.length; i++) {
                last.extras().set(i, blank(values[i]));
            }
            return this;
        }

        /**
         * A statement "with items": one item of the document of the line just added, written under it in a softer
         * colour as {@code item  quantity × price = total}. Call it once per item. A line never stays at the foot
         * of a page with its items on the next. Blank parts are left out.
         *
         * @throws IllegalStateException if there is no line yet
         */
        public Builder detail(String item, String quantity, String price, String total) {
            StringBuilder text = new StringBuilder("- ").append(blank(item).strip());
            String amount = blank(quantity).isBlank() || blank(price).isBlank()
                    ? (blank(quantity) + blank(price)).strip()
                    : quantity.strip() + " × " + price.strip();
            if (!amount.isEmpty()) {
                text.append("  ").append(amount);
            }
            if (!blank(total).isBlank()) {
                text.append(" = ").append(total.strip());
            }
            last("detail").details().add(text.toString());
            return this;
        }

        private Line last(String call) {
            if (lines.isEmpty()) {
                throw new IllegalStateException(call + "(...) belongs to a line: add the line first.");
            }
            return lines.getLast();
        }

        public Builder closing(String label, String value) {
            this.closing = new String[]{Objects.requireNonNull(label, "label"), blank(value)};
            return this;
        }

        public Builder headers(String date, String description, String debit, String credit, String balance) {
            headers[0] = Objects.requireNonNull(date);
            headers[1] = Objects.requireNonNull(description);
            headers[2] = Objects.requireNonNull(debit);
            headers[3] = Objects.requireNonNull(credit);
            headers[4] = Objects.requireNonNull(balance);
            return this;
        }

        private static String blank(String value) {
            return value == null ? "" : value;
        }

        public AccountStatement build() {
            return new AccountStatement(this);
        }
    }
}
