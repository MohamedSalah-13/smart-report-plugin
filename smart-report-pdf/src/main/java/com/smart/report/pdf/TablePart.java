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
    private static final float GRID_WIDTH = 0.5f;
    /** خطّي الإجمالي الكلي تحت إجماليات فرعية: سُمك كل خط والمسافة بينهم. */
    private static final float GRAND_RULE = 0.6f;
    private static final float GRAND_GAP = 1.8f;

    /** {@code GRAND}: الإجمالي الكلي تحت إجماليات فرعية ({@link PdfTable#grandTotal}). */
    private enum RowKind { HEADER, NORMAL, TOTAL, GRAND }

    /** صف جدول اتقاس: سطور كل خلية وارتفاع الصف. */
    /** @param colors لون كل خلية، أو -1 = لون الصف */
    private record RowLayout(List<List<Typesetter.Line>> cells, float height, float size, boolean split, int[] colors, boolean across) {
    }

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
        float scale = fittingScale(words, frame.width(), floor);
        if (total(narrowest(words, scale, frame.width())) > frame.width()) {
            // حتى بأصغر خط ما اتسعش بكلمات العناوين كاملة: العنوان يتكسر قبل الرقم. كلمة عنوان مكسورة شكلها وحش، ورقم
            // مكسور بيتقري غلط.
            scale = fittingScale(cells, frame.width(), floor);
            words = cells;
        }
        this.scale = scale;
        this.widths = ColumnFit.fit(weights(table), narrowest(words, scale, frame.width()), frame.width());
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
                return new Row(layout(row.cells(), row, row.total(), size), kind,
                        striped, !row.joinNext());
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
            return below >= Math.max(1, this.below.lineCount()) ? lineCount() : aboveLines() - 1;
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
                widen(words, row.cells(), bolds(table, row), row.total() ? totalSize : bodySize, frame);
            }
        }
        return words;
    }

    /**
     * أضيق عرض لكل عمود بخط الجدول ده: أطول كلمة فيه بالنسبة {@code scale} وحشوة خليته، بحد أقصى نص عرض الجدول. عرض
     * الكلمة بيتناسب مع حجم الخط، فالقياس مرة واحدة بيكفي لكل نسبة.
     */
    static float[] narrowest(float[] words, float scale, float width) {
        // الكلمة اللي اتقاست بالحجم الكامل ومضروبة في النسبة ممكن تطلع أضيق بكسر من نقطة من نفس الكلمة متقاسة بالحجم
        // الصغير، فتتلف على سطرين؛ نص نقطة زيادة بتكفي، وللجدول اللي ما صغرش ولا حاجة.
        float room = scale < 1f ? SHRUNK_ROOM : 0f;
        float[] narrowest = new float[words.length];
        for (int i = 0; i < words.length; i++) {
            if (words[i] > 0) {
                narrowest[i] = Math.min(words[i] * scale + 2 * PAD_X + SLACK + room, width / 2);
            }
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
        float whole = 0;
        for (float width : widths) {
            whole += width;
        }
        for (int i = 0; i < cells.length; i++) {
            CellStyle style = source == null ? CellStyle.PLAIN : table.styleOf(source, i);
            colors[i] = style.colorOr(-1);
            List<Typesetter.Line> cell = frame.text().wrap(cells[i], style.boldOr(bold), size,
                    (across && i == 0 ? whole : widths[i]) - 2 * PAD_X - SLACK);
            tallest = Math.max(tallest, cell.size());
            lines.add(cell);
        }
        return new RowLayout(lines, tallest * size * leading + 2 * padY, size, false, colors, across);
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
                    row.colors(), row.across()), kind,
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
            for (int i = 0; i < row.cells().size(); i++) {
                List<Typesetter.Line> lines = row.cells().get(i);
                if (row.across() && i > 0) {
                    break;
                }
                Canvas.Side side = kind == RowKind.HEADER ? Canvas.Side.CENTER
                        : frame.side(row.across() ? Align.START : columns.get(i).align());
                // الخلية الأقصر من صفها بتتوسّط رأسيًا — إلا في صف اتقسّم على صفحتين، سطوره بتكمل من أعلاه.
                float firstTop = row.split() ? top - padY
                        : top - padY - (height - 2 * padY - lines.size() * leading) / 2;
                int cellColor = row.colors()[i] >= 0 ? row.colors()[i] : color;
                for (int k = 0; k < lines.size(); k++) {
                    canvas.text(lines.get(k), row.size(), cellColor,
                            (row.across() ? tableLeft : x[i]) + PAD_X,
                            (row.across() ? tableWidth : widths[i]) - 2 * PAD_X, side,
                            firstTop - k * leading - row.size() * BASELINE);
                }
            }

            if (style.grid()) {
                canvas.strokeColor(style.ruleColor());
                canvas.lineWidth(GRID_WIDTH);
                if (row.across()) {
                    canvas.rect(tableLeft, top - height, tableWidth, height);
                }
                for (int i = 0; i < widths.length && !row.across(); i++) {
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
}
