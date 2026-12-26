package com.smart.report.pdf;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * جدول أعرض من الصفحة بأطول كلمة في كل عمود: الخط بيصغر لحد ما يتسع، والرقم ما يتكسرش في نصه. اتلاقت في أول برنامج نقل
 * قوائمه للمكتبة: مصروفات السنة بشهورها الاتناشر وسطر إجمالي، على A4 بالعرض، كان الإجمالي «13,353.0» وتحته «0».
 */
class WideTableTest {

    /** مصفوفة سنة: البند، والشهور الاتناشر، والإجمالي؛ وسطر إجمالي عريض تحتها. */
    private static byte[] yearMatrix(Paper paper, boolean arabic) throws Exception {
        PdfTable table = PdfTable.create().column(arabic ? "البند" : "Heading", 2);
        for (int month = 1; month <= 12; month++) {
            table.column(String.valueOf(month), 1, Align.END);
        }
        table.column(arabic ? "الإجمالي" : "Total", 1, Align.END);
        String[] headings = arabic ? new String[]{"نقدية", "محفظة", "بنك", "إيجار", "كهرباء", "رواتب"}
                : new String[]{"Cash", "Wallet", "Bank", "Rent", "Power", "Wages"};
        long[] monthTotals = new long[12];
        long grand = 0;
        for (int row = 0; row < headings.length; row++) {
            List<String> cells = new ArrayList<>(List.of(headings[row]));
            long sum = 0;
            for (int month = 0; month < 12; month++) {
                long amount = amount(row, month);
                monthTotals[month] += amount;
                sum += amount;
                cells.add(money(amount));
            }
            grand += sum;
            cells.add(money(sum));
            table.row(cells.toArray(String[]::new));
        }
        List<String> totals = new ArrayList<>(List.of(arabic ? "الإجمالي" : "Total"));
        for (long total : monthTotals) {
            totals.add(money(total));
        }
        totals.add(money(grand));
        table.totals(totals.toArray(String[]::new));
        PdfDocument document = (arabic ? PdfDocument.rtl(paper) : PdfDocument.ltr(paper)).title("2026").table(table);
        return ReportLook.DEFAULT.withTextScale(11f / PdfStyle.forPaper(paper).bodySize())
                .applyToReport(document, null).toBytes();
    }

    /** 120050 قرش: «1,200.50». */
    private static String money(long piastres) {
        return String.format(java.util.Locale.ROOT, "%,.2f", piastres / 100.0);
    }

    @Test
    void everyFigureOfATableWiderThanThePageIsWhole() throws Exception {
        for (Paper paper : new Paper[]{Paper.A4.landscape(), Paper.A5.landscape()}) {
            for (boolean arabic : new boolean[]{true, false}) {
                Glyphs glyphs = Glyphs.of(yearMatrix(paper, arabic));
                String where = paper + (arabic ? " rtl" : " ltr");
                // «first» ما بتلاقيش رقم اتكسر على سطرين: كل رقم بحروفه كلها على سطر واحد.
                for (int row = 0; row < 6; row++) {
                    Glyphs.Glyph january = glyphs.first(money(amount(row, 0)));
                    assertEquals(january.y(), glyphs.first(money(rowTotal(row))).y(), 0.5f,
                            "a row's first and last figures on one line: " + where);
                }
                Glyphs.Glyph january = glyphs.first(money(monthTotal(0)));
                assertEquals(january.y(), glyphs.first(money(grandTotal())).y(), 0.5f,
                        "the totals line whole on one line: " + where);
                assertTrue(january.y() > glyphs.first(money(amount(5, 0))).y(), "under the rows: " + where);
            }
        }
    }

    /**
     * ستة عشر عمود على A5 بالعرض: عمود رقم بعنوان قصير، وجنبه عمود عنوانه كلمة طويلة جدًا وخانته حرف. حتى بأصغر خط ما
     * تتسعش بالعناوين كاملة، فالعنوان هو اللي يتكسر والرقم يفضل كامل. لو العروض اتقسمت على أطول كلمة بالعناوين، عمود
     * الرقم كان هياخد نصيب عنوانه القصير والرقم يتكسر.
     */
    @Test
    void whenEvenTheSmallestTypeIsTooWideAHeadingBreaksBeforeAFigure() throws Exception {
        PdfTable table = PdfTable.create();
        for (int pair = 0; pair < 8; pair++) {
            table.column("Qty", 1, Align.END).column("AdjustmentsAndCorrections", 1);
        }
        for (int row = 0; row < 3; row++) {
            String[] cells = new String[16];
            for (int pair = 0; pair < 8; pair++) {
                cells[2 * pair] = money(figure(row, pair));
                cells[2 * pair + 1] = "x";
            }
            table.row(cells);
        }
        Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A5.landscape()).table(table).toBytes());
        for (int row = 0; row < 3; row++) {
            float y = glyphs.first(money(figure(row, 0))).y();
            for (int pair = 1; pair < 8; pair++) {
                assertEquals(y, glyphs.first(money(figure(row, pair))).y(), 0.5f,
                        "every figure of row " + row + " whole on its line");
            }
        }
    }

    /**
     * كشف للتوقيع على A5: {@code name}، و{@code figures} عمود أرقام بعنوان {@code over}، وعمود {@code heading} خلاياه
     * فاضية: مكان يتكتب فيه بالقلم.
     */
    private static Glyphs sheetToSign(boolean arabic, String name, int figures, String over, String figure,
                                      String heading) throws Exception {
        PdfTable table = PdfTable.create().column(arabic ? "الاسم" : "Name", 1);
        String[] cells = new String[figures + 2];
        cells[0] = name;
        for (int column = 1; column <= figures; column++) {
            table.column(over, 1, Align.END);
            cells[column] = figure + column;
        }
        table.column(heading, 1).row(cells);
        return Glyphs.of((arabic ? PdfDocument.rtl(Paper.A5) : PdfDocument.ltr(Paper.A5)).table(table).toBytes());
    }

    /** كل رقم في الكشف كامل على سطر واحد. */
    private static void everyFigureIsWhole(Glyphs glyphs, int figures, String figure) {
        float line = glyphs.first(figure + 1).y();
        for (int column = 2; column <= figures; column++) {
            assertEquals(line, glyphs.first(figure + column).y(), 0.01f, "every figure whole on one line");
        }
    }

    /** {@code part} من عنوان العمود الفاضي في عموده: بعد آخر رقم في الصف، وجوه الورقة. */
    private static void besideTheFigures(Glyphs glyphs, boolean arabic, String part, String lastFigure) {
        float left = glyphs.first(part).x();
        float right = glyphs.last(part).right();
        float margin = PdfStyle.forPaper(Paper.A5).margin();
        String where = "\"" + part + "\" from " + left + " to " + right + (arabic ? " rtl" : " ltr");
        if (arabic) {
            assertTrue(right < glyphs.first(lastFigure).x(), "drawn over the figures beside it: " + where);
            assertTrue(left >= margin, "drawn outside the table: " + where);
        } else {
            assertTrue(left > glyphs.last(lastFigure).right(), "drawn over the figures beside it: " + where);
            assertTrue(right <= Paper.A5.width() - margin, "drawn outside the table: " + where);
        }
    }

    /**
     * عمود فاضي للتوقيع في جدول الصفحة ما بتكفيش كلمات عناوينه: العروض بتتحسب بكلام الخلايا عشان الرقم ما يتكسرش،
     * والعمود الفاضي ما كانش بيطلب حاجة فياخد صفر، وعنوانه يترسم كله فوق عمود الرقم اللي جنبه وبرّه الجدول. اتلاقت في
     * {@link ColumnWidthPropertyTest}. مفيش في العمود رقم يتحمي، فكلمة عنوانه بتفضل كاملة والعناوين التانية بتتكسر.
     */
    @Test
    void aColumnLeftEmptyToWriteInKeepsItsHeadingWhereTheOthersAreCut() throws Exception {
        for (boolean arabic : new boolean[]{false, true}) {
            Glyphs glyphs = sheetToSign(arabic, arabic ? "محمد" : "Adam", 6, "AdjustmentsAndCorrections",
                    "1,234,567.0", "Signature");
            everyFigureIsWhole(glyphs, 6, "1,234,567.0");
            besideTheFigures(glyphs, arabic, "Signature", "1,234,567.06");
            assertTrue(!glyphs.drawn("AdjustmentsAndCorrections", 1), "a page with room for every heading");
        }
    }

    /** والصفحة اللي ما بتكفيش حتى عنوان العمود الفاضي مع الأرقام: العنوان بيتكسر في عموده، والرقم يفضل كامل. */
    @Test
    void theHeadingOfAnEmptyColumnIsCutInItsColumnBeforeAFigure() throws Exception {
        for (boolean arabic : new boolean[]{false, true}) {
            Glyphs glyphs = sheetToSign(arabic, arabic ? "محمد" : "Adam", 7, "In", "1,234,567.0", "ReceivedAndSigned");
            everyFigureIsWhole(glyphs, 7, "1,234,567.0");
            besideTheFigures(glyphs, arabic, "Rec", "1,234,567.07");
            assertTrue(!glyphs.drawn("ReceivedAndSigned", 1), "a page with room for the whole heading");
        }
    }

    /**
     * والأرقام اللي بتسيب من السطر أقل من حرف، أو بتاخده كله ({@code Mahmoud}): العمود الفاضي أضيق من حشوته، وعنوانه
     * برضه بيتكسر على حروفه في مكانه. كان بيترسم كله من غير كسر، والأرقام ما بتتكسرش عشانه.
     */
    @Test
    void aHeadingWithLessRoomThanItsPaddingIsStillCutInItsColumn() throws Exception {
        for (String name : new String[]{"Hassan", "Mahmoud", "المنصورة"}) {
            boolean arabic = name.charAt(0) > 'z';
            Glyphs glyphs = sheetToSign(arabic, name, 7, "In", "12,345,678.0", "Signature");
            everyFigureIsWhole(glyphs, 7, "12,345,678.0");
            assertTrue(!glyphs.drawn("Sig", 1), "the heading is not cut to its column: " + name);
            Glyphs.Glyph letter = glyphs.first("S");
            Glyphs.Glyph figure = arabic ? glyphs.first("12,345,678.07") : glyphs.last("12,345,678.07");
            assertTrue(arabic ? letter.right() < figure.x() : letter.x() > figure.right(),
                    "a letter over the figures beside it: " + letter + ", " + figure);
        }
    }

    /**
     * جرد بستاشر عمود على A4 بالعرض: اسم الصنف، والباركود، وأربعتاشر عمود أرقام. بأطول كلمة في كل عمود الجدول كان
     * بيتسع على الصفحة بالكاد، والاسم ياخد أطول كلمة فيه بس، فيتلف على أربع سطور وأكتر. اتلاقت في جرد البرنامج في
     * 5.11.0: الورقة طالت من تلات صفحات لأربع. عمود الكلام دلوقتي بياخد عرض سطرين، والخط بيصغر شوية لو لازم.
     */
    @Test
    void aColumnOfWordsKeepsRoomForTwoLinesInATableAlmostTooWide() throws Exception {
        String name = "Juhayna full cream milk one litre carton";
        PdfTable table = PdfTable.create().column("Name", 180).column("Barcode", 120);
        for (int column = 0; column < 14; column++) {
            table.column("In", 95, Align.END);
        }
        String[] cells = new String[16];
        cells[0] = name;
        cells[1] = "6223007700146";
        for (int column = 0; column < 14; column++) {
            cells[2 + column] = "120.000";
        }
        table.row(cells);
        Paper paper = Paper.A4.landscape();
        PdfDocument document = PdfDocument.ltr(paper).title("Inventory").table(table);
        Glyphs glyphs = Glyphs.of(ReportLook.DEFAULT.withTextScale(11f / PdfStyle.forPaper(paper).bodySize())
                .applyToReport(document, null).toBytes());

        java.util.Set<Integer> lines = new java.util.TreeSet<>();
        for (String word : name.split(" ")) {
            lines.add(Math.round(glyphs.first(word).y()));
        }
        assertTrue(lines.size() <= 2, "the name on " + lines.size() + " lines");
        assertTrue(glyphs.drawn("120.000", 1), "and the figures whole");
    }

    private static long figure(int row, int pair) {
        return 512_345 + row * 10_000 + pair * 101;
    }

    /** الجدول اللي واسع على الصفحة خطه زي ما هو: التصغير للجدول اللي محتاجه بس. */
    @Test
    void aTableThatFitsKeepsItsType() throws Exception {
        PdfTable table = PdfTable.create().column("Item", 3).column("Amount", 1, Align.END)
                .row("Cash", "1,200.50").totals("Total", "1,200.50");
        Glyphs glyphs = Glyphs.of(PdfDocument.ltr(Paper.A4).table(table).toBytes());
        Glyphs wide = Glyphs.of(yearMatrix(Paper.A4.landscape(), false));
        float body = PdfStyle.forPaper(Paper.A4).bodySize();
        // The same word in both: the fitting table at the paper's body size, the year matrix at 11 points shrunk.
        float drawn = glyphs.first("Cash").width();
        float shrunk = wide.first("Cash").width();
        assertTrue(drawn > 0 && shrunk > 0);
        assertTrue(shrunk < drawn * 11f / body, "the wide table is set smaller than its body size");
    }

    @Test
    void aScaleThatFitsIsFoundAndNoneIsNeededWhenItFits() {
        float pad = 2 * TablePart.PAD_X + 1f + TablePart.SHRUNK_ROOM;
        assertEquals(1f, TablePart.fittingScale(new float[]{40, 40}, 200, 0.5f), "it fits as it is");

        float[] words = {100, 100, 100};
        float scale = TablePart.fittingScale(words, 240, 0.5f);
        float width = 0;
        for (float narrowest : TablePart.narrowest(words, scale, 240)) {
            width += narrowest;
        }
        assertTrue(width <= 240, "the narrowest widths fit at the scale found: " + width);
        assertEquals((240 - 3 * pad) / 300, scale, 0.001f, "and it is the largest that does");

        assertEquals(0.5f, TablePart.fittingScale(new float[]{400, 400, 400}, 240, 0.5f),
                "never smaller than the smallest type allows: then the widths are shared as before");
    }

    /** جدول فاتورة على A5، ثمانية أعمدة، بخط الوثيقة مكبّر بالنسبة دي. */
    private static byte[] invoiceAt(Paper paper, float textScale) throws Exception {
        PdfTable table = PdfTable.create();
        table.column("#", 0.5f, Align.END).column("Item", 3.2f).column("Barcode", 1.7f).column("Unit", 1f)
                .column("Quantity", 1f, Align.END).column("Price", 1.2f, Align.END)
                .column("Discount", 1f, Align.END).column("Total", 1.4f, Align.END);
        table.row("1", "Cola 1 litre", "6223000000010", "Pack", "24", "20.00", "5.00", "475.00");
        table.row("2", "Mineral water 1.5 litres", "-", "Pack", "40", "6.00", "0.00", "240.00");
        table.row("3", "Fine white sugar 1 kg by the Delta Sugar Company", "6223000000012", "Pack", "25", "8.00",
                "0.00", "200.00");
        table.totals("", "Total - Line Count: 3", "", "", "", "", "5.00", "915.00");
        return PdfDocument.ltr(paper).table(table).options(o -> o.withTextScale(textScale)).toBytes();
    }

    /**
     * عمود محجوز على أضيق عرض له في جدول ما صغرش خطه بياخد أطول كلمة فيه كاملة، أيًا كانت النسبة. اتلاقت في فاتورة
     * البرنامج على A5 بالإنجليزي: بنسبة 1.1 كان السعر «20.0» وتحته «0» والإجمالي «915.0» وتحته «0»، لأن طرح الحشوة
     * بأرقام float رجّع عرضًا أقل من الكلمة بجزء من مليون من النقطة.
     */
    @Test
    void aColumnHeldAtItsNarrowestKeepsItsFigureWholeAtEveryScale() throws Exception {
        for (Paper paper : new Paper[]{Paper.A5, Paper.A4}) {
            for (int step = 0; step <= 16; step++) {
                float scale = 1f + step * 0.025f;
                Glyphs glyphs = Glyphs.of(invoiceAt(paper, scale));
                for (String figure : new String[]{"20.00", "475.00", "240.00", "200.00", "915.00", "6223000000010"}) {
                    assertTrue(glyphs.drawn(figure, 1), figure + " whole on " + paper + " at " + scale);
                }
            }
        }
    }

    private static long amount(int row, int month) {
        return 120_050 + row * 41_000 + month * 3_700;
    }

    private static long rowTotal(int row) {
        long sum = 0;
        for (int month = 0; month < 12; month++) {
            sum += amount(row, month);
        }
        return sum;
    }

    private static long monthTotal(int month) {
        long sum = 0;
        for (int row = 0; row < 6; row++) {
            sum += amount(row, month);
        }
        return sum;
    }

    /** مجموع المصفوفة كلها. */
    private static long grandTotal() {
        long grand = 0;
        for (int row = 0; row < 6; row++) {
            grand += rowTotal(row);
        }
        return grand;
    }
}
