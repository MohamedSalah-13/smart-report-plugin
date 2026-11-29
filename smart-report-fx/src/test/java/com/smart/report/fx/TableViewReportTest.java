package com.smart.report.fx;

import com.smart.report.Alignment;
import com.smart.report.ColumnDefinition;
import com.smart.report.ReportRequest;
import com.smart.report.ReportService;
import com.smart.report.ReportType;
import javafx.application.Platform;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.scene.control.Button;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** جدول شاشة حقيقي كتقرير عام: الأعمدة الظاهرة بترتيبها، والنص زي الشاشة، والأرقام أرقام. */
class TableViewReportTest {

    private static boolean toolkit;

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> { });
            toolkit = true;
        } catch (IllegalStateException alreadyStarted) {
            toolkit = true;
        } catch (UnsupportedOperationException | Error noDisplay) {
            toolkit = false;
        }
        if (toolkit) {
            Platform.setImplicitExit(false);
        }
    }

    private static <T> T onFx(Callable<T> work) throws Exception {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(work.call());
            } catch (Throwable failure) {
                result.completeExceptionally(failure);
            }
        });
        return result.get(15, TimeUnit.SECONDS);
    }

    record Customer(int code, String name, LocalDate since, BigDecimal balance, BigDecimal limit) {}

    private static final List<Customer> CUSTOMERS = List.of(
            new Customer(7, "Mona", LocalDate.of(2026, 3, 9), new BigDecimal("2905.00"), new BigDecimal("5000")),
            new Customer(3, "Ahmed", LocalDate.of(2025, 12, 1), new BigDecimal("-120.50"), new BigDecimal("1000")),
            new Customer(9, "Zed (closed)", LocalDate.of(2024, 1, 1), new BigDecimal("0"), new BigDecimal("0")));

    /** الجدول وأعمدته، عشان الاختبار يسمّي العمود اللي عايزه. */
    private record Screen(TableView<Customer> table, TableColumn<Customer, Integer> code,
                          TableColumn<Customer, String> name, TableColumn<Customer, LocalDate> since,
                          TableColumn<Customer, BigDecimal> balance, TableColumn<Customer, BigDecimal> limit,
                          TableColumn<Customer, String> actions, TableColumn<Customer, String> hidden) {
    }

    private static Screen screen() {
        TableColumn<Customer, Integer> code = new TableColumn<>("Code");
        code.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().code()));
        TableColumn<Customer, String> name = new TableColumn<>("Name");
        name.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().name()));
        TableColumn<Customer, LocalDate> since = new TableColumn<>("Since");
        since.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().since()));
        // الشاشة بتعرض التاريخ بشكلها هي.
        since.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            }
        });
        TableColumn<Customer, BigDecimal> balance = new TableColumn<>("Balance");
        balance.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().balance()));
        balance.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format(java.util.Locale.ROOT, "%,.2f", item));
            }
        });
        TableColumn<Customer, BigDecimal> limit = new TableColumn<>("Limit");
        limit.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>(cell.getValue().limit()));
        // عمود أزرار بلا عنوان.
        TableColumn<Customer, String> actions = new TableColumn<>("");
        actions.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>("x"));
        actions.setCellFactory(column -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : new Button("Edit"));
            }
        });
        TableColumn<Customer, String> hidden = new TableColumn<>("Internal note");
        hidden.setCellValueFactory(cell -> new ReadOnlyObjectWrapper<>("secret"));
        hidden.setVisible(false);

        TableView<Customer> table = new TableView<>();
        // المستخدم سحب «الاسم» قبل «الكود».
        table.getColumns().addAll(List.of(name, code, since, balance, limit, actions, hidden));
        name.setPrefWidth(300);
        code.setPrefWidth(20);
        table.setItems(FXCollections.observableArrayList(CUSTOMERS));
        return new Screen(table, code, name, since, balance, limit, actions, hidden);
    }

    private static String text(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFTextStripper().getText(document);
        }
    }

    @Test
    void theVisibleColumnsInScreenOrderWithTheTextTheScreenShows() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        ReportRequest<Map<String, Object>> request = onFx(() -> {
            Screen screen = screen();
            return TableViewReport.of(screen.table()).title("Customers")
                    .number(screen.balance(), "#,##0.00").total(screen.balance()).totalsLabel("Total")
                    .request();
        });
        List<ColumnDefinition> columns = request.columns();
        assertEquals(List.of("Name", "Code", "Since", "Balance", "Limit"),
                columns.stream().map(ColumnDefinition::header).toList(), "بلا عمود الأزرار ولا المخفي");
        assertEquals("Customers", request.title());
        assertEquals("Total", request.totalsLabel());

        ColumnDefinition balance = columns.get(3);
        assertEquals("#,##0.00", balance.format());
        assertEquals(Alignment.END, balance.align());
        assertTrue(balance.total());
        assertFalse(columns.get(4).total(), "حد الائتمان رقم، وما اتسمّاش للإجمالي");
        assertFalse(columns.get(1).total());
        assertTrue(columns.get(0).weight() > columns.get(1).weight(), "العرض بنسبة الشاشة");
        assertEquals((float) TableViewReport.NARROWEST, columns.get(1).weight(), "عمود ضيق جدًا له حد أدنى");

        Map<String, Object> first = request.data().getFirst();
        assertEquals("Mona", first.get("c0"));
        assertEquals("7", first.get("c1"));
        assertEquals("09/03/2026", first.get("c2"), "التاريخ بشكل الشاشة، مش toString");
        assertInstanceOf(BigDecimal.class, first.get("c3"), "عمود الأرقام بيفضل رقم");
        assertEquals("5000", first.get("c4"), "رقم ما اتسمّاش: نصه");
        assertEquals(3, request.data().size());
    }

    /** نفس الطلب PDF وExcel: الرقم بنفس الشكل على الورق، ورقم حقيقي بتنسيقه في Excel، والإجمالي للعمود المسمّى بس. */
    @Test
    void oneRequestGivesAPdfAndAnExcelSheet() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        ReportRequest<Map<String, Object>> request = onFx(() -> {
            Screen screen = screen();
            return TableViewReport.of(screen.table()).title("Customers").exclude(screen.limit())
                    .number(screen.balance(), "#,##0.00").total(screen.balance()).totalsLabel("Total")
                    .request();
        });
        String pdf = text(ReportService.generate(ReportType.PDF, request));
        for (String shown : new String[]{"Customers", "Mona", "09/03/2026", "2,905.00", "-120.50", "Total", "2,784.50"}) {
            assertTrue(pdf.contains(shown), shown + " in:\n" + pdf);
        }
        assertFalse(pdf.contains("Limit") || pdf.contains("5000") || pdf.contains("secret") || pdf.contains("Edit"));

        try (XSSFWorkbook workbook = new XSSFWorkbook(new ByteArrayInputStream(
                ReportService.generate(ReportType.EXCEL, request)))) {
            Sheet sheet = workbook.getSheetAt(0);
            int header = -1;
            for (int r = 0; r <= sheet.getLastRowNum() && header < 0; r++) {
                if (sheet.getRow(r) != null && sheet.getRow(r).getCell(0) != null
                        && "Name".equals(sheet.getRow(r).getCell(0).toString())) {
                    header = r;
                }
            }
            assertTrue(header >= 0, "the header row");
            assertEquals("Balance", sheet.getRow(header).getCell(3).getStringCellValue());
            Cell mona = sheet.getRow(header + 1).getCell(3);
            assertEquals(CellType.NUMERIC, mona.getCellType());
            assertEquals(2905.0, mona.getNumericCellValue());
            assertEquals("#,##0.00", mona.getCellStyle().getDataFormatString());
            assertEquals("09/03/2026", sheet.getRow(header + 1).getCell(2).getStringCellValue());
            assertEquals(CellType.STRING, sheet.getRow(header + 1).getCell(1).getCellType(), "الكود نص، مش مبلغ");
        }
    }

    /** الصفوف زي ما الشاشة مرتباها ومفلتراها. */
    @Test
    void theRowsAreTheOnesTheScreenShows() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        ReportRequest<Map<String, Object>> request = onFx(() -> {
            Screen screen = screen();
            FilteredList<Customer> open = new FilteredList<>(FXCollections.observableArrayList(CUSTOMERS),
                    customer -> !customer.name().contains("closed"));
            SortedList<Customer> sorted = new SortedList<>(open, Comparator.comparing(Customer::name));
            screen.table().setItems(sorted);
            return TableViewReport.of(screen.table()).request();
        });
        assertEquals(List.of("Ahmed", "Mona"), request.data().stream().map(row -> row.get("c0")).toList());
    }

    /** خلية بتقرا باقي الصف من getTableRow().getItem()، زي ما كتير من الشاشات بتعمل: بتلاقي صفها. */
    @Test
    void aCellThatReadsItsRowFindsIt() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        ReportRequest<Map<String, Object>> request = onFx(() -> {
            Screen screen = screen();
            screen.name().setCellFactory(column -> new TableCell<>() {
                @Override
                protected void updateItem(String item, boolean empty) {
                    super.updateItem(item, empty);
                    Customer customer = getTableRow() == null ? null : getTableRow().getItem();
                    setText(empty || customer == null ? null : item + " #" + customer.code());
                }
            });
            return TableViewReport.of(screen.table()).request();
        });
        assertEquals(List.of("Mona #7", "Ahmed #3", "Zed (closed) #9"),
                request.data().stream().map(row -> row.get("c0")).toList());
    }

    @Test
    void mistakesAreRefused() throws Exception {
        assumeTrue(toolkit, "no JavaFX display");
        ExecutionException notANumber = assertThrows(ExecutionException.class, () -> onFx(() -> {
            Screen screen = screen();
            return TableViewReport.of(screen.table()).total(screen.limit()).request();
        }));
        assertInstanceOf(IllegalStateException.class, notANumber.getCause());
        assertTrue(notANumber.getCause().getMessage().contains("Limit"), notANumber.getCause().getMessage());

        ExecutionException nothing = assertThrows(ExecutionException.class, () -> onFx(() -> {
            Screen screen = screen();
            return TableViewReport.of(screen.table())
                    .exclude(screen.name(), screen.code(), screen.since(), screen.balance(), screen.limit()).request();
        }));
        assertInstanceOf(IllegalStateException.class, nothing.getCause());
    }
}
