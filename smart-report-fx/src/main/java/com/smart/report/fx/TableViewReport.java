package com.smart.report.fx;

import com.smart.report.Alignment;
import com.smart.report.ColumnDefinition;
import com.smart.report.ReportRequest;
import javafx.beans.value.ObservableValue;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * "Print what this table shows": a {@link TableView} as a generic report, for a PDF and an Excel sheet from the
 * same call. The report has the table's visible columns in the order on the screen, their headings, widths in
 * the same proportions, and its rows as the screen sorts and filters them.
 *
 * <pre>{@code
 * ReportRequest<Map<String, Object>> request = TableViewReport.of(customersTable)
 *         .title("أرصدة العملاء")
 *         .exclude(actionsColumn)                      // buttons, checkboxes
 *         .number(balanceColumn, "#,##0.00")           // a real number: right-aligned, numeric in Excel
 *         .total(balanceColumn).totalsLabel("الإجمالى")
 *         .request();                                  // on the JavaFX thread; plain data afterwards
 *
 * byte[] pdf = ReportService.generate(ReportType.PDF, request);
 * byte[] sheet = ReportService.generate(ReportType.EXCEL, request);
 * }</pre>
 *
 * <p><b>The paper follows the screen.</b> The text of a cell is what its cell factory shows, so a date or a status
 * the screen formats prints the same way. A column named with {@link #number} keeps its value as a number instead
 * and is written with the pattern given, the same in the PDF and as the cell format in Excel, where it stays a
 * number that sums and sorts.</p>
 *
 * <p><b>Nothing is totalled unless named</b> with {@link #total}: a table also has number columns that must not
 * be summed, such as a code or a credit limit. A column without a heading (a column of buttons) is left out by
 * itself.</p>
 *
 * <p>{@link #request()} reads the table and must be called on the JavaFX thread; what it returns holds no JavaFX
 * object, so the document can be built on a background thread.</p>
 *
 * @param <S> the type of the table's rows
 */
public final class TableViewReport<S> {

    /** The narrowest a column counts as, in pixels: a column dragged almost shut still gets a readable share. */
    static final double NARROWEST = 40;

    private final TableView<S> table;
    private final Set<TableColumn<S, ?>> excluded = new HashSet<>();
    private final Map<TableColumn<S, ?>, String> numbers = new HashMap<>();
    private final Set<TableColumn<S, ?>> totalled = new HashSet<>();
    private String title = "";
    private String totalsLabel;
    private final Map<String, Object> parameters = new LinkedHashMap<>();

    private TableViewReport(TableView<S> table) {
        this.table = Objects.requireNonNull(table, "table");
    }

    public static <S> TableViewReport<S> of(TableView<S> table) {
        return new TableViewReport<>(table);
    }

    /** The report title. */
    public TableViewReport<S> title(String value) {
        this.title = value == null ? "" : value;
        return this;
    }

    /** Columns that are on the screen but not for paper: buttons, checkboxes, a row menu. */
    @SafeVarargs
    public final TableViewReport<S> exclude(TableColumn<S, ?>... columns) {
        excluded.addAll(List.of(columns));
        return this;
    }

    /**
     * A column of numbers: its values are kept as numbers and written with {@code pattern}
     * ({@link java.text.DecimalFormat}, such as {@code "#,##0.00"}), at the end side of the cell. A value that is
     * not a {@link Number} is written as the screen shows it.
     */
    public TableViewReport<S> number(TableColumn<S, ?> column, String pattern) {
        numbers.put(Objects.requireNonNull(column, "column"), Objects.requireNonNull(pattern, "pattern"));
        return this;
    }

    /**
     * The columns the report totals. Each must be a {@link #number} column, named before or after this call.
     *
     * @see #totalsLabel
     */
    @SafeVarargs
    public final TableViewReport<S> total(TableColumn<S, ?>... columns) {
        totalled.addAll(List.of(columns));
        return this;
    }

    /** The label of the totals row: «الإجمالى», "Total". */
    public TableViewReport<S> totalsLabel(String label) {
        this.totalsLabel = label;
        return this;
    }

    /** A parameter passed on to the report, such as {@code PdfReportProvider.PAPER}. */
    public TableViewReport<S> parameter(String key, Object value) {
        parameters.put(Objects.requireNonNull(key, "key"), value);
        return this;
    }

    /**
     * The table as it is now, as a report request. Call on the JavaFX thread.
     *
     * @throws IllegalStateException if a column named in {@link #total} is not a {@link #number} column, or no
     *                               column is left to print
     */
    public ReportRequest<Map<String, Object>> request() {
        for (TableColumn<S, ?> column : totalled) {
            if (!numbers.containsKey(column)) {
                throw new IllegalStateException("The column \"" + column.getText() + "\" is totalled but is not a"
                        + " number column: name it with number(column, pattern) too.");
            }
        }
        List<TableColumn<S, ?>> printed = new ArrayList<>();
        for (TableColumn<S, ?> column : table.getVisibleLeafColumns()) {
            String heading = column.getText();
            if (!excluded.contains(column) && heading != null && !heading.isBlank()) {
                printed.add(column);
            }
        }
        if (printed.isEmpty()) {
            throw new IllegalStateException("The table has no visible column with a heading to print.");
        }

        ReportRequest.Builder<Map<String, Object>> request = ReportRequest.<Map<String, Object>>builder()
                .title(title).parameters(parameters);
        List<Reader<S>> readers = new ArrayList<>();
        // صف واحد للخلايا كلها: خلية بتقرا باقي الصف (getTableRow().getItem()) تلاقيه زي ما على الشاشة.
        TableRow<S> tableRow = new TableRow<>();
        tableRow.updateTableView(table);
        for (int i = 0; i < printed.size(); i++) {
            TableColumn<S, ?> column = printed.get(i);
            String field = "c" + i;
            String pattern = numbers.get(column);
            ColumnDefinition definition = ColumnDefinition.of(field, column.getText())
                    .withWeight((float) Math.max(NARROWEST, column.getWidth()));
            if (pattern != null) {
                definition = definition.withFormat(pattern).withAlign(Alignment.END);
                if (totalled.contains(column)) {
                    definition = definition.withTotal();
                }
            }
            request.addColumn(definition);
            readers.add(new Reader<>(table, tableRow, column, field, pattern != null));
        }
        if (totalsLabel != null) {
            request.totalsLabel(totalsLabel);
        }

        List<Map<String, Object>> rows = new ArrayList<>(table.getItems().size());
        for (int index = 0; index < table.getItems().size(); index++) {
            Map<String, Object> row = new HashMap<>();
            tableRow.updateIndex(index);
            for (Reader<S> reader : readers) {
                row.put(reader.field, reader.read(index));
            }
            rows.add(row);
        }
        return request.data(rows).build();
    }

    /** Reads one column: the number itself for a number column, otherwise the text its cell shows. */
    private static final class Reader<S> {
        final String field;
        private final TableColumn<S, ?> column;
        private final boolean number;
        /** One cell of the column's own factory, moved from row to row; {@code null} if the factory gave none. */
        private final TableCell<S, ?> cell;

        Reader(TableView<S> table, TableRow<S> row, TableColumn<S, ?> column, String field, boolean number) {
            this.column = column;
            this.field = field;
            this.number = number;
            this.cell = cell(table, row, column);
        }

        private static <S, T> TableCell<S, T> cell(TableView<S> table, TableRow<S> row, TableColumn<S, T> column) {
            TableCell<S, T> made = column.getCellFactory() == null ? null : column.getCellFactory().call(column);
            if (made != null) {
                made.updateTableColumn(column);
                made.updateTableView(table);
                made.updateTableRow(row);
            }
            return made;
        }

        Object read(int index) {
            ObservableValue<?> observable = column.getCellObservableValue(index);
            Object value = observable == null ? null : observable.getValue();
            if (number && value instanceof Number) {
                return value;
            }
            if (cell != null) {
                // الخلية نفسها اللي الشاشة بترسمها: نصها هو اللي بيتطبع.
                cell.updateIndex(index);
                String shown = cell.getText();
                if (shown != null && !(shown.isEmpty() && cell.getGraphic() != null)) {
                    return shown;
                }
            }
            return value == null ? "" : value.toString();
        }
    }
}
