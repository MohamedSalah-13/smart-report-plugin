package com.smart.report.pdf;

import com.smart.report.ReportException;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static com.smart.report.pdf.Typesetter.BASELINE;
import static com.smart.report.pdf.Typesetter.LEADING;

/**
 * الجدول والملخص: كل صف قطعة ({@link Piece})، والرأس بيتكرر في أول كل صفحة.
 *
 * <ul>
 *     <li><b>عرض الأعمدة بيتحدد قبل الرسم</b> ({@link ColumnFit})، ومفيش عمود أضيق من أطول كلمة فيه، فالسطور
 *         اللي اتقاست على عرض بتترسم في نفس العرض.</li>
 *     <li><b>الجدول بيتبني في اتجاه الصفحة:</b> أول عمود منطقي على اليمين في الصفحة العربية، وصف الإجمالي
 *         بنفس ترتيب باقي الصفوف، فكل رقم تحت عموده.</li>
 *     <li>الصف الأطول من صفحة كاملة بيتقسّم على سطوره: كان بيترسم تحت حافة الورقة ويضيع باقيه في الطباعة.</li>
 * </ul>
 */
final class TablePart implements Part {

    static final float PAD_X = 4f;
    static final float PAD_Y = 3f;
    /** بيتشال من عرض الخلية فوق حشوتها: حدّاها ونقطة احتياط. */
    private static final float SLACK = 1f;
    /** الهامش الزيادة لعمود في جدول صغر خطه ({@link #narrowest}). */
    static final float SHRUNK_ROOM = 0.5f;
    /**
     * جزء من النقطة لكل عمود محجوز على أضيق عرض له: العرض بيتطرح منه الحشوة والاحتياط قبل الكسر، والطرح بأرقام
     * float ممكن يرجّع أقل من عرض الكلمة بجزء من مليون من النقطة، فيتكسر الرقم («20.0» وتحته «0»).
     */
    static final float ROUNDING_ROOM = 0.01f;
    private static final float GRID_WIDTH = 0.5f;
    /** خطّي الإجمالي الكلي تحت إجماليات فرعية: سُمك كل خط والمسافة بينهم. */
    private static final float GRAND_RULE = 0.6f;
    private static final float GRAND_GAP = 1.8f;

    // سطور المستند تحت صفه ({@link PdfTable#details}): داخلة من بداية الصف وراها شريط بلون رأس الجدول.
    /** المسافة من بداية الصف لحد الشريط. */
    static final float DETAIL_INDENT = 18f;
    /** المسافة من نهاية الصف. */
    static final float DETAIL_END = 4f;
    static final float DETAIL_BAR = 2f;
    /** بين الشريط وأول عمود. */
    static final float DETAIL_INSET = 6f;
    private static final float DETAIL_PAD_X = 3f;
    private static final float DETAIL_PAD_Y = 1f;
    /** فوق عناوين السطور وتحت آخر سطر جوه الظل، والمسافة بعد الظل قبل خط الصف. */
    private static final float DETAIL_TOP = 1f;
    private static final float DETAIL_BOTTOM = 2f;
    private static final float DETAIL_GAP = 4f;
    /** كام من لون رأس الجدول في لون السطور. */
    private static final float LINE_TINT = 0.4f;

    /** {@code GRAND}: الإجمالي الكلي تحت إجماليات فرعية ({@link PdfTable#grandTotal}). */
    private enum RowKind { HEADER, NORMAL, TOTAL, GRAND }

    /** صف جدول اتقاس: سطور كل خلية وارتفاع الصف. */
    /** @param colors لون كل خلية، أو -1 = لون الصف */
    /** @param span الأعمدة اللي أول خلية بتغطيها ({@link PdfTable#rowSpanning})؛ 1 للصف العادي */
    private record RowLayout(List<List<Typesetter.Line>> cells, float height, float size, boolean split, int[] colors,
                             boolean across, int span) {
    }

    /** سطر من سطور المستند تحت صفه، أو عناوينها: سطور كل خلية وارتفاعه. */
    private record DetailLine(List<List<Typesetter.Line>> cells, float height) {
    }

    /** أصغر نسبة يصغر لها خط الجدول عشان عمود الكلام ياخد عرض سطرين ({@link #twoLineWidths}). */
    static final float COMFORT_FLOOR = 0.8f;
    /** أكبر جزء من عرض الصفحة يطلبه عمود كلام عشان نصه يتسع على سطرين. */
    static final float COMFORT_SHARE = 0.2f;

    /** الصفوف المضغوطة ({@link PdfOptions#withCompactRows}): سطر أقصر وحشوة نص الحشوة العادية. */
    static final float COMPACT_LEADING = 1.3f;
    static final float COMPACT_PAD_Y = 1.5f;

    /** ارتفاع صف من سطر واحد بحجم الخط ده، مضغوط أو عادي: اللي حجز المكان بيتحسب بيه. */
    static float rowHeight(Frame frame, float size) {
        return frame.compact() ? size * COMPACT_LEADING + 2 * COMPACT_PAD_Y : size * LEADING + 2 * PAD_Y;
    }

    private final PdfTable table;
    private final float leading;
    private final float padY;
    private final Frame frame;
    /**
     * نسبة خط الجدول لخط المستند: 1 لو الجدول واسع على الصفحة بأطول كلمة في كل عمود، وأصغر لو لأ ({@link #fittingScale}).
     */
    private final float scale;
    private final float[] widths;
    /** مكان كل عمود منطقي على الورقة: الأول عند بداية السطر. */
    private final float[] x;
    /** الرأس اللي بيتكرر في أول كل صفحة، أو {@code null}. */
    private final Piece repeated;
    /** الرأس اللي بيترسم مرة واحدة قبل الصفوف (الأطول من تلت صفحة)، أو {@code null}. */
    private final Piece once;
    /**
     * عرض أعمدة السطور اللي تحت الصفوف ومكانها، مقاسة على سطور كل الصفوف مرة واحدة، فكميات فاتورتين بينهم صفحة
     * في عمود واحد؛ {@code null} لو مفيش صف تحته سطور.
     */
    private final float[] detailWidths;
    private final float[] detailX;
    /** خط السطور: نقطة أصغر من الصفوف، بنسبة خط الجدول. */
    private final float detailSize;

    private TablePart(PdfTable table, Frame frame) throws IOException, ReportException {
        this.table = table;
        this.frame = frame;
        this.leading = frame.compact() ? COMPACT_LEADING : LEADING;
        this.padY = frame.compact() ? COMPACT_PAD_Y : PAD_Y;
        float[] cells = widestWords(table, frame, false);
        float[] words = table.headerShown() ? widestWords(table, frame, true) : cells;
        float smallest = Math.min(frame.style().bodySize(), totalSize(table, frame));
        if (table.headerShown()) {
            smallest = Math.min(smallest, frame.style().headerSize());
        }
        float floor = PdfStyle.MIN_FONT_SIZE / smallest;
        // عمود الكلام بياخد على الأقل عرض يكفي أطول نص فيه على سطرين، ولو الصفحة ما تكفيش الخط بيصغر لحد
        // COMFORT_FLOOR. من غيرها جدول جرد بسبعتاشر عمود كان بيدي اسم الصنف أطول كلمة فيه بس، فالاسم يتلف على تلات
        // وأربع سطور والورقة تطول صفحة.
        float[] twoLines = twoLineWidths(table, frame, words);
        float comfortable = fittingScale(twoLines, frame.width(), Math.max(floor, COMFORT_FLOOR));
        float scale;
        if (total(narrowest(twoLines, comfortable, frame.width())) <= frame.width()) {
            scale = comfortable;
            words = twoLines;
        } else {
            scale = fittingScale(words, frame.width(), floor);
        }
        float[] least = narrowest(words, scale, frame.width());
        if (total(least) > frame.width()) {
            // حتى بأصغر خط ما اتسعش بكلمات العناوين كاملة: العنوان يتكسر قبل الرقم. كلمة عنوان مكسورة شكلها وحش، ورقم
            // مكسور بيتقري غلط. إلا عمود خلاياه كلها فاضية (توقيع، ملاحظات بالقلم): عنوانه هو كل كلامه، ومن غيره كان
            // بياخد صفر وعنوانه يترسم فوق العمود اللي جنبه.
            float[] kept = cells.clone();
            for (int i = 0; i < kept.length; i++) {
                kept[i] = cells[i] > 0 ? cells[i] : words[i];
            }
            scale = fittingScale(kept, frame.width(), floor);
            least = narrowest(kept, scale, frame.width());
            if (total(least) > frame.width()) {
                least = cellsFirst(cells, words, frame.style().headerSize(), scale, frame.width());
            }
        }
        this.scale = scale;
        this.widths = ColumnFit.fit(weights(table), least, frame.width());
        int count = widths.length;
        this.x = new float[count];
        float cursor = frame.rtl() ? frame.right() : frame.left();
        for (int i = 0; i < count; i++) {
            if (frame.rtl()) {
                cursor -= widths[i];
                x[i] = cursor;
            } else {
                x[i] = cursor;
                cursor += widths[i];
            }
        }
        this.detailSize = Math.max(PdfStyle.MIN_FONT_SIZE, (frame.style().bodySize() - 1) * scale);
        if (table.rows().stream().anyMatch(row -> !row.details().isEmpty())) {
            float tableWidth = total(widths);
            float tableLeft = frame.rtl() ? x[count - 1] : x[0];
            float room = tableWidth - DETAIL_INDENT - DETAIL_END - DETAIL_BAR - DETAIL_INSET;
            List<PdfTable.Column> detail = table.detailColumns();
            float[] detailWords = new float[detail.size()];
            widen(detailWords, detailHeaders(table), true, detailSize, frame);
            for (PdfTable.Row row : table.rows()) {
                if (row.details().isEmpty()) {
                    continue;
                }
                if (!row.detailTitle().isBlank()) {
                    detailWords[0] = Math.max(detailWords[0], frame.text().widestWord(row.detailTitle(), true, detailSize));
                }
                for (String[] line : row.details()) {
                    widen(detailWords, line, false, detailSize, frame);
                }
            }
            float[] narrowest = new float[detailWords.length];
            float[] weights = new float[detailWords.length];
            for (int i = 0; i < detailWords.length; i++) {
                weights[i] = detail.get(i).weight();
                if (detailWords[i] > 0) {
                    narrowest[i] = Math.min(detailWords[i] + 2 * DETAIL_PAD_X + SLACK + ROUNDING_ROOM, room / 2);
                }
            }
            this.detailWidths = ColumnFit.fit(weights, narrowest, room);
            this.detailX = new float[detailWidths.length];
            float start = frame.rtl() ? tableLeft + tableWidth - DETAIL_INDENT - DETAIL_BAR - DETAIL_INSET
                    : tableLeft + DETAIL_INDENT + DETAIL_BAR + DETAIL_INSET;
            for (int i = 0; i < detailWidths.length; i++) {
                if (frame.rtl()) {
                    start -= detailWidths[i];
                    detailX[i] = start;
                } else {
                    detailX[i] = start;
                    start += detailWidths[i];
                }
            }
        } else {
            this.detailWidths = null;
            this.detailX = null;
        }
        Row header = table.headerShown()
                ? new Row(layout(headers(table), null, true, frame.style().headerSize() * scale), RowKind.HEADER, false)
                : null;
        // الرأس بيتكرر في أول كل صفحة لو مش واخد أكتر من تلت الصفحة. الأطول من كده بيترسم مرة واحدة
        // (ومتقسّم لو أطول من صفحة): كان بيتكرر في كل صفحة ويخرج عن الورقة أو ياكلها كلها.
        boolean repeats = header != null && header.height() <= frame.freshRoom() / 3;
        this.repeated = repeats ? header : null;
        this.once = repeats ? null : header;
    }

    /** جدول بمسافة قبله؛ الجدول اللي من غير أعمدة ما بيرسمش حاجة. */
    static Part table(PdfTable table, Frame frame) throws IOException, ReportException {
        if (table.columns().isEmpty()) {
            return Flow.of(List.of()).withGaps(Parts.BLOCK_GAP, 0);
        }
        return new TablePart(table, frame);
    }

    /**
     * الملخص: جدول بلا رأس من عمودين، وسطر الإجمالي فيه بخط أكبر. الملخص قصير: لو ما كفّاهوش الباقي بيتنقل
     * كله للصفحة الجاية بدل ما يتقسم، وهو أول اللي بيتنقل مع خانات التوقيع.
     */
    static Part summary(List<PdfDocument.SummaryLine> lines, Frame frame) throws IOException, ReportException {
        PdfStyle style = frame.style();
        float width = frame.width();
        // عمود القيمة بعرض أطول قيمة فيه، فالرقم ما يلتفش على سطرين — بين 30% و55% من العرض.
        float widestValue = 0;
        for (PdfDocument.SummaryLine line : lines) {
            float size = style.bodySize() + (line.total() ? 2f : 0f);
            String value = Typesetter.clean(line.value()).replace('\n', ' ');
            widestValue = Math.max(widestValue, frame.text().measure(value, value, line.total(), size));
        }
        float valueWidth = Math.clamp(widestValue + 2 * PAD_X + SLACK + 8, width * 0.30f, width * 0.55f);
        PdfTable table = PdfTable.create().withoutHeader().totalSizeBoost(2f)
                .column("", width - valueWidth, Align.START)
                .column("", valueWidth, Align.CENTER);
        for (PdfDocument.SummaryLine line : lines) {
            if (line.total()) {
                table.totals(line.label(), line.value());
            } else {
                table.row(line.label(), line.value());
            }
        }
        if (lines.stream().anyMatch(PdfDocument.SummaryLine::negativeInRed)) {
            table.cellStyle((row, column, text) -> column == 1 && lines.get(row).negativeInRed()
                    && PdfTable.negative(text) ? CellStyle.color(CellStyle.RED) : CellStyle.PLAIN);
        }
        TablePart rows = new TablePart(table, frame);
        // بمقاسات الصف الفعلية: الحجز بالمقاس العادي لصفوف مضغوطة بيودّي الملخص صفحة جديدة من غير داعي.
        float estimate = lines.size() * rowHeight(frame, style.bodySize()) + 4;
        return new Part() {
            @Override
            public float gapBefore() {
                return Parts.BLOCK_GAP;
            }

            @Override
            public Keep keep() {
                return Keep.whole(estimate);
            }

            @Override
            public Pieces pieces() {
                return rows.pieces();
            }

            @Override
            public Join join() {
                return Join.LEAD;
            }

            @Override
            public boolean keepsTheTextUnder() {
                return true;
            }
        };
    }

    @Override
    public float gapBefore() {
        return Parts.BLOCK_GAP;
    }

    /** الرأس اللي بيتكرر في أول كل صفحة الجدول بيكمل عليها؛ جدول بلا صفوف رأسه قطعته الوحيدة. */
    @Override
    public Piece header() {
        return table.rows().isEmpty() ? null : repeated;
    }

    /**
     * الرأس اللي بيترسم مرة لو أطول من تلت صفحة، والصفوف بالترتيب. جدول بلا صفوف رأسه بيترسم برضه، عشان
     * الورقة تقول إن الجدول فاضي.
     */
    @Override
    public Pieces pieces() {
        if (table.rows().isEmpty()) {
            Piece header = repeated != null ? whole(repeated) : once;
            return Pieces.of(header == null ? List.of() : List.of(header));
        }
        Iterator<PdfTable.Row> rows = table.rows().iterator();
        return new Pieces() {
            private boolean headerLeft = once != null;
            /** ترتيب الصف بين الصفوف العادية، للتظليل المتبادل. */
            private int index;
            /** الصف الجاي لو اتقرا عشان نعرف هل بيتنقل مع اللي قبله. */
            private PdfTable.Row ahead;

            @Override
            public Piece next() throws IOException, ReportException {
                if (headerLeft) {
                    headerLeft = false;
                    return once;
                }
                PdfTable.Row row = take();
                if (row == null) {
                    return null;
                }
                // الإجمالي الفرعي قطعة واحدة مع الصف اللي فوقه، فما بينزلش لوحده في أول صفحة.
                Piece piece = piece(row);
                for (PdfTable.Row following = take(); following != null; following = take()) {
                    if (!following.withPrevious()) {
                        ahead = following;
                        break;
                    }
                    piece = new Together(piece, piece(following));
                }
                return piece;
            }

            private PdfTable.Row take() {
                PdfTable.Row row = ahead != null ? ahead : rows.hasNext() ? rows.next() : null;
                ahead = null;
                return row;
            }

            private Piece piece(PdfTable.Row row) throws IOException, ReportException {
                float bodySize = frame.style().bodySize();
                float size = (row.total() ? totalSize(table, frame) : bodySize) * scale;
                boolean striped = frame.style().stripes() && index % 2 == 1;
                if (!row.total()) {
                    index++;
                }
                RowKind kind = row.grand() ? RowKind.GRAND : row.total() ? RowKind.TOTAL : RowKind.NORMAL;
                // الصف اللي تحته سطور خطه تحت سطوره.
                Row drawn = new Row(layout(row.cells(), row, row.total(), size), kind,
                        striped, !row.joinNext() && row.details().isEmpty());
                return row.details().isEmpty() ? drawn : new WithDetails(drawn, details(row));
            }
        };
    }

    /**
     * قطعتين ورا بعض بيتنقلوا مع بعض: آخر صف في مجموعة وإجماليها الفرعي. لو الاتنين أطول من صفحة بيتقسموا على
     * سطورهم، وآخر سطر في الصف بينزل مع الإجمالي لو الإجمالي ما كفّاهوش الباقي.
     */
    private record Together(Piece above, Piece below) implements Piece {

        @Override
        public float height() {
            return above.height() + below.height();
        }

        @Override
        public void draw(Canvas canvas, float top) throws IOException {
            above.draw(canvas, top);
            below.draw(canvas, top - above.height());
        }

        private int aboveLines() {
            return Math.max(1, above.lineCount());
        }

        @Override
        public int lineCount() {
            return aboveLines() + Math.max(1, below.lineCount());
        }

        @Override
        public int fitting(float room) {
            if (room < above.height()) {
                return Math.min(above.fitting(room), aboveLines() - 1);
            }
            int below = this.below.fitting(room - above.height());
            if (below >= Math.max(1, this.below.lineCount())) {
                return lineCount();
            }
            // صف بسطوره تحت عنوان مجموعة: بيتقسم بين سطوره (هو بيضمن إن الصف ما يفضلش من غير سطر)، والعنوان
            // فوقه في نفس الصفحة. كان بيرجع زي الإجمالي الفرعي، فالعنوان كان بيترسم لوحده في صفحة.
            if (below >= 1 && this.below instanceof WithDetails) {
                return aboveLines() + below;
            }
            return aboveLines() - 1;
        }

        @Override
        public Piece slice(int from, int to) {
            int split = aboveLines();
            if (to <= split) {
                return part(above, from, to, split);
            }
            if (from >= split) {
                return part(below, from - split, to - split, lineCount() - split);
            }
            return new Together(part(above, from, split, split), part(below, 0, to - split, lineCount() - split));
        }

        /** القطعة كلها زي ما هي لو السطور كلها منها، فالصف اللي ما اتقسمش بيترسم زي الأول بالظبط. */
        private static Piece part(Piece piece, int from, int to, int lines) {
            return from == 0 && to >= lines ? piece : piece.slice(from, to);
        }
    }

    /** الرأس قطعة واحدة ما بتتقسمش: رأس جدول فاضي بيترسم كله في مكان واحد. */
    private static Piece whole(Piece piece) {
        return new Piece() {
            @Override
            public float height() {
                return piece.height();
            }

            @Override
            public void draw(Canvas canvas, float top) throws IOException {
                piece.draw(canvas, top);
            }
        };
    }

    private static String[] headers(PdfTable table) {
        return table.columns().stream().map(PdfTable.Column::header).toArray(String[]::new);
    }

    private static String[] detailHeaders(PdfTable table) {
        return table.detailColumns().stream().map(PdfTable.Column::header).toArray(String[]::new);
    }

    private static float[] weights(PdfTable table) {
        List<PdfTable.Column> columns = table.columns();
        float[] weights = new float[columns.size()];
        for (int i = 0; i < weights.length; i++) {
            weights[i] = columns.get(i).weight();
        }
        return weights;
    }

    /**
     * أطول كلمة في كل عمود بالخط والحجم اللي هتترسم بيهم في خط المستند، من غير الحشوة.
     *
     * @param headers هل كلمات العناوين محسوبة معاها
     */
    private static float[] widestWords(PdfTable table, Frame frame, boolean headers)
            throws IOException, ReportException {
        float[] words = new float[table.columns().size()];
        float bodySize = frame.style().bodySize();
        float totalSize = totalSize(table, frame);
        if (headers && table.headerShown()) {
            widen(words, headers(table), true, frame.style().headerSize(), frame);
        }
        for (PdfTable.Row row : table.rows()) {
            // صف بعرض الجدول كله ما بيوسّعش عمود: نصه مش في خانة.
            if (!row.across()) {
                String[] cells = row.cells();
                if (row.span() > 1) {
                    // الخلية اللي بتغطي كذا عمود ما بتوسّعش أولهم: بتلتف على عرضهم كلهم.
                    cells = cells.clone();
                    cells[0] = "";
                }
                widen(words, cells, bolds(table, row), row.total() ? totalSize : bodySize, frame);
            }
        }
        return words;
    }

    /**
     * العرض اللي يكفي أطول نص في كل عمود كلام على سطرين، من غير الحشوة، ومش أقل من أطول كلمة فيه ({@code words}).
     * عمود الأرقام ({@link Align#END}) بياخد أطول كلمة بس: الرقم ما بيتلفش.
     *
     * <p>السطرين بيتحسبوا من غير تجربة كل مكان كسر: السطر اللي فيه نص النص بيتكسر قبل الكلمة اللي في النص أو بعدها،
     * فأطول السطرين مش أكتر من نص عرض النص زائد نص أطول كلمة. والعرض ده مش أكتر من {@link #COMFORT_SHARE} من الصفحة:
     * عمود ملاحظات طويلة ما يكلش الجدول.</p>
     */
    private static float[] twoLineWidths(PdfTable table, Frame frame, float[] words)
            throws IOException, ReportException {
        float[] wanted = words.clone();
        List<PdfTable.Column> columns = table.columns();
        float bodySize = frame.style().bodySize();
        float cap = frame.width() * COMFORT_SHARE;
        for (PdfTable.Row row : table.rows()) {
            if (row.across() || row.total()) {
                continue;
            }
            String[] cells = row.cells();
            boolean[] bold = bolds(table, row);
            for (int i = row.span() > 1 ? 1 : 0; i < Math.min(cells.length, wanted.length); i++) {
                if (columns.get(i).align() == Align.END || cells[i] == null || cells[i].isBlank()) {
                    continue;
                }
                float whole = 0;
                for (String hard : cells[i].split("\n")) {
                    whole = Math.max(whole, frame.text().measure(hard, cells[i], bold[i], bodySize));
                }
                float twoLines = Math.min((whole + words[i]) / 2, cap);
                wanted[i] = Math.max(wanted[i], twoLines);
            }
        }
        return wanted;
    }

    /**
     * أضيق عرض لكل عمود بخط الجدول ده: أطول كلمة فيه بالنسبة {@code scale} وحشوة خليته، بحد أقصى نص عرض الجدول. عرض
     * الكلمة بيتناسب مع حجم الخط، فالقياس مرة واحدة بيكفي لكل نسبة.
     */
    static float[] narrowest(float[] words, float scale, float width) {
        // الكلمة اللي اتقاست بالحجم الكامل ومضروبة في النسبة ممكن تطلع أضيق بكسر من نقطة من نفس الكلمة متقاسة بالحجم
        // الصغير، فتتلف على سطرين؛ نص نقطة زيادة بتكفي، وللجدول اللي ما صغرش ولا حاجة.
        float room = (scale < 1f ? SHRUNK_ROOM : 0f) + ROUNDING_ROOM;
        float[] narrowest = new float[words.length];
        for (int i = 0; i < words.length; i++) {
            if (words[i] > 0) {
                narrowest[i] = Math.min(words[i] * scale + 2 * PAD_X + SLACK + room, width / 2);
            }
        }
        return narrowest;
    }

    /**
     * أضيق عرض لكل عمود لما الصفحة ما تكفيش كلام الخلايا ومعاه عنوان العمود الفاضي كامل: العمود الفاضي بيطلب مكان حرف
     * من عنوانه، والعنوان بيتكسر في عموده. واللي يفضل من السطر بيتقسم بالأوزان ({@link ColumnFit})، فبياخد أكتر من حرف
     * لو فيه مكان.
     *
     * <p>والرقم ما بيتكسرش عشان عنوان: طول ما كلام الخلايا كامل من غير الأعمدة الفاضية، مالهاش غير اللي يفضل بعده، ولو
     * أقل من حرف. الخلايا اللي ما بتتسعش أصلًا بتتقسم عليها الصفحة هي والأعمدة الفاضية.</p>
     *
     * @param words  أطول كلمة في كل عمود بالعناوين
     * @param letter مكان حرف واحد من العنوان: حجم خطه
     */
    static float[] cellsFirst(float[] cells, float[] words, float letter, float scale, float width) {
        float[] letters = new float[cells.length];
        for (int i = 0; i < letters.length; i++) {
            letters[i] = cells[i] > 0 ? 0 : Math.min(words[i], letter);
        }
        float[] headings = narrowest(letters, scale, width);
        float asked = total(headings);
        float[] narrowest = narrowest(cells, scale, width);
        float needed = total(narrowest);
        float left = width - needed;
        if (asked <= 0) {
            return narrowest;
        }
        float widest = 0;
        for (float column : narrowest) {
            widest = Math.max(widest, column);
        }
        // الناقص على أعرض عمود جوه الهامش الزيادة بتاعه ({@link #SHRUNK_ROOM}): كلامه لسه كامل.
        boolean whole = left >= 0 || scale < 1f && widest * -left / needed <= SHRUNK_ROOM;
        float share = whole ? Math.min(1f, Math.max(left, ROUNDING_ROOM) / asked) : 1f;
        for (int i = 0; i < narrowest.length; i++) {
            narrowest[i] += headings[i] * share;
        }
        return narrowest;
    }

    /**
     * النسبة اللي خط الجدول بيصغر لها عشان أطول كلمة في كل عمود تتسع على الصفحة: 1 لو واسعة من غير تصغير، وإلا أكبر
     * نسبة بتكفي، مش أقل من {@code smallest} (عشان ما ينزلش خط عن {@link PdfStyle#MIN_FONT_SIZE}).
     *
     * <p>من غيرها الجدول العريض كان بيتقسّم بنسبة أضيق عروضه ({@link ColumnFit})، فالكلمة والرقم بيتكسروا في نصهم:
     * «187,450» في سطر و«.25» تحته، رقم بيتقري غلط. اتلاقت في أول برنامج نقل قوائمه للمكتبة: جرد بستة عشر عمود، ومصفوفة
     * مصروفات بشهور السنة وسطر إجمالي عريض، على A4 بالعرض. لو حتى أصغر نسبة ما كفّتش، العروض بتتقسم زي الأول.</p>
     */
    static float fittingScale(float[] words, float width, float smallest) {
        if (total(narrowest(words, 1f, width)) <= width) {
            return 1f;
        }
        float low = Math.min(1f, smallest);
        if (total(narrowest(words, low, width)) > width) {
            return low;
        }
        float high = 1f;
        for (int step = 0; step < 24; step++) {
            float middle = (low + high) / 2;
            if (total(narrowest(words, middle, width)) <= width) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return low;
    }

    private static float total(float[] values) {
        float sum = 0;
        for (float value : values) {
            sum += value;
        }
        return sum;
    }

    /**
     * حجم خط صف الإجمالي: {@link PdfOptions#withTotalsFontSize} لو اتحدد (في الجداول، مش الملخص اللي ليه حجمه)، وإلا خط
     * الصفوف وزيادة الجدول.
     */
    private static float totalSize(PdfTable table, Frame frame) {
        float body = frame.style().bodySize();
        return frame.totalsSize() > 0 && table.totalSizeBoost() == 0 ? frame.totalsSize()
                : body + table.totalSizeBoost();
    }

    /** خط كل خلية في الصف: عريض في الإجمالي، إلا لو قاعدة {@link PdfTable#cellStyle} قالت غير كده. */
    private static boolean[] bolds(PdfTable table, PdfTable.Row row) {
        boolean[] bold = new boolean[row.cells().length];
        for (int i = 0; i < bold.length; i++) {
            bold[i] = table.styleOf(row, i).boldOr(row.total());
        }
        return bold;
    }

    private static void widen(float[] narrowest, String[] cells, boolean bold, float size, Frame frame)
            throws IOException, ReportException {
        boolean[] all = new boolean[cells.length];
        java.util.Arrays.fill(all, bold);
        widen(narrowest, cells, all, size, frame);
    }

    /** يرفع أطول كلمة في كل عمود لأطول كلمة في خليته من الصف ده. */
    private static void widen(float[] words, String[] cells, boolean[] bold, float size, Frame frame)
            throws IOException, ReportException {
        for (int i = 0; i < Math.min(cells.length, words.length); i++) {
            words[i] = Math.max(words[i], frame.text().widestWord(cells[i], bold[i], size));
        }
    }

    /** @param source صف البيانات عشان شكل خلاياه، أو {@code null} للرأس */
    private RowLayout layout(String[] cells, PdfTable.Row source, boolean bold, float size)
            throws IOException, ReportException {
        List<List<Typesetter.Line>> lines = new ArrayList<>(cells.length);
        int[] colors = new int[cells.length];
        int tallest = 1;
        boolean across = source != null && source.across();
        int span = source == null ? 1 : source.span();
        float whole = 0;
        for (float width : widths) {
            whole += width;
        }
        float spanned = 0;
        for (int i = 0; i < span; i++) {
            spanned += widths[i];
        }
        for (int i = 0; i < cells.length; i++) {
            CellStyle style = source == null ? CellStyle.PLAIN : table.styleOf(source, i);
            colors[i] = style.colorOr(-1);
            float room = across && i == 0 ? whole : i == 0 ? spanned : widths[i];
            float text = room - 2 * PAD_X - SLACK;
            if (source == null && text <= 0) {
                // عمود أضيق من حشوته: صفر معناه «من غير كسر» ({@link Typesetter#wrap})، فالعنوان كان بيترسم كله فوق
                // الأعمدة اللي جنبه.
                text = room;
            }
            List<Typesetter.Line> cell = frame.text().wrap(cells[i], style.boldOr(bold), size, text);
            tallest = Math.max(tallest, cell.size());
            lines.add(cell);
        }
        return new RowLayout(lines, tallest * size * leading + 2 * padY, size, false, colors, across, span);
    }

    /** صف واحد: بيترسم كله في مكانه، أو بيتقسم على سطوره لو أطول من صفحة كاملة. */
    private final class Row implements Piece {

        private final RowLayout row;
        private final RowKind kind;
        private final boolean striped;
        /** خط تحت الصف (من غير شبكة)؛ لأ للصف المربوط باللي بعده. */
        private final boolean ruleBelow;

        Row(RowLayout row, RowKind kind, boolean striped) {
            this(row, kind, striped, true);
        }

        Row(RowLayout row, RowKind kind, boolean striped, boolean ruleBelow) {
            this.row = row;
            this.kind = kind;
            this.striped = striped;
            this.ruleBelow = ruleBelow;
        }

        @Override
        public float height() {
            return row.height();
        }

        /** عدد سطور أطول خلية في الصف. */
        @Override
        public int lineCount() {
            int tallest = 0;
            for (List<Typesetter.Line> cell : row.cells()) {
                tallest = Math.max(tallest, cell.size());
            }
            return tallest;
        }

        @Override
        public int fitting(float room) {
            return (int) ((room - 2 * padY) / (row.size() * leading));
        }

        /** السطور من {@code from} لحد {@code to} من كل خلية: جزء من صف اتقسّم على صفحتين، سطوره من أعلاه. */
        @Override
        public Piece slice(int from, int to) {
            List<List<Typesetter.Line>> cells = new ArrayList<>(row.cells().size());
            int tallest = 1;
            for (List<Typesetter.Line> cell : row.cells()) {
                List<Typesetter.Line> part = from >= cell.size() ? List.of()
                        : cell.subList(from, Math.min(to, cell.size()));
                tallest = Math.max(tallest, part.size());
                cells.add(part);
            }
            return new Row(new RowLayout(cells, tallest * row.size() * leading + 2 * padY, row.size(), true,
                    row.colors(), row.across(), row.span()), kind,
                    striped, ruleBelow);
        }

        @Override
        public void draw(Canvas canvas, float top) throws IOException {
            PdfStyle style = frame.style();
            List<PdfTable.Column> columns = table.columns();
            float tableLeft = frame.rtl() ? x[x.length - 1] : x[0];
            float tableWidth = 0;
            for (float w : widths) {
                tableWidth += w;
            }
            float height = row.height();
            float leading = row.size() * TablePart.this.leading;

            int fill = switch (kind) {
                case HEADER -> style.headerFill();
                case TOTAL, GRAND -> style.totalsFill();
                case NORMAL -> striped ? style.stripeFill() : PdfStyle.WHITE;
            };
            if (fill != PdfStyle.WHITE) {
                canvas.fillColor(fill);
                canvas.rect(tableLeft, top - height, tableWidth, height);
                canvas.fill();
            }

            int color = switch (kind) {
                case HEADER -> style.headerText();
                case TOTAL, GRAND -> style.totalsText();
                case NORMAL -> style.textColor();
            };
            int span = row.span();
            float spanLeft = frame.rtl() ? x[span - 1] : x[0];
            float spanWidth = 0;
            for (int i = 0; i < span; i++) {
                spanWidth += widths[i];
            }
            for (int i = 0; i < row.cells().size(); i++) {
                List<Typesetter.Line> lines = row.cells().get(i);
                if (row.across() && i > 0) {
                    break;
                }
                if (i > 0 && i < span) {
                    continue;
                }
                boolean spanning = i == 0 && span > 1;
                Canvas.Side side = kind == RowKind.HEADER ? Canvas.Side.CENTER
                        : frame.side(row.across() || spanning ? Align.START : columns.get(i).align());
                // الخلية الأقصر من صفها بتتوسّط رأسيًا — إلا في صف اتقسّم على صفحتين، سطوره بتكمل من أعلاه.
                float firstTop = row.split() ? top - padY
                        : top - padY - (height - 2 * padY - lines.size() * leading) / 2;
                int cellColor = row.colors()[i] >= 0 ? row.colors()[i] : color;
                for (int k = 0; k < lines.size(); k++) {
                    canvas.text(lines.get(k), row.size(), cellColor,
                            (row.across() ? tableLeft : spanning ? spanLeft : x[i]) + PAD_X,
                            (row.across() ? tableWidth : spanning ? spanWidth : widths[i]) - 2 * PAD_X, side,
                            firstTop - k * leading - row.size() * BASELINE);
                }
            }

            if (style.grid()) {
                canvas.strokeColor(style.ruleColor());
                canvas.lineWidth(GRID_WIDTH);
                if (row.across()) {
                    canvas.rect(tableLeft, top - height, tableWidth, height);
                } else if (span > 1) {
                    canvas.rect(spanLeft, top - height, spanWidth, height);
                }
                for (int i = span > 1 ? span : 0; i < widths.length && !row.across(); i++) {
                    canvas.rect(x[i], top - height, widths[i], height);
                }
                canvas.stroke();
            } else if (ruleBelow) {
                canvas.rule(tableLeft, tableLeft + tableWidth, top - height, style.ruleColor(), GRID_WIDTH);
            }
            // بلا تعبئة (توفير الحبر): الرأس بخط سميك تحته، والإجمالي بخطين فوقه وتحته.
            if (fill == PdfStyle.WHITE && kind != RowKind.NORMAL) {
                canvas.rule(tableLeft, tableLeft + tableWidth, top - height, color, 1.2f);
                if (kind == RowKind.TOTAL || kind == RowKind.GRAND) {
                    canvas.rule(tableLeft, tableLeft + tableWidth, top, color, 1.2f);
                }
            }
            // الإجمالي الكلي تحت إجماليات فرعية بنفس شكلها: خط سميك فوقه وخطين تحته (بلا تعبئة الخطوط دي موجودة
            // أصلًا، فبيتزوّد الخط التاني بس).
            if (kind == RowKind.GRAND) {
                if (fill != PdfStyle.WHITE) {
                    canvas.rule(tableLeft, tableLeft + tableWidth, top, color, 1.2f);
                    canvas.rule(tableLeft, tableLeft + tableWidth, top - height, color, GRAND_RULE);
                }
                canvas.rule(tableLeft, tableLeft + tableWidth, top - height + GRAND_GAP, color, GRAND_RULE);
            }
        }
    }

    // ===================== سطور المستند تحت صفه =====================

    /** سطور الصف بعناوينها، والعنوان الأول اسم المستند لو اتحدد. */
    private Details details(PdfTable.Row row) throws IOException, ReportException {
        String[] headings = detailHeaders(table);
        if (!row.detailTitle().isBlank()) {
            headings[0] = row.detailTitle();
        }
        List<DetailLine> lines = new ArrayList<>(row.details().size());
        for (String[] line : row.details()) {
            lines.add(detailLine(line, false));
        }
        return new Details(detailLine(headings, true), lines);
    }

    private DetailLine detailLine(String[] cells, boolean bold) throws IOException, ReportException {
        List<List<Typesetter.Line>> lines = new ArrayList<>(cells.length);
        int tallest = 1;
        for (int i = 0; i < cells.length; i++) {
            List<Typesetter.Line> cell = frame.text().wrap(cells[i], bold, detailSize,
                    detailWidths[i] - 2 * DETAIL_PAD_X - SLACK);
            tallest = Math.max(tallest, cell.size());
            lines.add(cell);
        }
        return new DetailLine(lines, tallest * detailSize * leading + 2 * DETAIL_PAD_Y);
    }

    /**
     * الصف وسطوره قطعة واحدة: بيتنقلوا مع بعض لصفحة جديدة لو صفحة تكفيهم، والأطول من صفحة بيتقسم بين سطوره،
     * والصف ما بيفضلش لوحده من غير ولا سطر تحته. السطر الأول من القطعة هو الصف نفسه.
     */
    private record WithDetails(Piece row, Details details) implements Piece {

        @Override
        public float height() {
            return row.height() + details.height();
        }

        @Override
        public void draw(Canvas canvas, float top) throws IOException {
            row.draw(canvas, top);
            details.draw(canvas, top - row.height());
        }

        @Override
        public int lineCount() {
            return 1 + details.lineCount();
        }

        @Override
        public int fitting(float room) {
            if (room < row.height()) {
                return 0;
            }
            int lines = details.fitting(room - row.height());
            return lines < 1 ? 0 : 1 + lines;
        }

        @Override
        public Piece slice(int from, int to) {
            if (from == 0) {
                return new WithDetails(row, details.slice(0, Math.max(0, to - 1)));
            }
            return details.slice(from - 1, to - 1);
        }
    }

    /**
     * سطور الصف: عناوينها، وسطورها، داخلة من بداية الصف وراها شريط بلون رأس الجدول على ظل فاتح منه (الشريط
     * لوحده في توفير الحبر). الجزء اللي بيكمل على صفحة تانية بيبدأ بالعناوين تاني، وأولها اسم المستند.
     */
    private final class Details implements Piece {

        private final DetailLine header;
        private final List<DetailLine> lines;

        Details(DetailLine header, List<DetailLine> lines) {
            this.header = header;
            this.lines = lines;
        }

        private float linesHeight() {
            float sum = 0;
            for (DetailLine line : lines) {
                sum += line.height();
            }
            return sum;
        }

        @Override
        public float height() {
            return DETAIL_TOP + header.height() + linesHeight() + DETAIL_BOTTOM + DETAIL_GAP;
        }

        @Override
        public int lineCount() {
            return Math.max(1, lines.size());
        }

        @Override
        public int fitting(float room) {
            float used = DETAIL_TOP + header.height() + DETAIL_BOTTOM + DETAIL_GAP;
            int count = 0;
            for (DetailLine line : lines) {
                if (used + line.height() > room) {
                    break;
                }
                used += line.height();
                count++;
            }
            return count;
        }

        @Override
        public Details slice(int from, int to) {
            int end = Math.min(to, lines.size());
            return new Details(header, from >= end ? List.of() : lines.subList(from, end));
        }

        @Override
        public void draw(Canvas canvas, float top) throws IOException {
            PdfStyle style = frame.style();
            float tableWidth = total(widths);
            float tableLeft = frame.rtl() ? x[x.length - 1] : x[0];
            float tableRight = tableLeft + tableWidth;
            float blockLeft = frame.rtl() ? tableLeft + DETAIL_END : tableLeft + DETAIL_INDENT;
            float blockRight = frame.rtl() ? tableRight - DETAIL_INDENT : tableRight - DETAIL_END;
            float block = DETAIL_TOP + header.height() + linesHeight() + DETAIL_BOTTOM;

            if (style.totalsFill() != PdfStyle.WHITE) {
                canvas.fillColor(PdfStyle.mix(style.totalsFill(), PdfStyle.WHITE, 0.6f));
                canvas.rect(blockLeft, top - block, blockRight - blockLeft, block);
                canvas.fill();
            }
            canvas.fillColor(style.headerFill() != PdfStyle.WHITE ? style.headerFill() : style.totalsText());
            canvas.rect(frame.rtl() ? blockRight - DETAIL_BAR : blockLeft, top - block, DETAIL_BAR, block);
            canvas.fill();

            float y = top - DETAIL_TOP;
            drawLine(canvas, header, y, true);
            y -= header.height();
            float innerLeft = frame.rtl() ? detailX[detailX.length - 1] : detailX[0];
            float innerRight = innerLeft + total(detailWidths);
            canvas.rule(innerLeft, innerRight, y, style.ruleColor(), GRID_WIDTH);
            for (DetailLine line : lines) {
                drawLine(canvas, line, y, false);
                y -= line.height();
            }

            float height = height();
            if (style.grid()) {
                canvas.strokeColor(style.ruleColor());
                canvas.lineWidth(GRID_WIDTH);
                canvas.rect(tableLeft, top - height, tableWidth, height);
                canvas.stroke();
            } else {
                canvas.rule(tableLeft, tableRight, top - height, style.ruleColor(), GRID_WIDTH);
            }
        }

        /**
         * العناوين بخط عريض، أولها بلون نص الإجمالي وباقيها باهتة؛ والسطور بلون أهدى من الصفوف: لون النص وفيه شوية
         * من لون رأس الجدول. كانت بلون التمييز، وده بيبقى لون المحل نفسه (أزرق فاتح) لما الشكل يحدد اللون الأساسي.
         */
        private void drawLine(Canvas canvas, DetailLine line, float top, boolean heading) throws IOException {
            PdfStyle style = frame.style();
            List<PdfTable.Column> columns = table.detailColumns();
            float leading = detailSize * TablePart.this.leading;
            int lineColor = PdfStyle.mix(style.textColor(), style.headerFill(), LINE_TINT);
            for (int i = 0; i < line.cells().size(); i++) {
                int color = !heading ? lineColor : i == 0 ? style.totalsText() : style.mutedColor();
                List<Typesetter.Line> cell = line.cells().get(i);
                float firstTop = top - DETAIL_PAD_Y - (line.height() - 2 * DETAIL_PAD_Y - cell.size() * leading) / 2;
                for (int k = 0; k < cell.size(); k++) {
                    canvas.text(cell.get(k), detailSize, color, detailX[i] + DETAIL_PAD_X,
                            detailWidths[i] - 2 * DETAIL_PAD_X, frame.side(columns.get(i).align()),
                            firstTop - k * leading - detailSize * BASELINE);
                }
            }
        }
    }
}
