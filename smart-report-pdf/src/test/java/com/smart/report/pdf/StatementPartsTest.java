package com.smart.report.pdf;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * أجزاء كشف الحساب: رأس بالعنوان وقصاده الفترة، وصناديق الأرقام، وصف بخلية بتغطي كذا عمود (الرصيد المرحّل
 * والرصيد الختامي)، وسطور كل فاتورة تحت صفها بأعمدة خاصة بيها. ده شكل الكشف اللي صاحب سنبلة اختاره، وكان
 * مرسوم بـiText لحد ما المكتبة اتعلمت الأجزاء دي.
 */
class StatementPartsTest {

    private static PdfTable statementTable() {
        return PdfTable.create()
                .column("Date", 12).column("Kind", 13).column("Ref", 10)
                .column("Debit", 13, Align.END).column("Credit", 13, Align.END).column("Balance", 14, Align.END)
                .column("Notes", 25)
                .detailColumn("Product", 4, Align.START).detailColumn("Quantity", 1, Align.END)
                .detailColumn("Amount", 1.4f, Align.END);
    }

    private static byte[] statement(PdfDocument document, PdfTable table) throws Exception {
        return document.table(table).toBytes();
    }

    // ===================== الصف اللي أول خلية فيه بتغطي كذا عمود =====================

    @Test
    void aSpanningCaptionRunsAcrossItsColumnsAndItsFigureStandsUnderItsColumn() throws Exception {
        PdfTable table = statementTable()
                .rowSpanning(3, "Brought forward balance", "", "", "1,150.00")
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "");
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A4), table));

        assertEquals(glyphs.first("Brought").y(), glyphs.first("balance").y(), 0.5f,
                "the caption is one line across the three columns, not wrapped at the first one's width");
        assertTrue(glyphs.first("balance").right() > glyphs.first("Kind").x(), "and runs past the first column");
        assertEquals(glyphs.last("1,450.00").right(), glyphs.last("1,150.00").right(), 1f,
                "its figure stands under the balance, where the row's figure is");
    }

    @Test
    void aSpanningCaptionWidensNoneOfTheColumnsItCovers() throws Exception {
        PdfTable plain = statementTable().row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "");
        PdfTable spanning = statementTable()
                .rowSpanning(3, "Brought-forward-balance", "", "", "1,150.00")
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "");
        float kind = Glyphs.of(statement(PdfDocument.ltr(Paper.A4), plain)).first("Kind").x();
        assertEquals(kind, Glyphs.of(statement(PdfDocument.ltr(Paper.A4), spanning)).first("Kind").x(), 0.5f,
                "the columns are measured without the caption, which wraps at their summed width");
    }

    @Test
    void theClosingTotalsCaptionRunsToTheBalanceAndItsFigureStandsUnderIt() throws Exception {
        PdfTable table = statementTable()
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .totalsSpanning(5, "Closing balance on the last day of the period", "2,300.00");
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A4), table));

        assertEquals(glyphs.last("1,450.00").right(), glyphs.last("2,300.00").right(), 1f,
                "the closing figure under the balance");
        assertEquals(glyphs.first("Closing").y(), glyphs.first("period").y(), 0.5f, "its caption on one line");
        assertTrue(glyphs.first("Closing").x() < glyphs.first("Kind").x(), "starting where the table does");
    }

    @Test
    void aSpanningCaptionStartsAtTheTablesStartInARightToLeftDocument() throws Exception {
        PdfTable table = statementTable()
                .rowSpanning(3, "Brought forward", "", "", "1,150.00")
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "");
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.rtl(Paper.A4), table));

        assertEquals(glyphs.last("2026-11-02").right(), glyphs.last("forward").right(), 6f,
                "the caption ends where a date does, at the table's right");
        assertEquals(glyphs.last("1,450.00").right(), glyphs.last("1,150.00").right(), 1f,
                "and its figure is under the balance");
    }

    @Test
    void aSpanningRowRefusesASpanOrCellsItCannotHold() {
        assertThrows(IllegalArgumentException.class, () -> statementTable().rowSpanning(0, "x"));
        assertThrows(IllegalArgumentException.class, () -> statementTable().rowSpanning(8, "x"));
        assertThrows(IllegalArgumentException.class,
                () -> statementTable().rowSpanning(5, "x", "1", "2", "3"),
                "a first cell over five columns leaves room for two more cells");
        assertThrows(IllegalStateException.class, () -> PdfTable.create().totalsSpanning(1, "x"),
                "a table with no columns has nothing to span");
    }

    // ===================== سطور المستند تحت صفه =====================

    private static List<String[]> lines(String... cells) {
        List<String[]> lines = new ArrayList<>();
        for (int i = 0; i < cells.length; i += 3) {
            lines.add(new String[] {cells[i], cells[i + 1], cells[i + 2]});
        }
        return lines;
    }

    @Test
    void theLinesStandUnderTheirRowSetInFromItsStartUnderTheirTitle() throws Exception {
        PdfTable table = statementTable()
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .details("Lines of invoice 197", lines("Rice", "2", "100.00", "Oil", "1", "200.00"))
                .row("2026-11-03", "Payment", "198", "", "150.00", "1,300.00", "");
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A4), table));

        float row = glyphs.first("197").y();
        assertTrue(row < glyphs.first("Lines").y(), "the title under its row");
        assertTrue(glyphs.first("Lines").y() < glyphs.first("Rice").y(), "the lines under their title");
        assertTrue(glyphs.first("Rice").y() < glyphs.first("Oil").y(), "in their order");
        assertTrue(glyphs.first("Oil").y() < glyphs.first("198").y(), "and the next row after them");
        assertTrue(glyphs.first("Rice").x() >= glyphs.first("2026-11-02").x() + TablePart.DETAIL_INDENT,
                "set in from the row's start");
        assertFalse(glyphs.drawn("Product", 1), "the title takes the place of the first column's heading");
        assertTrue(glyphs.drawn("Quantity", 1), "the other headings stay");
        float margin = PdfStyle.forPaper(Paper.A4).margin();
        assertEquals(Paper.A4.width() - margin - TablePart.DETAIL_END, glyphs.last("200.00").right(), 4f,
                "the lines' last column ends just short of the table's end, past the table's own columns");
    }

    @Test
    void untitledLinesKeepTheirFirstHeading() throws Exception {
        PdfTable table = statementTable()
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .details("", lines("Rice", "2", "100.00"));
        assertTrue(Glyphs.of(statement(PdfDocument.ltr(Paper.A4), table)).drawn("Product", 1));
    }

    @Test
    void theLinesOfEveryRowShareOneSetOfColumns() throws Exception {
        PdfTable table = statementTable()
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .details("Lines of invoice 197", lines("Rice", "7.25", "100.00"))
                .row("2026-11-09", "Sale", "205", "800.00", "", "2,250.00", "")
                .details("Lines of invoice 205",
                        lines("Sunflower oil of the best quality, imported, five litres", "13.50", "800.00"));
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A4), table));

        assertEquals(glyphs.last("7.25").right(), glyphs.last("13.50").right(), 0.5f,
                "two invoices' quantities stand in one column");
        assertEquals(glyphs.first("Rice").x(), glyphs.first("Sunflower").x(), 0.5f, "and their items in one");
    }

    @Test
    void aWordOfAnyRowsLinesWidensItsColumnForEveryRow() throws Exception {
        PdfTable table = PdfTable.create()
                .column("Date", 12).column("Kind", 13).column("Balance", 14, Align.END)
                .detailColumn("Product", 6, Align.START).detailColumn("Code", 0.5f, Align.START)
                .detailColumn("Amount", 1, Align.END)
                .row("2026-11-02", "Sale", "1,450.00")
                .details("", lines("Rice", "R1", "100.00"))
                .row("2026-11-09", "Sale", "2,250.00")
                .details("", lines("Oil", "CODEWORDLONGERTHANITSSHARE", "800.00"));
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A4), table));

        assertTrue(glyphs.drawn("CODEWORDLONGERTHANITSSHARE", 1),
                "the second row's code is measured with the first's and is not broken");
        assertEquals(glyphs.first("R1").x(), glyphs.first("CODEWORDLONGERTHANITSSHARE").x(), 0.5f,
                "and both stand in one column");
    }

    @Test
    void theLinesAreSetInFromTheRightInARightToLeftDocument() throws Exception {
        PdfTable table = statementTable()
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .details("Lines of invoice 197", lines("Rice", "2", "100.00"));
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.rtl(Paper.A4), table));

        assertTrue(glyphs.last("Rice").right() <= glyphs.last("2026-11-02").right() - TablePart.DETAIL_INDENT,
                "set in from the row's start, its right");
    }

    @Test
    void linesLongerThanTheRestOfThePageCarryOnUnderTheirTitleRepeated() throws Exception {
        String[] cells = new String[3 * 90];
        for (int i = 0; i < 90; i++) {
            cells[3 * i] = String.format("Item%03d", i);
            cells[3 * i + 1] = "1";
            cells[3 * i + 2] = "10.00";
        }
        PdfTable table = statementTable()
                .row("2026-11-02", "Sale", "197", "900.00", "", "900.00", "")
                .details("Lines of invoice 197", lines(cells));
        Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A4), table));

        assertTrue(glyphs.pages() >= 2, "ninety lines carry on past the first page");
        Glyphs.Glyph carriedOn = glyphs.first("Item0", 2);
        assertTrue(glyphs.drawn("Lines", 2), "the title is written again where the lines carry on");
        assertTrue(glyphs.first("Lines", 2).y() < carriedOn.y(), "above them");
        assertTrue(glyphs.first("Debit", 2).y() < glyphs.first("Lines", 2).y(),
                "under the table's own headings, which repeat as on any page");
        assertTrue(glyphs.drawn("Item089", glyphs.pages()), "and every line is drawn");
    }

    @Test
    void aRowMovesWithItsLinesAndNeverEndsAPageAlone() throws Exception {
        for (int above = 0; above <= 72; above += 4) {
            PdfDocument document = PdfDocument.ltr(Paper.A5).text("Opening").space(above);
            PdfTable table = statementTable();
            for (int k = 1; k <= 30; k++) {
                String ref = String.format("R%03d", k);
                table.row("2026-11-02", "Sale", ref, "300.00", "", "1,450.00", "")
                        .details("Lines of invoice " + ref, lines(
                                String.format("A%03d", k), "1", "100.00",
                                String.format("B%03d", k), "1", "100.00",
                                String.format("C%03d", k), "1", "100.00"));
            }
            Glyphs glyphs = Glyphs.of(statement(document, table));
            for (int k = 1; k <= 30; k++) {
                int page = glyphs.first(String.format("R%03d", k)).page();
                assertEquals(page, glyphs.first(String.format("A%03d", k)).page(),
                        "row " + k + " has its first line under it (space " + above + ")");
                assertEquals(page, glyphs.first(String.format("C%03d", k)).page(),
                        "and moves with all its lines when a page has room for them (space " + above + ")");
            }
        }
    }

    @Test
    void aRowWithMoreLinesThanAPageNeverEndsAPageWithoutALineUnderIt() throws Exception {
        String[] cells = new String[3 * 60];
        for (int i = 0; i < 60; i++) {
            cells[3 * i] = String.format("Item%03d", i);
            cells[3 * i + 1] = "1";
            cells[3 * i + 2] = "10.00";
        }
        for (int above = 300; above <= 600; above += 2) {
            PdfTable table = statementTable()
                    .row("2026-11-02", "Sale", "R197", "600.00", "", "600.00", "")
                    .details("Lines of invoice R197", lines(cells));
            Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A5).text("Opening").space(above), table));
            assertEquals(glyphs.first("R197").page(), glyphs.first("Item000").page(),
                    "with " + above + " points above it, the row has its first line under it");
        }
    }

    @Test
    void aGroupsHeadingStaysOverARowWhoseLinesRunPastAPage() throws Exception {
        String[] cells = new String[3 * 60];
        for (int i = 0; i < 60; i++) {
            cells[3 * i] = String.format("Item%03d", i);
            cells[3 * i + 1] = "1";
            cells[3 * i + 2] = "10.00";
        }
        for (int above = 300; above <= 600; above += 2) {
            PdfTable table = statementTable()
                    .rowAcross("Heading H197", true)
                    .row("2026-11-02", "Sale", "R197", "600.00", "", "600.00", "")
                    .details("Lines of invoice R197", lines(cells));
            Glyphs glyphs = Glyphs.of(statement(PdfDocument.ltr(Paper.A5).text("Opening").space(above), table));
            int heading = glyphs.first("H197").page();
            assertEquals(heading, glyphs.first("R197").page(),
                    "with " + above + " points above, the heading is not left on a page of its own");
            assertEquals(heading, glyphs.first("Item000").page(), "and the row has its first line under it");
        }
    }

    @Test
    void theLinesAreDrawnOnAShadeBehindABarAndOnWhiteSavingInk() throws Exception {
        PdfTable table = statementTable()
                .row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .details("Lines of invoice 197", lines("Rice", "2", "100.00"));
        PdfStyle style = PdfStyle.forPaper(Paper.A4);

        byte[] colour = statement(PdfDocument.ltr(Paper.A4), table);
        Glyphs.Glyph rice = Glyphs.of(colour).first("Rice");
        Glyphs.Glyph date = Glyphs.of(colour).first("2026-11-02");
        float tableLeft = date.x() - 4;
        BufferedImage page = render(colour);
        assertNotEquals(Color.WHITE, pixel(page, rice.x() - 4, rice.y() - 3), "the lines stand on a shade");
        assertEquals(new Color(style.headerFill()), pixel(page, tableLeft + TablePart.DETAIL_INDENT + 1, rice.y() - 3),
                "behind a bar in the header's colour");

        BufferedImage shop = render(ReportLook.DEFAULT.withBaseColor(0x2980B9)
                .applyTo(PdfDocument.ltr(Paper.A4).table(table), null).toBytes());
        Glyphs.Glyph riceInShop = Glyphs.of(ReportLook.DEFAULT.withBaseColor(0x2980B9)
                .applyTo(PdfDocument.ltr(Paper.A4).table(table), null).toBytes()).first("Rice");
        assertTrue(brightness(darkestInk(shop, riceInShop)) < 250,
                "the lines in the text's colour tinted, not in the shop's light blue: "
                        + darkestInk(shop, riceInShop));

        byte[] saving = statement(PdfDocument.ltr(Paper.A4)
                .options(o -> o.withStyle(style.inkSaver())), table);
        Glyphs.Glyph riceSaving = Glyphs.of(saving).first("Rice");
        assertEquals(Color.WHITE, pixel(render(saving), riceSaving.x() - 4, riceSaving.y() - 3),
                "saving ink, no shade");
    }

    @Test
    void theLinesAreRefusedWhereTheyHaveNoRowOrNoColumns() {
        List<String[]> rice = lines("Rice", "2", "100.00");
        assertThrows(IllegalStateException.class, () -> statementTable().details("x", rice),
                "no row to go under");
        assertThrows(IllegalStateException.class,
                () -> PdfTable.create().column("A", 1).row("a").details("x", rice), "no columns for the lines");
        assertThrows(IllegalStateException.class,
                () -> statementTable().row("a").detailColumn("More", 1, Align.START),
                "a column of the lines after the first row");
        assertThrows(IllegalStateException.class,
                () -> statementTable().totals("Total", "", "", "1.00").details("x", rice), "under a totals row");
        assertThrows(IllegalStateException.class,
                () -> statementTable().row("a").details("x", rice).details("y", rice), "a row's lines twice");
        assertThrows(IllegalArgumentException.class,
                () -> statementTable().row("a").details("x", List.<String[]>of(new String[] {"1", "2", "3", "4"})),
                "a line longer than the lines' columns");
        PdfTable plain = PdfTable.create().column("A", 1).row("a");
        assertEquals(plain, plain.details("x", List.of()), "no lines ask nothing, not even columns for them");
    }

    @Test
    void noLinesLeaveTheRowAsItWas() throws Exception {
        PdfTable without = statementTable().row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .row("2026-11-03", "Payment", "198", "", "150.00", "1,300.00", "");
        PdfTable empty = statementTable().row("2026-11-02", "Sale", "197", "300.00", "", "1,450.00", "")
                .details("Lines", List.of())
                .row("2026-11-03", "Payment", "198", "", "150.00", "1,300.00", "");
        assertEquals(Glyphs.of(statement(PdfDocument.ltr(Paper.A4), without)).first("198").y(),
                Glyphs.of(statement(PdfDocument.ltr(Paper.A4), empty)).first("198").y(), 0.01f);
    }

    // ===================== رأس الكشف =====================

    private static PdfDocument headed(boolean rightToLeft) {
        PdfDocument document = rightToLeft ? PdfDocument.rtl(Paper.A4) : PdfDocument.ltr(Paper.A4);
        return document.options(o -> o.withPrintedOn(LocalDateTime.of(2026, 12, 3, 10, 15)))
                .head("Customer statement", "Nile Market", "From 2026-11-01 to 2026-11-30")
                .text("Movements follow.");
    }

    @Test
    void theHeadPutsTheTitleAtTheStartAndThePeriodAndThePrintedLineOppositeIt() throws Exception {
        Glyphs glyphs = Glyphs.of(headed(false).toBytes());
        float margin = PdfStyle.forPaper(Paper.A4).margin();
        float pageWidth = Paper.A4.width();

        assertEquals(margin, glyphs.first("Customer").x(), 2f, "the title at the line's start");
        assertTrue(glyphs.first("Customer").y() < glyphs.first("Nile").y(), "what it is about under it");
        assertEquals(pageWidth - margin, glyphs.last("2026-11-30").right(), 2f, "the period at the line's end");
        assertEquals(pageWidth - margin, glyphs.last("10:15").right(), 2f,
                "the printed line opposite the title too, not under it");
        assertTrue(glyphs.first("From").y() < glyphs.first("Printed").y(), "after the period");
        assertEquals(glyphs.first("Nile").y(), glyphs.first("Printed").y(), 4f,
                "the opposite lines end level with the line under the title");
        assertTrue(glyphs.first("Nile").y() < glyphs.first("Movements").y(), "and the body after the head");
    }

    @Test
    void theHeadIsMirroredInARightToLeftDocument() throws Exception {
        Glyphs glyphs = Glyphs.of(headed(true).toBytes());
        float margin = PdfStyle.forPaper(Paper.A4).margin();
        float pageWidth = Paper.A4.width();

        assertEquals(pageWidth - margin, glyphs.last("statement").right(), 2f, "the title at the right");
        assertEquals(margin, glyphs.first("From").x(), 2f, "the period at the left");
    }

    @Test
    void theHeadsTitleIsTheFilesAndItsPartsFollowTheOptionsOfATitleAndASubtitle() throws Exception {
        try (PDDocument pdf = Loader.loadPDF(headed(false).toBytes())) {
            assertEquals("Customer statement", pdf.getDocumentInformation().getTitle());
        }
        Glyphs noTitle = Glyphs.of(headed(false).options(o -> o.withTitleShown(false)).toBytes());
        assertFalse(noTitle.drawn("Customer", 1), "the title left off as a title is");
        assertTrue(noTitle.drawn("Nile", 1), "what the document is about stays");
        Glyphs noSubtitle = Glyphs.of(headed(false).options(o -> o.withSubtitleShown(false)).toBytes());
        assertFalse(noSubtitle.drawn("From", 1), "the lines opposite left off as a subtitle is");
        assertTrue(noSubtitle.drawn("Customer", 1));
    }

    // ===================== صناديق الأرقام =====================

    private static PdfDocument figures(PdfStyle style) {
        return PdfDocument.ltr(Paper.A4).options(o -> o.withStyle(style))
                .figure("Brought forward", "1,150.00")
                .figure("Total debit", "3,000.00")
                .figure("Total credit", "1,850.00")
                .figureTotal("Closing balance", "2,300.00")
                .text("Movements follow.");
    }

    @Test
    void figuresAreBoxesOfOneWidthWithTheirValueAtTheEndUnderTheLabel() throws Exception {
        Glyphs glyphs = Glyphs.of(figures(PdfStyle.forPaper(Paper.A4)).toBytes());
        float margin = PdfStyle.forPaper(Paper.A4).margin();

        float first = glyphs.last("1,150.00").right();
        float second = glyphs.last("3,000.00").right();
        float third = glyphs.last("1,850.00").right();
        float fourth = glyphs.last("2,300.00").right();
        assertEquals(second - first, third - second, 0.5f, "boxes of one width");
        assertEquals(third - second, fourth - third, 0.5f);
        assertEquals(Paper.A4.width() - margin, fourth, 10f, "the last box ends at the line's end");
        assertTrue(glyphs.first("Brought").y() < glyphs.first("1,150.00").y(), "the label above its value");
        assertEquals(glyphs.first("1,150.00").y(), glyphs.first("2,300.00").y(), 0.5f, "the four on one row");
        assertTrue(glyphs.first("Brought").x() < first - 60, "the label at the box's start, its value at its end");
        assertTrue(glyphs.first("2,300.00").y() < glyphs.first("Movements").y(), "the body after them");
    }

    @Test
    void onARollFewerBoxesStandInARowSoNoFigureIsBroken() throws Exception {
        Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.ROLL_80)
                .figure("Brought forward", "11,150.00").figure("Total debit", "13,000.00")
                .figure("Total credit", "11,850.00").figureTotal("Closing balance", "12,300.00").toBytes());
        for (String value : List.of("11,150.00", "13,000.00", "11,850.00", "12,300.00")) {
            assertTrue(glyphs.drawn(value, 1), value + " is drawn on one line");
        }
        assertTrue(glyphs.first("12,300.00").y() > glyphs.first("11,150.00").y(), "the boxes take two rows or more");
    }

    @Test
    void aFifthFigureStartsASecondRow() throws Exception {
        Glyphs glyphs = Glyphs.of(figures(PdfStyle.forPaper(Paper.A4)).figure("Returns", "40.00").toBytes());
        assertTrue(glyphs.first("40.00").y() > glyphs.first("1,150.00").y(), "under the first row");
        assertEquals(glyphs.first("Brought").x(), glyphs.first("Returns").x(), 0.5f, "starting where it starts");
    }

    @Test
    void theTotalFigureIsFilledInTheHeadersColourAndRuledSavingInk() throws Exception {
        PdfStyle style = PdfStyle.forPaper(Paper.A4);
        byte[] colour = figures(style).toBytes();
        Glyphs glyphs = Glyphs.of(colour);
        BufferedImage page = render(colour);
        Glyphs.Glyph closing = glyphs.first("Closing");
        Glyphs.Glyph brought = glyphs.first("Brought");
        assertEquals(new Color(style.headerFill()), pixel(page, closing.x() - 4, closing.y() - 3),
                "the closing balance's box filled");
        assertEquals(Color.WHITE, pixel(page, brought.x() - 4, brought.y() - 3), "the others not");

        byte[] saving = figures(style.inkSaver()).toBytes();
        Glyphs.Glyph closingSaving = Glyphs.of(saving).first("Closing");
        assertEquals(Color.WHITE, pixel(render(saving), closingSaving.x() - 4, closingSaving.y() - 3),
                "saving ink, not filled");
    }

    @Test
    void aNoteIsSmallerAndPalerThanTextAndStaysWithTheSubtitleHidden() throws Exception {
        byte[] pdf = PdfDocument.ltr(Paper.A4).options(o -> o.withSubtitleShown(false))
                .text("Balances in pounds.").note("Balances in pounds.").toBytes();
        Glyphs glyphs = Glyphs.of(pdf);
        List<Glyphs.Glyph> starts = glyphs.every("Balances");
        List<Glyphs.Glyph> ends = glyphs.every("pounds");
        assertEquals(2, starts.size(), "the text and the note are both drawn");
        float text = ends.get(0).x() - starts.get(0).x();
        float noted = ends.get(1).x() - starts.get(1).x();
        assertTrue(noted < text - 5, "the same words narrower in the note's smaller type: " + noted + " / " + text);
        assertEquals(starts.get(0).x(), starts.get(1).x(), 0.5f, "at the start of the line");
        BufferedImage page = render(pdf);
        int textInk = brightness(darkestInk(page, ends.get(0)));
        int noteInk = brightness(darkestInk(page, ends.get(1)));
        assertTrue(noteInk > textInk + 60, "in a paler colour than the text: " + noteInk + " / " + textInk);
    }

    // ===================== الجملة الختامية =====================

    @Test
    void theClosingSentenceNeverStandsAloneOnAPage() throws Exception {
        for (int rows = 10; rows <= 60; rows++) {
            PdfTable table = PdfTable.create().column("Ref", 1).column("Amount", 1, Align.END);
            for (int k = 1; k <= rows; k++) {
                table.row(String.format("Z%03d", k), "10.00");
            }
            Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A5).table(table)
                    .footer("Thank you for your business").toBytes());
            int page = glyphs.first("Thank").page();
            assertTrue(glyphs.drawn("Z", page), rows + " rows: the closing sentence has the last rows above it");
        }
    }

    @Test
    void theClosingSentenceTakesNoSignaturesAwayFromTheFiguresTheySign() throws Exception {
        for (int above = 250; above <= 520; above += 3) {
            Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A5).text("Opening").space(above)
                    .summary("Subtotal", "100.00").summaryTotal("Total", "110.00")
                    .text("One hundred and ten pounds").signatures("Cashier", "Customer")
                    .footer("Thank you for your business").toBytes());
            int page = glyphs.first("Cashier").page();
            assertEquals(page, glyphs.first("Subtotal").page(),
                    "with " + above + " points above, the signatures stay with the figures they sign");
            assertEquals(page, glyphs.first("hundred").page(), "and with the amount in words");
            assertEquals(page, glyphs.first("Thank").page(), "and the closing sentence under them");
        }
    }

    @Test
    void theClosingSentenceTakesNoLineOffASummary() throws Exception {
        for (int above = 300; above <= 540; above += 3) {
            Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A5).text("Opening").space(above)
                    .summary("Subtotal", "100.00").summary("Discount", "10.00").summaryTotal("Total", "90.00")
                    .footer("Thank you for your business").toBytes());
            int page = glyphs.first("Subtotal").page();
            assertEquals(page, glyphs.first("Total").page(),
                    "with " + above + " points above, the summary is not split for the closing sentence");
            assertEquals(page, glyphs.first("Thank").page(), "which stands under it");
        }
    }

    @Test
    void theClosingSentenceNeverStandsAloneAfterASpace() throws Exception {
        for (int rows = 10; rows <= 60; rows++) {
            PdfTable table = PdfTable.create().column("Ref", 1).column("Amount", 1, Align.END);
            for (int k = 1; k <= rows; k++) {
                table.row(String.format("Z%03d", k), "10.00");
            }
            Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A5).table(table).space(30)
                    .footer("Thank you for your business").toBytes());
            int page = glyphs.first("Thank").page();
            assertTrue(glyphs.drawn("Z", page), rows + " rows and a space: the last rows above the sentence");
        }
    }

    // ===================== أدوات =====================

    private static BufferedImage render(byte[] pdf) throws Exception {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            return new PDFRenderer(document).renderImageWithDPI(0, 72, ImageType.RGB);
        }
    }

    /** أغمق بكسل في الكلمة اللي بتبدأ بالحرف ده (أول عشرين نقطة منها): لون الحبر اللي اترسمت بيه. */
    private static Color darkestInk(BufferedImage page, Glyphs.Glyph glyph) {
        Color darkest = Color.WHITE;
        for (int y = Math.round(glyph.y() - 6); y <= Math.round(glyph.y()); y++) {
            for (int x = Math.round(glyph.x()); x <= Math.round(glyph.x() + 20); x++) {
                Color c = new Color(page.getRGB(x, y));
                if (c.getRed() + c.getGreen() + c.getBlue() < darkest.getRed() + darkest.getGreen() + darkest.getBlue()) {
                    darkest = c;
                }
            }
        }
        return darkest;
    }

    private static int brightness(Color color) {
        return color.getRed() + color.getGreen() + color.getBlue();
    }

    /** لون البكسل عند نقطة على الصفحة (بالنقطة من أعلى يسارها)، والصورة مرسومة بـ72 نقطة في البوصة. */
    private static Color pixel(BufferedImage page, float x, float y) {
        return new Color(page.getRGB(Math.round(x), Math.round(y)));
    }
}
