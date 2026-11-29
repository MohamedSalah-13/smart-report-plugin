package com.smart.report.pdf;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * What a cashier prints at the end of a shift (an X or a Z report): who and when, then sections of label and
 * value lines with their totals (received, paid out, the cash count), notes, and signature lines. Made for an 80
 * or 58 mm roll; it prints on a page as well. The program supplies every text and every figure already formatted;
 * the document computes nothing.
 *
 * <pre>{@code
 * ShiftReport.builder(true)
 *         .letterhead("مؤسسة النور")
 *         .title("تقرير وردية Z").field("رقم الوردية", "214").field("الكاشير", "منى")
 *         .field("من", "2026-11-29 09:00").field("إلى", "2026-11-29 17:00")
 *         .section("المقبوضات")
 *         .line("مبيعات نقدية", "4,250.00").line("إيداعات", "500.00").total("إجمالي المقبوضات", "4,750.00")
 *         .section("النقدية")
 *         .line("رصيد أول الوردية", "1,000.00").line("المتوقع", "5,100.00").line("المعدود", "5,080.00")
 *         .total("الفرق", "-20.00")
 *         .signatures("الكاشير", "المدير")
 *         .build().toPdf(Paper.ROLL_80);
 * }</pre>
 *
 * <p>A section heading stays with its first line, and a value is at the end side of its own line, never wrapped
 * away from its label: the two halves of a line are separate cells, so a date after an Arabic label keeps its
 * order. A negative value is drawn in red on a colour printer and stays a minus sign on a thermal one.</p>
 */
public final class ShiftReport {

    private enum Kind { SECTION, LINE, TOTAL }

    private record Row(Kind kind, String label, String value) {
    }

    private final boolean rightToLeft;
    private final String letterheadName;
    private final List<String> letterheadLines;
    private final String title;
    private final List<String[]> fields;
    private final List<Row> rows;
    private final String notes;
    private final List<String> signatures;

    private ShiftReport(Builder builder) {
        this.rightToLeft = builder.rightToLeft;
        this.letterheadName = builder.letterheadName;
        this.letterheadLines = List.copyOf(builder.letterheadLines);
        this.title = builder.title;
        this.fields = List.copyOf(builder.fields);
        this.rows = List.copyOf(builder.rows);
        this.notes = builder.notes;
        this.signatures = List.copyOf(builder.signatures);
    }

    /** @param rightToLeft an Arabic report, or English */
    public static Builder builder(boolean rightToLeft) {
        return new Builder(rightToLeft);
    }

    /** The report on the paper: an 80 or 58 mm roll, or a page. */
    public PdfDocument toPdf(Paper paper) {
        Objects.requireNonNull(paper, "paper");
        PdfDocument document = rightToLeft ? PdfDocument.rtl(paper) : PdfDocument.ltr(paper);
        if (!letterheadName.isBlank() || !letterheadLines.isEmpty()) {
            document.letterhead(letterheadName, letterheadLines.toArray(String[]::new));
        }
        document.style(PdfStyle.forPaper(paper).withGrid(false).withStripes(false));
        if (!title.isBlank()) {
            document.title(title);
        }
        if (!fields.isEmpty()) {
            // كل حقل في سطر: التسمية في أول السطر وقيمته في آخره، فالتاريخ بعد تسمية عربية يفضل بترتيبه.
            PdfTable head = PdfTable.create().withoutHeader().column("", 2f).column("", 3f, Align.END);
            for (String[] field : fields) {
                head.row(field[0], field[1]);
            }
            document.table(head);
        }
        if (!rows.isEmpty()) {
            PdfTable table = PdfTable.create().withoutHeader().column("", 3f).column("", 2f, Align.END);
            Set<Integer> bold = new HashSet<>();
            int index = 0;
            for (Row row : rows) {
                switch (row.kind()) {
                    case SECTION -> {
                        table.rowAcross(row.label(), true);
                        bold.add(index);
                    }
                    case LINE -> table.row(row.label(), row.value());
                    case TOTAL -> {
                        table.row(row.label(), row.value());
                        bold.add(index);
                    }
                }
                index++;
            }
            table.cellStyle((line, column, text) -> {
                CellStyle style = bold.contains(line) ? CellStyle.bold() : CellStyle.PLAIN;
                return column == 1 && PdfTable.negative(text) ? style.andColor(CellStyle.RED) : style;
            });
            document.table(table);
        }
        if (!notes.isBlank()) {
            document.text(notes);
        }
        if (!signatures.isEmpty()) {
            document.signatures(signatures.toArray(String[]::new));
        }
        return document;
    }

    public static final class Builder {
        private final boolean rightToLeft;
        private String letterheadName = "";
        private final List<String> letterheadLines = new ArrayList<>();
        private String title = "";
        private final List<String[]> fields = new ArrayList<>();
        private final List<Row> rows = new ArrayList<>();
        private String notes = "";
        private final List<String> signatures = new ArrayList<>();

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

        /** «تقرير وردية Z», "Shift report X". */
        public Builder title(String value) {
            this.title = value == null ? "" : value;
            return this;
        }

        /** A line of the head: the shift number, the cashier, the treasury, opened, closed. */
        public Builder field(String label, String value) {
            fields.add(new String[]{Objects.requireNonNull(label, "label"), value == null ? "" : value});
            return this;
        }

        /** The heading of a group of lines: «المقبوضات», "Cash". */
        public Builder section(String heading) {
            rows.add(new Row(Kind.SECTION, Objects.requireNonNull(heading, "heading"), ""));
            return this;
        }

        /** A line: a label and its figure. */
        public Builder line(String label, String value) {
            rows.add(new Row(Kind.LINE, Objects.requireNonNull(label, "label"), value == null ? "" : value));
            return this;
        }

        /** The total of the lines above it, or the figure of the section the reader looks for; in bold. */
        public Builder total(String label, String value) {
            rows.add(new Row(Kind.TOTAL, Objects.requireNonNull(label, "label"), value == null ? "" : value));
            return this;
        }

        /** The cashier's notes at the close, under the figures. */
        public Builder notes(String value) {
            this.notes = value == null ? "" : value;
            return this;
        }

        /** Signature lines at the end, usually on a Z report only: «الكاشير», «المدير». Blank labels are left out. */
        public Builder signatures(String... labels) {
            signatures.clear();
            if (labels != null) {
                for (String label : labels) {
                    if (label != null && !label.isBlank()) {
                        signatures.add(label);
                    }
                }
            }
            return this;
        }

        public ShiftReport build() {
            return new ShiftReport(this);
        }
    }
}
