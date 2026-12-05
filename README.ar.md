<div dir="rtl">

# Smart Report Plugin

![CI](https://github.com/MohamedSalah-13/smart-report-plugin/actions/workflows/ci.yml/badge.svg) ![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white) ![JavaFX](https://img.shields.io/badge/JavaFX-21-2E7DAF?logo=java&logoColor=white) ![Apache PDFBox](https://img.shields.io/badge/Apache%20PDFBox-3.0.8-D22128?logo=apache&logoColor=white) ![Apache POI](https://img.shields.io/badge/Apache%20POI-6.0.0-D22128?logo=apache&logoColor=white) ![JasperReports](https://img.shields.io/badge/JasperReports-7.1.1-C2185B) [![Maven Central](https://img.shields.io/maven-central/v/io.github.mohamedsalah-13/smart-report-pdf?logo=apachemaven&color=C71A36)](https://central.sonatype.com/artifact/io.github.mohamedsalah-13/smart-report-pdf) ![License](https://img.shields.io/github/license/MohamedSalah-13/smart-report-plugin)

[English](README.md) | **العربية**

مكتبة جافا للتقارير والطباعة، بتضاف كـ dependency لأي مشروع:

- **مستندات PDF عربية جاهزة للطباعة** على A4 و A5 (طولي وعرضي): ترويسة، عنوان، بيانات، أكتر من جدول بصف إجمالي، ملخص، ترقيم صفحات، رمز QR، باركود — وإرسال مباشر للطابعة. عبر Apache PDFBox (و ZXing core لتشفير رمز QR والباركود).
- **نافذة معاينة JavaFX** جاهزة: الصفحات كما هتتطبع، اختيار الطابعة والمقاس وعدد النسخ، طباعة وحفظ PDF — أو طباعة على طول على آخر طابعة اتختارت، من غير نافذة.
- **PDF أو Excel عام من `List<POJO>`** بدون أي قالب.
- **JasperReports** (قوالب `.jrxml`/`.jasper` مصممة بصريًا): تصدير PDF, XLSX, HTML, أو CSV.

<p align="center"><img src="docs/screenshots/ar/statement-a5.png" alt="كشف حساب على ورقة A5" width="420"></p>

## ما الجديد

### 3.2.3

- **إصلاح:** في الجدول العريض تقريبًا بعرض صفحته، عمود الكلام (اسم الصنف) يأخذ ما يكفي نصه على سطرين، ويصغر خط الجدول قليلًا إن لزم.

### 3.2.2

- **إصلاح:** الرقم أو الكود في عمود جدول محجوز على أضيق عرض له لم يعد ينكسر في منتصفه («20.0» وتحته «0»).

### 3.2.1

- **إصلاح:** العنوان فوق النص الذي قبل خانات التوقيع لم يعد يبقى وحده في آخر الصفحة بينما ينتقل النص والخانات إلى الصفحة التالية.
- **إصلاح:** المبلغ بالحروف تحت الملخص لم يعد يبدأ الصفحة التالية وحده بعيدًا عن الأرقام التي يقولها.

### 3.2.0

- **إضافة:** أجزاء كشف الحساب - رأس فيه الطرف تحت العنوان والفترة قصاده (`head`)، وأرقام مهمة في صناديق (`figure` و`figureTotal`) تحتها سطر صغير (`note`)، ورصيد مرحّل وختامي ممتدان على الأعمدة قبل الرصيد (`rowSpanning` و`totalsSpanning`)، وأصناف كل فاتورة تحت صفها (`detailColumn` و`details`). التفاصيل في [كشف حساب](#كشف-حساب-الرأس-والصناديق-والصفوف-الممتدة-والسطور-head-وfigure-وrowspanning-وdetails).
- **تغيير:** رخصة المكتبة Apache 2.0 بدل MIT. والإصدارات حتى 3.1.0 تبقى بـMIT.
- **إصلاح:** الجملة الختامية (`footer`) لم تعد تقع وحدها في صفحة.

### 3.1.0

- **إضافة:** تقرير مجموعات في جدول واحد - كل فاتورة بأصنافها ومجموعها، وبعدها الإجمالي العام. `PdfTable.rowAcross` يضع عنوان المجموعة بعرض كل الأعمدة، و`subtotal` مجموعها تحتها، و`grandTotal` يقفل الجدول. التفاصيل في [مجموعات في جدول واحد](#مجموعات-في-جدول-واحد-rowacross-وsubtotal-وgrandtotal).

### 3.0.1

- **إصلاح:** الجدول الأعرض من صفحته لم يعد يكسر الرقم في نصه («187,450» في سطر و«.25» تحته). يُكتب بخط أصغر حتى تتسع أطول كلماته، حتى 6 نقاط؛ وبعدها يتكسر العنوان قبل الرقم. والجدول الذي يتسع على صفحته يُرسم كما كان.

### 3.0.0

ثلاثة تغييرات قد توقف برنامجًا مكتوبًا لـ 2.x: اقرأ [الترقية من 2.x](#الترقية-من-2x) قبل الترقية.

- **تغيير:** وحدة `smart-report-jasper` تأتي الآن بـ JasperReports 7.1.1، وفيه إصلاح ثغرتين معروفتين في الإصدار 6: كان ملف `.jasper` مزوَّر يستطيع تشغيل كود خاص به. لكنه لا يقرأ قوالب الإصدار 6، والتقرير الذي لم يُحوَّل قالبه يفشل برسالة تسمّي القالب. حوّل القوالب أولًا كما في [نقل القوالب لـ JasperReports 7](#نقل-القوالب-لـ-jasperreports-7)، وابقَ على 2.12.x حتى تنتهي. باقي الوحدات غير متأثرة.
- **تغيير:** الحرف الذي ليس في أي خط يوقف الـ PDF بدل طباعة `?`. الخطأ يذكر الحرف والنص الذي فيه، ونافذة المعاينة تعرضهما. و`withFailOnMissingGlyphs(false)` يطبع `?` كما كان. التفاصيل في [الخط](#الخط).
- **تغيير:** طريقة كتابة المستند (دقة الطابعة، وPDF/A-3، والخط، والأرقام العربية، وترقيم الصفحات، وحجم النص...) انتقلت من `PdfDocument` إلى `PdfOptions`، والبرنامج يقدر يحددها مرة واحدة لكل مستنداته: `document.options(o -> o.withPrinterDpi(203))`. و`PdfDocument` بقي للمحتوى. التفاصيل في [الخيارات (`PdfOptions`)](#الخيارات-pdfoptions).
- **إصلاح:** المسافة التي لا يعرفها أي خط، والـ tab أو السطر الجديد في اسم صنف الملصق، لم تعد تُطبع `?`؛ والإيموجي في نص عربي لم يعد يُطبع `??`.

الإصدارات الأقدم (2.x وما قبلها) وتفاصيل كل إصدار في [CHANGELOG.md](CHANGELOG.md).

## الوحدات

كل نوع في وحدة Maven لوحده، فالبرنامج اللي بيطبع PDF بس ما يشيلش POI ولا Jasper:

| الوحدة | فيها إيه | بتجيب معاها |
|---|---|---|
| `smart-report-pdf` | `PdfDocument`، `PdfBatch`، `PdfPrinter`، `PdfPages`، وتقرير PDF العام | PDFBox، و ZXing core (رمز QR والباركود) |
| `smart-report-fx` | `PdfPreview`: نافذة المعاينة | `smart-report-pdf`؛ و JavaFX بتاع برنامجك (`provided`) |
| `smart-report-excel` | تقرير Excel العام | Apache POI |
| `smart-report-jasper` | تقارير قوالب Jasper | JasperReports |
| `smart-report-api` | `ReportService` و`ReportRequest` و`AmountInWords` و`ZatcaQr` — بتيجي لوحدها مع أي وحدة فوق | slf4j-api فقط |

## التثبيت

من 3.0.0 المكتبة موجودة على [Maven Central](https://central.sonatype.com/artifact/io.github.mohamedsalah-13/smart-report-pdf)،
وده Maven بيستخدمه من غير أي إعداد:

<div dir="ltr">

```xml
<dependency>
    <groupId>io.github.mohamedsalah-13</groupId>
    <artifactId>smart-report-pdf</artifactId>
    <version>3.2.3</version>
</dependency>
```

</div>

و[JitPack](https://jitpack.io) لسه بيقدّم كل إصدار مباشرة من tags المستودع، ومنها اللي قبل 3.0.0 واللي موجودة عليه
بس. هناك الـ groupId فيه اسم المستودع، والإصدار بالـ `v`:

<div dir="ltr">

```xml
<repositories>
    <repository>
        <id>jitpack.io</id>
        <url>https://jitpack.io</url>
    </repository>
</repositories>

<dependency>
    <groupId>com.github.MohamedSalah-13.smart-report-plugin</groupId>
    <artifactId>smart-report-pdf</artifactId>
    <version>v3.2.3</version>
</dependency>
```

</div>

خد المكتبة من مكان واحد بس، مش من الاتنين: Maven بيشوفهم مكتبتين مختلفتين، وكل class هيبقى موجود مرتين في الـ
classpath. البرنامج اللي على JitPack بينقل لـ Central بإنه يغيّر `groupId` كل وحدات smart-report مرة واحدة ويشيل
الـ `v` من الإصدار؛ ومستودع JitPack يتشال لو مفيش حاجة تانية محتاجاه.

غيّر `artifactId` لـ `smart-report-fx` أو `smart-report-excel` أو `smart-report-jasper` حسب اللي محتاجه.
مبنية بـ Java 21. وحدة `smart-report-fx` موجودة من `v2.1.0`.

> المكتبة بتستخدم `slf4j-api` فقط (بدون implementation)، فلو عايز تشوف الـ logs ضيف backend من اختيارك
> (logback, slf4j-simple, ...) في مشروعك.

### على الـ module path

برنامج له `module-info` يقدر يستخدم المكتبة (v2.12.0 أول إصدار اتفحص بالطريقة دي). الـ jars وحدات تلقائية أسماؤها
`com.smart.report.api` و`.pdf` و`.fx` و`.excel` و`.jasper`:

<div dir="ltr">

```java
module my.program {
    requires com.smart.report.api;
    requires com.smart.report.pdf;
    requires com.smart.report.fx;            // with javafx.controls, if you use the preview and the panes
    requires java.desktop;                   // a page as an image, printing
    requires org.apache.commons.logging;     // PDFBox logs through it
    requires org.slf4j;                      // the library logs through it
}
```

</div>

آخر سطرين لازمين لأن الوحدة التلقائية ما تقدرش تقول هي محتاجة إيه: Commons Logging وSLF4J لهم واصف وحدة حقيقي،
وJava بتحمّل وحدة زي دي بس لما `module-info` يسمّيها. من غيرهم أول مستند بيقع بـ
`NoClassDefFoundError: org/apache/commons/logging/LogFactory`. و`java.sql` مش لازم إلا لو كودك بيستخدمه.

## مستند PDF (`PdfDocument`)

المستند بيتبني جزءًا بعد جزء بالترتيب اللي هيظهر بيه:

<div dir="ltr">

```java
import com.smart.report.pdf.*;

PdfDocument document = PdfDocument.rtl(Paper.A5)            // أو Paper.A4، أو Paper.A4.landscape()
        .letterhead("شركة الصفا لنقل مواد البناء", "القاهرة - ت: 0100 000 0000")
        .title("كشف حساب عربية")
        .subtitle("الفترة: من 2026-11-01 إلى 2026-11-30")
        .field("رقم العربية", "ق ط ع 1234").field("السائق", "أحمد محمد علي")
        .table(t -> t
                .column("التاريخ", 22).column("العدد", 14, Align.CENTER).column("القيمة", 26, Align.CENTER)
                .rows(movements, m -> new String[]{date(m), trips(m), amount(m)})
                .totals("الإجمالى", "12 نقلة", "-7,200.00"))
        .heading("الواصل والتسويات")
        .table(payments)
        .summary("المستحق عن الفترة", "7,200.00")
        .summary("الواصل", "4,000.00")
        .summaryTotal("الباقى", "3,200.00")
        .footer("شكرًا لتعاملكم")
        .signatures("المستلم", "المحاسب", "الختم");          // خانات توقيع، بتفضل مع الملخص اللي فوقها

document.save(Path.of("statement.pdf"));     // ملف
byte[] pdf = document.toBytes();             // أو بايتات
```

</div>

- `PdfDocument.rtl(...)` للعربي و`PdfDocument.ltr(...)` للإنجليزي. الاتجاه بيحدد مكان أول عمود ومحاذاة النص.
- الأعمدة والخلايا بتتكتب **بالترتيب المنطقي**؛ المكتبة هي اللي بتحط أول عمود على اليمين في الصفحة العربية.
- رقم العمود (22، 14، 26) وزنه من عرض الجدول، ومفيش عمود بينزل عن عرض أطول كلمة فيه.
  والجدول اللي أطول كلماته ما تتسعش على الصفحة خطه بيصغر لحد ما تتسع، لحد 6 نقط، فلا كلمة ولا رقم بيتكسر في نصه؛
  وبعد كده كلمة العنوان بتتكسر قبل الرقم.
- النص الأطول من عموده **بيلتف** على أكتر من سطر، ورأس الجدول بيتكرر في كل صفحة، والصفحات بتترقّم ("صفحة 2 من 3") لما المستند يبقى أكتر من صفحة.
- الصف الأطول من صفحة كاملة بيكمل على الصفحة اللي بعدها، وكذلك البيان اللي قيمته أطول من صفحة. ورأس الجدول
  الأطول من تلت الصفحة بيترسم مرة واحدة بدل ما يتكرر في كل صفحة.
- الأرقام السالبة، التواريخ، النسب، وأرقام التليفون بتتقرا زي ما اتكتبت جوّه الجملة العربية.

### مستندات جاهزة: فاتورة، وإيصال، وكشف حساب، وسند

بدل ما تركّب كل مستند من نداءات `PdfDocument`، املا نموذج بنص منسّق ومترجم، والمكتبة بترتّبه (v2.11.0):

<div dir="ltr">

```java
Invoice invoice = Invoice.builder(true)                     // true = عربي
        .letterhead("مؤسسة النور", "ت: 0100 000 0000")
        .title("فاتورة بيع").number("1751").date("2026-11-28 10:30")
        .field("العميل", "أحمد علي")
        .line(InvoiceLine.of("مسمار 10 مم", "12", "2.50", "30.00").withCode("NL-10").withUnit("علبة"))
        .total("الإجمالى", "30.00").total("الضريبة", "4.20").grandTotal("الصافى", "34.20")
        .amountInWords(AmountInWords.arabic(net, AmountInWords.Currency.EGP))
        .shopNote("البضاعة المباعة لا ترد بعد 14 يومًا")
        .code(DocumentCode.DEFAULT.encode(1, 1751))
        .build();

invoice.toPdf(Paper.A4, InvoiceLayout.MODERN);      // ECONOMY (من غير تعبئة)، MODERN (ملوّن)، DETAILED (شبكة كاملة)
invoice.toPdf(Paper.ROLL_80, InvoiceLayout.MODERN); // على اللفة بيبقى إيصال

AccountStatement.builder(true) /* .field، .figure، .line(date, description, debit, credit, balance)، .closing */
        .build().toPdf(Paper.A4);
Voucher.builder(true) /* .title("سند قبض")، .party، .amount، .amountInWords، .purpose، .signatures */
        .build().toPdf(Paper.A5);
```

</div>

- نفس الفاتورة بتتطبع بالطريقتين: على صفحة بالشكل المختار، أو إيصال على لفة 80 أو 58 مم. في الإيصال اسم كل صنف في
  سطر لوحده (بيلتف وما بيصغرش)، وتحته الكمية × السعر وإجمالي السطر؛ والسطرين ما بيتفرقوش.
- `DETAILED` بيزوّد رقم السطر وكود الصنف لو موجود؛ وعمود الوحدة بيظهر في أي شكل لو في سطر ليه وحدة. الفاتورة الطويلة
  بتتقسم على صفحات ورأس الجدول بيتكرر، وجملة المحل في أسفل كل صفحة.
- خصم على سطر واحد: `InvoiceLine.of(...).withDiscount("45.00")` (v2.12.0). على الصفحة عمود بين السعر والإجمالي،
  وبيترسم بس لو في سطر عليه خصم؛ وعلى الإيصال سطر قصير تحت الصنف. و`discountHeader(...)` بيغيّر عنوانه.
- `signatures("المستلم", "البائع")` في باني الفاتورة بيزوّد خانات توقيع تحت الإجمالي وفي صفحته (v2.12.0).
- كشف الحساب بيكتب الرصيد السالب بالأحمر؛ وعلى اللفة كل حركة في سطرين: التاريخ والبيان بعرض اللفة، والمبالغ تحتهم.
- كشف أوسع (v2.12.0): `opening(label, balance)` بيحط رصيد أول المدة أول صف؛ و`extraColumns("بالجنيه")` بيزوّد
  لحد عمودين مبالغ بعد الرصيد، وكل حركة بتاخد قيمها بـ `extras(...)`؛ و`detail(item, quantity, price, total)` بعد
  الحركة بيكتب أصناف مستندها تحتها بلون أهدى، لكشف «بالأصناف». والحركة ما بتفضلش في آخر الصفحة وأصنافها في اللي
  بعدها.
- عرض السعر هو نموذج الفاتورة بعنوانه ومعاه نداءين (v2.12.0): `validity("العرض سارٍ حتى 2026-12-06")` و`terms(...)`،
  وبيتطبعوا تحت الإجمالي. واديله رقم نوع لوحده في `DocumentCode`، عشان عرض سعر متمسوح ما يتاخدش على إنه فاتورة.
- `ShiftReport` (v2.12.0) هو اللي الكاشير بيطبعه آخر الوردية على لفة 80 أو 58 مم: `field` لمين وإمتى، وبعدين
  `section` و`line` و`total` للأرقام، و`notes`، و`signatures` لتقرير Z. كل قيمة في آخر سطرها، فالتاريخ بعد تسمية
  عربية بيفضل بترتيبه.
- قائمة مالية بسطور (v2.12.0)، لقائمة الدخل أو ملخص النقدية: `heading` عنوان قسم بيفضل مع أول سطر فيه، و`subtotal`
  ما بيطلعش لوحده في أول صفحة، و`result` فوقه خط سميك وتحته خطين. والسالب بالأحمر. والسطر اللي عدد مبالغه غلط
  بيترفض باسمه، لأن مبلغ ناقص بيزحزح كل اللي بعده عمود.

  <div dir="ltr">

  ```java
  FinancialStatement.builder(true)
          .title("قائمة الدخل").subtitle("من 2026-01-01 إلى 2026-11-30")
          .columns("البيان", "هذه الفترة", "الفترة السابقة")      // one to three amount columns
          .heading("الإيرادات")
          .row("المبيعات", "120,000.00", "98,000.00")
          .subtotal("صافي المبيعات", "118,000.00", "96,500.00")
          .result("صافي الربح", "106,000.00", "84,500.00")
          .build().toPdf(Paper.A4);
  ```

  </div>
- كل واحد بيرجّع `PdfDocument`، فتقدر تزوّد علامة مائية أو `ReportLook` أو `PdfOptions` قبل `toBytes()`. عناوين الأعمدة
  حسب اللغة وتتغير بـ `headers(...)`.

### التفقيط (`AmountInWords`)

الإجمالي مكتوبًا بالحروف، زي ما بيتكتب في الفاتورة أو الإيصال:

<div dir="ltr">

```java
import com.smart.report.util.AmountInWords;

document.text(AmountInWords.arabic(new BigDecimal("7200"), AmountInWords.Currency.EGP));
// فقط سبعة آلاف ومائتا جنيه لا غير

AmountInWords.arabic(new BigDecimal("1234.50"), AmountInWords.Currency.EGP);
// فقط ألف ومائتان وأربعة وثلاثون جنيهًا وخمسون قرشًا لا غير
AmountInWords.arabicWords(new BigDecimal("0.13"), AmountInWords.Currency.SAR);   // من غير «فقط ... لا غير»
// ثلاث عشرة هللةً

// بالإنجليزي، للفاتورة اللي بلغتين:
AmountInWords.english(new BigDecimal("7200"), AmountInWords.EnglishCurrency.EGP);
// Seven thousand two hundred Egyptian pounds only
AmountInWords.english(new BigDecimal("7200.50"), AmountInWords.EnglishCurrency.EGP);
// Seven thousand two hundred Egyptian pounds and fifty piastres only
```

</div>

- المعدود بيتبع العدد: `جنيه واحد`، `جنيهان`، `ثلاثة جنيهات`، `أحد عشر جنيهًا`، `مائة جنيه`، `مائتا جنيه`، `ألفا جنيه`.
- العدد بيوافق جنس المعدود: `ثلاثة جنيهات` لكن `ثلاث هللات`، والبيسة العمانية مؤنثة كمان: `ثلاث بيسات`،
  `إحدى عشرة بيسةً`.
- عملات جاهزة: `EGP` و`SAR` و`AED` و`KWD` و`USD` و`QAR` و`BHD` و`OMR` و`JOD`، ومن v2.11.0 `SDG` و`GBP` و`YER`
  و`MAD` و`IQD` و`LYD` و`TND` و`DZD` و`SYP` و`LBP` و`TRY` و`EUR`. خانات الكسر زي ISO 4217: 3 للدينار الكويتي
  والبحريني والأردني والعراقي والليبي والتونسي والريال العماني، و2 للباقي. والليرة مؤنثة: `ثلاث ليرات`،
  `إحدى عشرة ليرةً`. وأي عملة تانية `new Currency(...)` بصيغ اسمها.
- بالكود (v2.11.0): `Currency.forCode("EGP")` و`EnglishCurrency.forCode("EGP")` بيرجعوا `Optional`، فاضي للكود
  اللي مش معروف، فالبرنامج ما يطبعش سطر غلط.
- بالإنجليزي: `english(...)` (بـ «only») و`englishWords(...)` بياخدوا `EnglishCurrency` بنفس الأكواد. الأعداد
  مكتوبة زي الفواتير والشيكات (`two hundred fifty`، `thirty-four`)، و«and» قبل الكسر بس. وأي عملة تانية
  `new EnglishCurrency("Libyan dinar", "Libyan dinars", "dirham", "dirhams", 3)`.
- المبلغ بيتقرّب لخانات العملة (النص لفوق)، واللي من ألف مليار وأكتر بيترفض. والسالب بيترفض كمان، إلا مع
  `Negative` (v2.11.0): حروف القيمة المطلقة، وكلمتك قبل النص كله أو بعده.

<div dir="ltr">

```java
AmountInWords.arabic(new BigDecimal("-150"), AmountInWords.Currency.EGP, AmountInWords.Negative.suffix("(دائن)"));
// فقط مائة وخمسون جنيهًا لا غير (دائن)
AmountInWords.english(new BigDecimal("-150"), AmountInWords.EnglishCurrency.EGP, AmountInWords.Negative.prefix("minus"));
// Minus one hundred fifty Egyptian pounds only
```

</div>

- موجود في `smart-report-api`، فتقارير Jasper و Excel تقدر تستخدمه كمان (كـ parameter مثلًا).

### في كل صفحة

<div dir="ltr">

```java
document.options(o -> o.withLetterheadOnEveryPage(true))          // الترويسة (والشعار) أعلى كل صفحة
        .pageFooter("صادر من نظام نقلات - ت: 0100 000 0000");      // سطر صغير أسفل كل صفحة
```

</div>

- `withLetterheadOnEveryPage(true)`: للكشوف الطويلة؛ والجدول اللي بيكمل على صفحة جديدة رأسه بييجي تحت الترويسة.
- `pageFooter(text)`: فوق رقم الصفحة في كل صفحة، حتى لو المستند صفحة واحدة. غير `footer(text)` اللي هو جملة
  ختامية بتترسم مرة واحدة بعد آخر جزء.
- `signatures(...)`: الخانات بتفضل مع بعض، ومع الملخص اللي قبلها (وأي نص بينهم زي التفقيط): لو ما كفّاهاش
  المكان تحته، الملخص بيتنقل معاها للصفحة الجاية بدل ما تنزل هي لوحدها. ولو المجموعة دي ما ينفعش تتنقل،
  آخر سطر في النص اللي قبل الخانات بينزل معاها على الأقل.

### فاصل الصفحات (`pageBreak`)

<div dir="ltr">

```java
document.title("كشف حساب عربية")
        .table(movements)
        .pageBreak()                       // الجزء اللي بعده يبدأ في صفحة جديدة
        .heading("ملحق: إيصالات الواصل")
        .table(receipts);
```

</div>

- الفاصل ما بيطلّعش صفحة فاضية أبدًا. على صفحة لسه مفيهاش حاجة تحت الترويسة (أول المستند، أو بعد فاصل تاني على
  طول) ما بيعملش حاجة. والصفحة اللي الفاصل بيفتحها بتفضل بس لو اترسم فيها حاجة، فالفاصل اللي مفيش بعده غير أجزاء
  ما بترسمش (مسافات، نص فاضي زي ملاحظات ما اتكتبتش، فواصل تانية، أو آخر المستند في حلقة بتضيف قسم وفاصل) ما
  بيسيبش صفحة، ولا حتى صفحة فيها التذييل لوحده.
- الصفحة الجديدة زي أي صفحة بيفتحها المحتوى: الترويسة في أعلاها مع `withLetterheadOnEveryPage(true)`، وترقيم
  الصفحات بيكمل («صفحة 2 من 3»).
- بعد جدول كمل على كذا صفحة، الفاصل بييجي بعد آخر صف فيه والإجمالي، ورأس الجدول ما بيتكررش في الصفحة الجديدة:
  الجدول خلص. عشان كل مجموعة صفوف تبدأ في صفحة، اعمل جدول لكل مجموعة وبينهم فاصل.
- على اللفة الحرارية الإيصال صفحة واحدة بطول المكتوب فيه، فـ `pageBreak()` **ما بيعملش حاجة** هناك والإيصال زي
  ما هو من غيره بالظبط: نفس الكود بيبني المستند لـ A4 أو للفة. عشان كل إيصال يتقص لوحده، اطبعهم `PdfBatch`.
- الأقسام اللي كل واحد فيها محتاج ترويسته وترقيمه (كشف لكل سواق في ملف واحد) مستندات منفصلة في `PdfBatch`، مش
  فواصل.

### العلامة المائية (`watermark`)

منذ `v2.10.0`:

<div dir="ltr">

```java
invoice.watermark("صورة");                 // صورة من الفاتورة، بالرمادي الفاتح
invoice.watermark("ملغاة", 0xC00000);      // فاتورة ملغاة، بالأحمر الفاتح
invoice.watermark("DRAFT");
```

</div>

- كلمة كبيرة فاتحة في **كل صفحة**، مائلة على قطر الصفحة في وسطها. تقع **فوق** كل ما في الصفحة، ومن ذلك خلفيات رأس
  الجدول والإجمالي وصندوق الملخص، فلا يحجبها شيء منها. وهي شفافة، فيبقى النص والخلفيات تحتها مقروءة.
- هي سطر واحد بخط المستند، والعربي فيها مشكَّل ومن اليمين إلى اليسار. ويصغر خطها حتى تتسع لها الهوامش إذا طالت
  الكلمة أو صغرت الورقة.
- لونها هو اللون المعطى بعتامة 15%: على الورق الأبيض يبدو الأسود رماديًا فاتحًا والأحمر ورديًا فاتحًا، فتبقى فاتحة
  ولو كان اللون المعطى داكنًا، وحبرها قليل حتى مع `PdfStyle.inkSaver()`. وهي رمادية فاتحة إذا لم يُحدَّد لون.
- على لفة الطابعة الحرارية تكون أفقية ومتكررة على طول الإيصال، نسخة لكل مسافة تقارب مرة ونصف عرض اللفة، وللإيصال
  القصير نسخة واحدة في وسطه.
- ليست محتوى: لا تحرّك أي جزء من المستند ولا تطيل الإيصال، والصفحة التي ليس فيها إلا العلامة تُعدّ فارغة، فلا
  يترك `pageBreak()` صفحة من أجلها. وهي معلَّمة عنصرًا زخرفيًا (artifact)، فتتجاهلها برامج قراءة PDF التي تراعي ذلك
  عند نسخ النص والبحث فيه. وفي `PdfBatch` يحتفظ كل مستند بعلامته، وتظهر العلامة في المعاينة وفي الطباعة.
- النص `null` أو الفارغ يعني بلا علامة.

### إيصالات الطابعة الحرارية (80 مم و 58 مم)

<div dir="ltr">

```java
PdfDocument receipt = PdfDocument.rtl(Paper.ROLL_80)          // أو Paper.ROLL_58
        .letterhead("سوبر ماركت الهدى", "ت: 0100 000 0000")
        .table(items)
        .summaryTotal("الإجمالى", "85.00")
        .footer("شكرًا لزيارتكم");
```

</div>

- الإيصال **صفحة واحدة بطول المكتوب فيه**، مش ورقة A4: اللفة بتتقص عند آخر سطر.
- الخط أصغر والهوامش ضيقة على اللفة. و`PdfPrinter` ما بيطلبش من الطابعة مقاس ورق، فبتستخدم لفتها.
- `Paper.parse("80mm")` ونافذة المعاينة بيعرفوا اللفات كمان. المعاينة بتفتح الإيصال بمقاس يتقري (بعرض النافذة
  لحد ضعف مقاسه) بدل ما تحشر طوله كله في النافذة.
- النسخ الكتير على اللفة بتطلع كل نسخة مهمة لوحدها (v2.11.0)، لأن طابعة الإيصالات بتقص في آخر المهمة: نسختين في
  مهمة واحدة كانوا هيطلعوا شريط واحد من غير قص.

درج النقدية، واللي الطابعة بتدعمه (v2.11.0):

<div dir="ltr">

```java
PdfPrinter.openCashDrawer(receiptPrinter);                                  // السن 2، نبضة 100 ملّي ثانية
PdfPrinter.openCashDrawer(receiptPrinter, PdfPrinter.DrawerPin.PIN_5, 60);
boolean ok = PdfPrinter.declaresPaper(officePrinter, Paper.A5);           // نبّه قبل أول طباعة
```

</div>

- الدرج بيتفتح بأمر ESC/POS `ESC p` كبايتات خام. لو درايفر الطابعة ما بياخدش بايتات خام (طابعة مكتب، طابعة PDF)
  بترمي `ReportException` بتقول كده، بدل ما ما يحصلش حاجة.
- `declaresPaper` بترجع `true` للفة (ما بيتطلبش مقاس)، ولو الطابعة ما بتعلنش أي مقاسات خالص.

### رمز QR (ورمز الفاتورة الضريبية في السعودية)

<div dir="ltr">

```java
document.qrCode("https://example.com/invoices/2026-0042");   // 30 مم، في المنتصف
document.qrCode(invoiceNumber, 25, Align.START);              // 25 مم، عند بداية السطر (يمين في العربي)
```

</div>

رمز QR اللي بتشيله الفاتورة الضريبية المبسطة في السعودية (الفوترة الإلكترونية، المرحلة الأولى — هيئة الزكاة
والضريبة والجمارك؛ والمرحلة الثانية تحت): اسم البائع، والرقم الضريبي، والوقت، والإجمالي شامل الضريبة، والضريبة،
بالترميز اللي الهيئة طالباه:

<div dir="ltr">

```java
import com.smart.report.util.ZatcaQr;

String qr = ZatcaQr.payload("مؤسسة الهدى للتجارة", "310122393500003",
        LocalDateTime.now().atZone(ZoneId.of("Asia/Riyadh")).toInstant(),
        new BigDecimal("1150.00"), new BigDecimal("150.00"));

PdfDocument receipt = PdfDocument.rtl(Paper.ROLL_80)
        .letterhead("مؤسسة الهدى للتجارة", "الرقم الضريبي 310122393500003")
        .title("فاتورة ضريبية مبسطة")
        .table(items)
        .summary("ضريبة القيمة المضافة 15%", "150.00")
        .summaryTotal("الإجمالى شامل الضريبة", "1,150.00")
        .qrCode(qr);
```

</div>

- مرسوم مربعات متجهة مش صورة، فبيفضل حادًا على أي طابعة. حواليه منطقة فاضية بعرض 4 مربعات، وما بيتقسمش على
  صفحتين أبدًا.
- المقاس هو ضلع الرمز بالمليمتر. على اللفة الضيقة الرمز الأعرض من السطر بيصغر لحد ما يكفي، والإيصال بيتقص
  تحته على طول.
- `Align.START` عند بداية السطر (يمين في المستند العربي)، و`Align.END` عند آخره، و`Align.CENTER` (الافتراضي) في
  المنتصف. والنص العربي بيتشفّر UTF-8.
- `ZatcaQr.payload` بيرجّع Base64 لقيم الـ TLV (الأرقام من 1 لـ 5، وطول كل قيمة بعدد بايتاتها في UTF-8، فالاسم
  العربي بيتعد ببايتاته مش بحروفه). الوقت بيتكتب بتوقيت UTC والمبالغ بخانتين عشريتين، والرقم الضريبي اللي مش
  15 رقمًا أوله وآخره 3 بيترفض. موجود في `smart-report-api` ومش محتاج أي مكتبة.
- الرمز بيتشفّر بـ [ZXing](https://github.com/zxing/zxing) core (رخصة Apache 2.0، ومالهاش dependencies)،
  و`smart-report-pdf` بيجيبها معاه.

**المرحلة الثانية (الربط والتكامل).** الفاتورة الضريبية المبسطة (وإشعارات الدائن والمدين التابعة لها) بتزوّد أربع
قيم طالعة من توقيعها: بصمة الفاتورة، وتوقيع ECDSA، والمفتاح العام، وتوقيع الهيئة على شهادة الختم. `ZatcaQr` ما
بيوقّعش حاجة: القيم دي بتيجي من كود التوقيع في البرنامج أو من SDK الهيئة.

<div dir="ltr">

```java
String qr = ZatcaQr.phase2("مؤسسة الهدى للتجارة", "310122393500003", issued,
                new BigDecimal("1150.00"), new BigDecimal("150.00"))
        .invoiceHash(digestValue)        // ds:DigestValue من الفاتورة الموقّعة (Base64)
        .signature(signatureValue)       // ds:SignatureValue (Base64)
        .certificate(certificate)        // شهادة الختم بتاعة الجهاز (CSID) كـ X509Certificate
        .payload();

receipt.qrCode(qr, 45, Align.CENTER);    // رمز المرحلة الثانية أكثف: اديله 45 مم (تحت)
```

</div>

- القيم من 6 لـ 9 بتتكتب زي المثال المحلول في
  [الدليل الفني التفصيلي للفوترة الإلكترونية](https://zatca.gov.sa/en/E-Invoicing/Introduction/Guidelines/Documents/E-invoicing-Detailed-Technical-Guideline.pdf)
  (القسم 6.2): البصمة والتوقيع بنص الـ Base64 بتاعهم، والمفتاح العام وتوقيع الشهادة بايتات DER. ومن غير
  `X509Certificate`، `publicKey(byte[])` و`certificateSignature(byte[])` بياخدوا البايتات دي.
- القيم لازم تطابق الفاتورة الـ XML الموقّعة: نفس اسم البائع، والرقم الضريبي، والمبالغ، ووقت الإصدار.
- القيمة اللي شكلها غلط (بصمة بالـ hex، توقيع مش Base64 لـ DER) أو الناقصة بترمي خطأ على طول، والرمز الأطول من
  700 حرف (الحد اللي الهيئة حاطاه) بيترفض، وسببه عادةً اسم بائع طويل جدًا.
- الفاتورة الضريبية (B2B) الهيئة هي اللي بتختمها وقت الاعتماد (clearance) وبترجع ومعاها رمزها: اطبع الرمز ده
  زي ما هو.
- **المقاس.** رمز المرحلة الثانية عرضه حوالي 90 لـ 100 مربع (QR إصدار 18 لـ 21)، قصاد حوالي 40 للمرحلة الأولى.
  على المقاس الافتراضي 30 مم المربع حوالي 0.3 مم بس، يعني 2 لـ 3 نقط من طابعة حرارية 203 dpi، وده على الحافة
  بالنسبة للقارئ. على 45 مم المربع 0.45 لـ 0.5 مم (حوالي 4 نقط)، والرمز بمنطقته الفاضية (حوالي 49 مم) لسه بيكفي
  في لفة 58 مم (السطر 52 مم) وفي لفة 80 مم.

### فاتورة للأرشفة: PDF/A-3 ومعاها XML الفاتورة الإلكترونية (`withPdfA3` و`attach`)

رمز QR على الصفحة للي العميل بيمسحه؛ والملف اللي بيتحفظ سنين لازم يشيل XML الفاتورة الإلكترونية الموقّع كمان
(v2.11.0):

<div dir="ltr">

```java
PdfDocument invoice = PdfDocument.rtl(Paper.A4)
        /* ... الفاتورة ... */
        .attach("invoice.xml", signedXml, "application/xml")   // العلاقة Data من غير ما تتحدد
        .options(o -> o.withPdfA3(true));                        // PDF/A-3B
```

</div>

- `withPdfA3(true)` بيكتب PDF/A-3B، صيغة الأرشفة: ملف ألوان sRGB وبيانات XMP مطابقة لعنوان المستند وتواريخه. الخطوط
  مضمّنة أصلًا. وناتج المكتبة بيعدّي veraPDF، المدقق المرجعي، بالنص العربي والجداول ورموز QR والباركود والأختام
  الشفافة والعلامة المائية.
- `attach(name, bytes, mimeType)` بيحط ملف جوّه الـ PDF: القارئ بيعرضه في قائمة المرفقات، ومع PDF/A-3 بيبقى مرتبط
  بالمستند. و`attach(name, bytes, mimeType, Relationship.ALTERNATIVE)` لعلاقة تانية (`SOURCE` و`DATA` و`ALTERNATIVE`
  و`SUPPLEMENT` و`UNSPECIFIED`).
- `PdfBatch` من فواتير PDF/A-3 (فواتير اليوم في ملف واحد) بيطلع هو كمان PDF/A-3B، وXML كل فاتورة مرتبط بالملف.
  ولو مستندين فيهم مرفق بنفس الاسم، الاتنين بيفضلوا: التاني بياخد رقم مستنده (`invoice-2.xml`). ومستندات الدفعة
  لازم تبقى كلها PDF/A-3 أو ولا واحد.

### باركود (Code 128)

لرقم الشحنة أو البوليصة أو الفاتورة أو كود الصنف، بيتقري بقارئ اليد:

<div dir="ltr">

```java
document.barcode("SHP-2026-0042");                    // خطوط بطول 12 مم، في المنتصف، والكود مكتوب تحتها
document.barcode(waybillNumber, 15, Align.START);     // 15 مم، عند بداية السطر (يمين في العربي)
```

</div>

- مرسوم خطوط متجهة مش صورة، وتحته الكود مكتوب من الشمال لليمين زي ما هو حتى في الصفحة العربية. حواليه من
  الجنبين منطقة فاضية بعرض 10 خطوط، والخطوط والكود ما بيتقسموش على صفحتين أبدًا.
- أضيق خط 0.33 مم (حوالي 3 نقط على الطابعة الحرارية 203 نقطة في البوصة). الكود الأعرض من السطر خطوطه بتضيق
  لحد 0.25 مم؛ واللي يحتاج أضيق من كده بيفشل بـ `ReportException` فيها الكود، بدل باركود ما بيتقريش. على لفة
  58 مم ده حوالي 15 حرف؛ الأرقام المتتالية بتتضغط اتنين في رمز، فالكود اللي أغلبه أرقام بيطلع أقصر.
- Code 128 بيشيل الإنجليزي والأرقام والعلامات بس: النص العربي أو الحروف بعلامات أو الـ tab بيترفضوا بـ
  `IllegalArgumentException` وقت إضافة الباركود.

**عدد صحيح من نقط الطابعة** (v2.11.0). 0.33 مم = 2.64 نقطة على رأس 203، فالدرايفر بيدّي خطوط نقطتين وخطوط 3،
والخطوط المش متساوية سبب معروف لملصقات ما بتتقريش. قول للمستند دقة الطابعة، وكل خط في الباركود وكل مربع في QR
يبقى عدد صحيح من النقط، على شبكة نقط الطابعة:

<div dir="ltr">

```java
PdfDocument receipt = PdfDocument.rtl(Paper.ROLL_80).options(o -> o.withPrinterDpi(203));   // أو 300، 600...
```

</div>

- أضيق خط بيبقى أقرب عدد نقط لـ 0.33 مم (3 على 203، و 4 على 300)، ومربع QR أقرب عدد للمقاس المطلوب. لو الرمز ما
  كفّاش بيقل نقطة نقطة، لحد نقطتين ومش أقل من 0.25 مم للخطوط؛ وبعد كده بيفشل بـ `ReportException` بدل ما يصغر
  لكسور.
- من غيرها، أو بـ `withPrinterDpi(0)`، ما فيش حاجة بتتغير.

### EAN-13 وملصقات الأصناف (`ean13` و`PdfLabels`)

الباركود اللي على المنتجات (v2.11.0):

<div dir="ltr">

```java
document.ean13("622100012345");                 // 12 رقم: خانة التحقق بتتحسب
document.ean13("4006381333931", 15, Align.START); // 13 رقم: خانة التحقق بتتراجع
```

</div>

- خطوط 0.33 مم (الحجم الأساسي)، والخطوط الحارسة أطول، والأرقام تحتها، وأول رقم في المنطقة الفاضية على الشمال.
  بتضيق لحد 0.264 مم (80%، أقل ما المواصفة بتسمح بيه) عشان تكفي، وبعدها `ReportException`. ومع `withPrinterDpi` كل خط
  عدد صحيح من نقط الطابعة، لحد نقطتين و 0.25 مم (v2.11.1): الـ 0.264 مم مش عدد صحيح من النقط على 203، والنقطتين هو
  اللي طابعات الملصقات بتطبعه، فالـ EAN-13 بيكفّي ملصق 40 مم.
- رقم 13 خانة تحققه غلط بيترفض: رقم اتكتب غلط بيطبع كود منتج تاني.

ملصقات أصناف للمحل، على لفة ملصقات أو ورقة ملصقات A4:

<div dir="ltr">

```java
PdfLabels labels = PdfLabels.roll(40, 25)          // ملصق 40 × 25 مم
        .across(2, 2)                                // اتنين جنب بعض، بينهم 2 مم
        .rightToLeft(true)
        .printerDpi(203)
        .offset(0.5f, 0);                            // معايرة الطابعة دي، بالمليمتر
for (Unit unit : units) {
    labels.add(PdfLabels.Item.of(unit.name(), unit.priceText(), unit.barcode())
            .withOldPrice(unit.priceBeforeOffer()), unit.labelCount());
}
PdfPrinter.print(labels.toBytes(), printer, labels.paper(), 1);

PdfLabels sheet = PdfLabels.sheet(Paper.A4, 3, 8).margins(8.5f, 0);   // 24 ملصق في الورقة
```

</div>

- كل ملصق فيه الاسم، والسعر (وجنبه السعر القديم مشطوب لو في مكان)، والباركود. الكود الـ 13 رقم الصحيح بيترسم
  EAN-13 بأرقامه؛ وأي كود تاني Code 128، فالماسح بيقرا نفس الكود المحفوظ في البرنامج بالظبط.
- الاسم الأطول من الملصق بيتقص بـ «…» (`LongName.ELLIPSIS`، الافتراضي)، أو بيصغر لأصغر خط الأول (`SHRINK`)، أو
  بيتشال (`HIDE`). و`showName` و`showPrice` و`showDigits` بيقفلوا أجزاء.
- على اللفة كل صف ملصقات صفحة بمقاسه؛ وعلى الورقة مقاس الملصق هو اللي فاضل بعد الهوامش و`gaps(...)`. الملصق الأصغر
  من باركوده بيفشل بـ `ReportException` فيها الصنف، والصنف من غير باركود بيترفض (الوحدة من غير باركود ما لهاش ملصق).
- `offset(xMm, yMm)` بيزحزح كل حاجة للطابعة اللي لفتها بتدخل مايلة شوية؛ احفظه مع الطابعة.

### رمز QR أو باركود كصورة (`SymbolImage`)

لعرض الرمز على الشاشة، أو إرساله من خادم ويب، من غير PDF (v2.11.0):

<div dir="ltr">

```java
byte[] png = SymbolImage.qrPng(qrText, 8);                     // 8 بكسل لكل مربع
byte[] png = SymbolImage.barcodePng("INV-2026-0042", 3, 80);   // 3 بكسل لأضيق خط، و 80 بكسل ارتفاع
BufferedImage image = SymbolImage.qr(qrText, 6);               // لـ SwingFXUtils.toFXImage مثلًا
```

</div>

- نفس التشفير اللي في الـ PDF (QR بمستوى M والعربي بـ UTF-8، و Code 128 لحروف ASCII بس)، والمنطقة الفاضية جوّه
  الصورة: 4 مربعات حوالين QR، و 10 على كل جنب من الباركود. الكود مش مكتوب تحت الخطوط.
- أبيض وأسود بس، وكل مربع عدد صحيح من البكسلات من غير تنعيم. لتكبيره اطلب بكسلات أكتر لكل مربع، مش تكبير الصورة:
  التكبير بكسر بيخلي المربعات مش متساوية.

### كود مستند يتقري بالماسح (`DocumentCode`)

عشان الفاتورة المطبوعة تتلاقى تاني بمسح ورقتها، لمرتجع أو في قائمة (v2.11.0، في `smart-report-api`):

<div dir="ltr">

```java
DocumentCode codes = DocumentCode.DEFAULT;          // 13 رقم: 2، النوع، 10 للرقم، خانة تحقق
document.barcode(codes.encode(1, invoice.number()));   // النوع 1 = بيع: "2100000000425" للفاتورة 42

codes.parse(scannedText)                            // Optional[Scanned[type=1, number=42]]
        .ifPresent(found -> openDocument(found.type(), found.number()));
```

</div>

- أرقام بس: الماسح بيكتب اللي بيقراه كضغطات زرار، ومع لوحة مفاتيح عربية الحرف اللاتيني بيوصل حرف عربي. و`parse`
  بيقبل الأرقام العربية (`٢١٠٠…`) والمسافات في الأول والآخر كمان.
- `parse` بيرجع فاضي للطول الغلط، أو أول رقم غلط، أو خانة تحقق غلط (GS1 modulo 10، بتاعة EAN-13)، فخانة البحث
  تقدر تاخد رقم الفاتورة المكتوب أو الكود الممسوح.
- من غير تخزين: الكود بيتحسب من النوع والرقم، فإعادة الطباعة بتطلع نفس الكود.
- `DocumentCode.of(firstDigit, numberDigits)` لشكل تاني. الافتراضي بيبدأ بـ 2، فهو كمان EAN-13 صحيح في النطاق
  20–29 اللي GS1 سايباه للاستخدام جوّه المحل، وما بيطابقش باركود منتج حقيقي أبدًا.

### شكل الخلية، وصورة في جسم المستند (`CellStyle` و`image`)

رصيد سالب بالأحمر، وخلية بخط عريض، وختم أو توقيع (v2.11.0):

<div dir="ltr">

```java
document.table(t -> t.column("التاريخ", 2).column("البيان", 3).column("الرصيد", 2, Align.END)
        .rows(lines, l -> new String[]{l.date(), l.note(), l.balance()})
        .negativeInRed(2)                                       // العمود 2؛ من غير رقم = كل الأعمدة
        .cellStyle((row, column, text) -> text.startsWith("مرتجع") ? CellStyle.bold() : CellStyle.PLAIN));

document.image(stampPng, 35, Align.END);                       // عرض 35 مم، والطول من الصورة
document.image(Path.of("signature.png"), 40, Align.START);
```

</div>

- المبلغ السالب رقم قبله أو بعده `-` أو `−`، أو بين قوسين (`(1,200.00)`). التاريخ زي `2026-11-02` مش سالب. صفوف
  البيانات والإجمالي بتاخد الشكل، والرأس لأ.
- `cellStyle(rule)` بياخد الصف (من صفر، والإجمالي معاهم)، والعمود (من صفر بالترتيب المنطقي)، والنص، وبيرجع
  `CellStyle.bold()` أو `CellStyle.color(0xRRGGBB)` أو الاتنين (`.andBold()`) أو `CellStyle.PLAIN`. أكتر من قاعدة
  بيتجمعوا بالترتيب.
- تقرير PDF العام: `.parameter(PdfReportProvider.NEGATIVE_IN_RED, true)`.
- الصورة (PNG أو JPEG؛ شفافية PNG بتفضل، فالختم ما بيغطيش اللي تحته) ما بتتقسمش: بتتنقل كلها للصفحة الجاية، وبتصغر
  بنفس شكلها لو أعرض من السطر أو أطول من صفحة.

### مجموعات في جدول واحد (`rowAcross` و`subtotal` و`grandTotal`)

تقرير مجموعات - كل فاتورة بأصنافها ومجموعها، وبعدهم الإجمالي العام - في جدول واحد، فالرأس بيتكرر في كل صفحة توصلها
مجموعة طويلة (v3.1.0):

<div dir="ltr">

```java
PdfTable table = PdfTable.create()
        .column("الصنف", 3).column("الكمية", 1, Align.END).column("الصافى", 1, Align.END);
Set<Integer> headings = new HashSet<>();
int row = 0;
for (Invoice invoice : invoices) {
    headings.add(row++);
    table.rowAcross("فاتورة " + invoice.number() + " - " + invoice.party(), true);  // مع أول سطر بعده
    for (Line line : invoice.lines()) {
        table.row("  " + line.item(), line.quantity(), line.net());                  // مُزاح تحته
        row++;
    }
    table.subtotal("مجموع الفاتورة", "", invoice.net());
    row++;
}
table.grandTotal("الإجمالى العام", "", total)
        .cellStyle((r, column, text) -> headings.contains(r) ? CellStyle.bold() : CellStyle.PLAIN);
```

</div>

- `rowAcross(text, joinNext)` نص واحد بعرض الجدول كله، من ناحية البداية، وبيلتف على العرض ده؛ وما بيوسّعش أي عمود.
  ومع `true` ما بيفضلش لوحده في آخر صفحة.
- `subtotal(...)` شكله زي `totals(...)` وما بيقعش لوحده في أول صفحة: الصف اللي قبله بيتنقل معاه. ولازم يكون قبله صف.
- `grandTotal(...)` بيقفل جدول المجاميع، بخط تقيل فوقه وخطين تحته.
- `FinancialStatement` مبني على نفس الصفوف، لقائمة فيها من عمود لتلات أعمدة مبالغ.

### كشف حساب: الرأس والصناديق والصفوف الممتدة والسطور (`head` و`figure` و`rowSpanning` و`details`)

كشف رأسه بيقول اسم الطرف والفترة قصاده، وأرقامه المهمة في صناديق فوق الحركات، ورصيده المرحّل والختامي ممتدين على
الأعمدة اللي ما فيهاش حاجة، وتحت كل فاتورة أصنافها (v3.2.0):

<div dir="ltr">

```java
PdfDocument document = PdfDocument.rtl(Paper.A4)
        .head("كشف حساب عميل", "سوق النيل", "من 2026-11-01 إلى 2026-11-30")
        .figure("رصيد مرحل", "1,150.00")
        .figure("إجمالى مدين", "3,000.00")
        .figure("إجمالى دائن", "1,850.00")
        .figureTotal("الرصيد الختامى", "2,300.00")
        .note("الأرصدة بالجنيه المصرى");
PdfTable table = PdfTable.create()
        .column("التاريخ", 12).column("البيان", 13).column("المرجع", 10)
        .column("مدين", 13, Align.END).column("دائن", 13, Align.END).column("الرصيد", 14, Align.END)
        .column("ملاحظات", 25)
        .detailColumn("الصنف", 4, Align.START).detailColumn("الكمية", 1, Align.END)
        .detailColumn("الإجمالى", 1.4f, Align.END);
table.rowSpanning(3, "رصيد مرحل", "", "", "1,150.00");             // على أول تلات أعمدة
for (Movement movement : movements) {
    table.row(movement.date(), movement.kind(), movement.reference(),
            movement.debit(), movement.credit(), movement.balance(), movement.notes());
    if (!movement.lines().isEmpty()) {
        table.details("أصناف فاتورة رقم " + movement.reference(), movement.lines());  // String[] لكل سطر
    }
}
table.totalsSpanning(5, "الرصيد الختامى", "2,300.00");              // رقمه تحت الرصيد
document.table(table).save(path);
```

</div>

- `head(title, under, opposite...)` بيحط العنوان بخط عريض في بداية السطر وتحته الكشف لمين، وقصادهم في آخر السطر
  التواريخ بخط صغير؛ وسطر الطباعة (`withPrintedOn`) بينضم ليهم بدل ما يقف تحت العنوان. `withTitleShown(false)` بيشيل
  العنوان و`withSubtitleShown(false)` بيشيل اللي قصاده، زي العنوان والعنوان الفرعي.
- `figure(label, value)` صندوق عنوانه فوق وقيمته بخط عريض في آخره؛ والأرقام ورا بعض صف صناديق بعرض واحد، أربعة بالكتير،
  في صفحة واحدة. `figureTotal(...)` الرقم اللي القارئ بيدور عليه، متلوّن بلون رأس الجدول (بخط حواليه في توفير الحبر).
- `note(text)` فقرة بخط صغير ولون باهت - اللي بيوضّح الأرقام اللي فوقها.
- `rowSpanning(span, caption, cells...)` و`totalsSpanning(...)` بيدّوا أول خلية أول `span` أعمدة: بتلتف على عرضهم وما
  بتوسّعش ولا واحد منهم، والخلايا اللي بعدها بتملا الأعمدة اللي بعدهم.
- `detailColumn(header, weight, align)` قبل أول صف، و`details(title, lines)` بعد صف، بيكتبوا السطور تحت الصف ده: داخلة
  من بدايته على ظل فاتح وراه شريط، بعناوين ليها بخط أصغر، وأعمدتها متقاسة على سطور كل الصفوف فكميات فاتورتين بينهم صفحة
  في عمود واحد. الصف بيتنقل مع سطوره وما بيقفلش صفحة من غير سطر تحته؛ والسطور الأطول من صفحة بتكمل تحت عناوينها تاني،
  و`title` - «أصناف فاتورة رقم 197» - مكان أول عنوان فبتفضل تقول بتاعة مين.
- الجملة الختامية (`footer`) ما بتقفش لوحدها في صفحة: آخر حاجة بتترسم بتاخدها معاها.

### الأرقام العربية (`withArabicIndicDigits`)

للمستندات الرسمية اللي بتكتب الأرقام `١٢٣` (v2.11.0):

<div dir="ltr">

```java
PdfDocument.rtl(Paper.A4).options(o -> o.withArabicIndicDigits(true))   // التقرير العام: PdfReportProvider.ARABIC_INDIC_DIGITS
```

</div>

- كل رقم المستند بيرسمه بيتغير: النص، والجداول، والحقول، والملخص، والترويسة، وأرقام الصفحات. كل رقم بيفضل مكانه في
  سطره (الأرقام العربية بتتقري من الشمال لليمين زي اللاتينية)، وعلامة السالب والفاصلة والنقطة زي ما اتكتبوا.
- اللي الماسح بيقراه بيفضل لاتيني: محتوى رمز QR والباركود، والكود المكتوب تحت الباركود، وأرقام EAN-13.

### الخيارات (`PdfOptions`)

`PdfDocument` فيه اللي المستند بيقوله؛ و`PdfOptions` فيه هيتكتب إزاي (3.0.0). مجموعة خيارات واحدة تنفع لكل
مستندات البرنامج، والمستند يقدر يغيّر خيار ويسيب الباقي زي ما هو:

<div dir="ltr">

```java
PdfOptions shop = PdfOptions.DEFAULT
        .withPrinterDpi(203)                    // نقط طابعة صحيحة للباركود ورموز QR
        .withArabicIndicDigits(true);           // ١٢٣ بدل 123

PdfDocument receipt = PdfDocument.rtl(Paper.ROLL_80).options(shop).title("إيصال");
PdfDocument statement = PdfDocument.rtl(Paper.A4).options(shop.withCompactRows(true)).title("كشف حساب");
statement.options(o -> o.withLetterheadOnEveryPage(true));   // خيار زيادة؛ والباقي زي ما هو
```

</div>

| الخيار | بيعمل إيه |
|---|---|
| `withStyle(PdfStyle)` | شكل الصفحة؛ من غيره شكل الورقة ([الشكل](#الشكل-pdfstyle)) |
| `withTextScale(factor)` | كل النص أكبر أو أصغر، من 0.7 لـ 1.6 |
| `withCompactRows(true)` | صفوف جداول مضغوطة، حوالي خُمس زيادة في الصفحة |
| `withTotalsFontSize(points)` | صفوف الإجمالي بحجم خاص بيها |
| `withPageNumbers(PageNumbers)` و`withPageNumberStyle(...)` | إمتى الصفحات تترقم، و«صفحة 1 من 3» أو «1 / 3» |
| `withLetterheadOnEveryPage(true)` | الترويسة أعلى كل صفحة ([في كل صفحة](#في-كل-صفحة)) |
| `withPrePrinted(topMm)` و`withPlainPaper()` | ورق الترويسة مطبوعة عليه من الأول |
| `withLetterheadShown` و`withTitleShown` و`withSubtitleShown` | يشيل جزء حتى لو المستند فيه |
| `withPrintedOn(time)` و`withPrintedBy(user)` | «طُبع في ... بواسطة ...» تحت العنوان |
| `withFont(PdfFont)` و`withFailOnMissingGlyphs(false)` | خط المستند الخاص، و`?` للحرف الناقص ([الخط](#الخط)) |
| `withArabicIndicDigits(true)` | الأرقام `١٢٣` ([الأرقام العربية](#الأرقام-العربية-witharabicindicdigits)) |
| `withPrinterDpi(203)` | نقط طابعة صحيحة ([باركود](#باركود-code-128)) |
| `withPdfA3(true)` | PDF/A-3B، صيغة الأرشفة ([فاتورة للأرشفة](#فاتورة-للأرشفة-pdfa-3-ومعاها-xml-الفاتورة-الإلكترونية-withpdfa3-وattach)) |

- `options(PdfOptions)` بيحط خيارات المستند مكان اللي كانت؛ و`options(o -> ...)` بيغيّر شوية ويسيب الباقي.
  و`options()` بيقراها.
- `ReportLook.applyTo` بيحط خيارات شكل المحل (الشكل، وحجم النص، وترقيم الصفحات...) ويسيب الباقي، زي دقة الطابعة
  أو PDF/A-3.
- `PdfOptions` ما بيتغيرش بعد ما يتعمل، وأي خيار جديد في المكتبة بيبقى دالة فيه، مش في `PdfDocument`.

### الشكل (`PdfStyle`)

من غير تحديد، الشكل بيتاخد حسب الورقة (`PdfStyle.forPaper`): خط وهوامش أصغر على A5. للتعديل:

<div dir="ltr">

```java
document.options(o -> o.withStyle(PdfStyle.forPaper(Paper.A4)
        .withHeaderColors(0x2C3E50, 0xFFFFFF)   // رأس جدول غامق بخط أبيض
        .withStripes(true)                      // تلوين الصفوف المتبادلة
        .withMargin(28f)));

document.options(o -> o.withStyle(PdfStyle.forPaper(Paper.A5).inkSaver()));   // بلا أي تعبئة: خطوط بدل الخلفيات
document.options(o -> o.withStyle(PdfStyle.forPaper(Paper.A4).withColorSet(ColorSet.NAVY)));   // مجموعة ألوان جاهزة (v2.11.0)
```

</div>

**شكل التقارير اللي المحل بيختاره مرة** (v2.11.0). `ReportLook` فيه اللي شاشة «شكل التقارير» بتعرضه، وكل
المستندات بتمشي عليه:

<div dir="ltr">

```java
ReportLook look = ReportLook.decode(settings.get("report.look"))   // اللي اتحفظ، أو الافتراضي
        .withColorSet(ColorSet.NAVY)                // GREY (الافتراضي)، NAVY، GREEN، MAROON، TEAL، BLUE، PURPLE، CHARCOAL
        // أو ‎.withBaseColor(0x0A4A3B)‎: لون المحل نفسه، والباقي بيتحسب منه
        .withInkSaver(false).withGrid(true).withStripes(false)
        .withPageNumbers(PageNumberStyle.SLASH)     // «1 / 3» بدل «صفحة 1 من 3»
        .withPrintedLine(true, true)                // «طُبع في 2026-11-28 10:30 بواسطة أحمد» تحت العنوان
        .withPrePrinted(40)                         // ورق مطبوع عليه الترويسة: 40 مم فاضية فوق
        .withTotalsFontSize(11)                     // صف الإجمالي بحجمه
        .withTextScale(1.15f)                       // كل النص أكبر 15%؛ من 0.7 لحد 1.6
        .withCompactRows(true);                     // صفوف مضغوطة: حوالي خُمس صفوف زيادة في الصفحة
settings.put("report.look", look.encode());         // سطر نص واحد

look.applyTo(document, currentUser.name());         // قبل toBytes()
PdfPreview.of(look.sample(Paper.A4, true, "أحمد")).show(owner);   // معاينة حية في شاشة الإعدادات
```

</div>

- شاشة الإعدادات جاهزة كمان (`smart-report-fx`): `ReportLookPane` فيها تحكم لكل جزء في الشكل، وجنبها معاينة حية
  لصفحة حقيقية: تقرير أو فاتورة أو إيصال. الشاشة ما بتحمّلش ولا بتحفظ: بتبدأ من الشكل اللي تاخده وبتبلّغ بكل تغيير.

  <div dir="ltr">

  ```java
  ReportLookPane pane = ReportLookPane.of(ReportLook.decode(settings.get("report.look")))
          .rightToLeft(true).user(currentUser.name())
          .onChange(look -> settings.put("report.look", look.encode()));
  settingsTab.setContent(pane.build());
  ```

  </div>
- `decode` بيقرا بتسامح: قيمة كتبتها نسخة تانية ما توقفش الطباعة، والجزء اللي ما يتقريش بياخد الافتراضي.
- كل جزء خيار لمستند واحد كمان ([`PdfOptions`](#الخيارات-pdfoptions)): `PdfStyle.withColorSet`،
  و`withPageNumberStyle`، و`withPrintedOn(time)` و`withPrintedBy(user)`، و`withPrePrinted(topMm)` (من غير ترويسة ولا
  شعار، والمسافة في كل صفحة) أو `withPlainPaper()`، و`withTotalsFontSize(points)` و`withTextScale(factor)`.
  و`PdfStyle` مكوّناته زي ما هي، زي ما RELEASING.md بيطلب.
- `withBaseColor(0xRRGGBB)` بياخد لون واحد للبرنامج نفسه، زي لون العلامة من منتقي ألوان، بدل مجموعة جاهزة: رأس
  الجدول بيتملي بيه، والإجمالي والصفوف المظللة درجات فاتحة منه، والنص والخطوط بياخدوه بعد ما يغمق لحد ما يتقري.
  فأي لون بيدّي صفحة تتقري، حتى الأصفر الفاتح. بيتحفظ `colors=#0a4a3b`؛ و`PdfStyle.withBaseColor` نفس الشيء
  لمستند واحد.
- للتقارير نادي `look.applyToReport(document, user)` بدل `applyTo`: بيتبع كمان اللي المحل اختار التقرير يعرضه.
  `withReportParts(letterhead, title, subtitle)` بيشيل الجزء حتى لو البرنامج ضافه، و`withClosingLine(shown,
  "شكرا لتعاملكم")` بيقفل سطر الختام أو بيحط جملة المحل مكان جملة البرنامج. الفواتير والإيصالات والسندات
  بتفضل على `applyTo`، فعنوانها وترويستها ما بيتخفوش. و`look.sampleReport(paper, rtl, user)` معاينة حية للاختيارات
  دي، زي `sample` للفاتورة. ولمستند واحد: `withLetterheadShown(false)` و`withTitleShown(false)`
  و`withSubtitleShown(false)` في خياراته.
- `withCompactRows(true)` بيضغط صفوف الجداول (مسافة أقل بين السطور وحوالين النص) من غير ما يغيّر الخط: قائمة
  300 صف بتاخد 7 صفحات A4 بدل 9. للكشوف وقوائم الأصناف الطويلة؛ و`document.options(o -> o.withCompactRows(true))` لمستند واحد.
- `withTextScale` نسبة واحدة لكل النص في كل ورقة، صفحة أو لفة، وفي المستندات الجاهزة (الفاتورة والإيصال والكشف
  والسند): المحل بيطلب «أكبر» أو «أصغر»، مش ست أحجام. بتضرب أحجام شكل المستند، وما بتنزلش عن 6 نقط؛ وحجم
  الإجمالي بالنقطة وما بيتضربش. والشكل المحفوظ قبل كده مفيهوش نسبة وبيتطبع زي ما كان.

### الطباعة (`PdfPrinter`)

<div dir="ltr">

```java
List<String> printers = PdfPrinter.printerNames();          // الطابعات المعرّفة على الجهاز
Optional<String> preferred = PdfPrinter.defaultPrinter();

PdfPrinter.print(document, printerName, 1);                 // المستند على ورقته، نسخة واحدة
PdfPrinter.print(pdfBytes, printerName, Paper.A5, 2);       // أو PDF جاهز

PdfPrinter.print(document, printerName,                     // الصفحات من 2 لـ 5، على الوجهين (v2.11.0)
        PrintOptions.copies(1).pages(2, 5).duplex(PrintOptions.Duplex.LONG_EDGE));
```

</div>

الطابعة بتتطلب منها ورقة المستند (A4 أو A5) والصفحات بتتبعت بحجمها الفعلي. `printerName` الفاضي معناه
الطابعة الافتراضية. نسخ المستند اللي أكتر من صفحة بتطلع مجموعات كاملة مرتبة (1، 2، 3، 1، 2، 3). الطباعة
بتاخد وقتها، فنادِها من thread غير thread الواجهة. لو الطابعة مش على الجهاز بترمي `ReportException` باسمها
وبالطابعات المتاحة.

و`PrintOptions` (v2.11.0) بياخد كمان مدى صفحات (آخر صفحة بعد آخر المستند معناها لحد آخره)، و`Duplex.ONE_SIDED`
أو `LONG_EDGE` أو `SHORT_EDGE`؛ من غيره إعداد الطابعة نفسها. الطابعة اللي ما بتطبعش على الوجهين بتطبع على وش.
ونافذة المعاينة فيها نفس الاتنين: خانة «الصفحات» (`2-5`، فاضية للكل) و«على الوجهين»، للورق اللي مش لفة.

### مستندات كتير في ملف واحد ومهمة طباعة واحدة (`PdfBatch`)

لطلب زي «اطبع كشف كل سواق عن الشهر»:

<div dir="ltr">

```java
List<PdfDocument> statements = drivers.stream()
        .map(driver -> StatementPdf.document(driver, Paper.A4))
        .toList();
PdfBatch batch = PdfBatch.of(statements);

batch.save(Path.of("statements-2026-11.pdf"));   // ملف واحد
PdfPrinter.print(batch, printerName, 2);          // مهمة واحدة: الكشوف كلها، وبعدها الكشوف كلها تاني
byte[] pdf = batch.toBytes();                     // أو بايتات
```

</div>

- كل مستند بصفحاته زي ما لو اتطبع لوحده: ترويسته، وتذييل صفحاته، وترقيمه («صفحة 1 من 3» بيبدأ من الأول في كل
  مستند). كل مستند بيبدأ في صفحة جديدة، بالترتيب اللي اتدّى.
- الطابعة بتستلم **مهمة واحدة**، والنسخ بتطلع مجموعات كاملة من الدفعة.
- مهمة الطباعة بتطلب من الطابعة ورقة واحدة، فكل المستندات لازم تكون على نفس الورقة: نفس المقاس بالطول أو بالعرض
  (A4 مع A4 بالعرض ماشي، والصفحات العرضية بتتلف على الورقة)، أو نفس عرض اللفة. A4 مع A5، أو ورق مع لفة، أو
  لفة 80 مم مع لفة 58 مم، بيفشل بـ `ReportException` وقت كتابة الدفعة: اعمل دفعة لكل ورقة.
- المستند اللي ما يتبناش بيفشّل الدفعة بخطأ فيه رقمه («Document 3 of 40 in the batch ...»)، والخطأ الأصلي
  سببه.
- على اللفة كل مستند إيصال لوحده، صفحة بطول المكتوب فيه، فالطابعة اللي بتقص في آخر كل صفحة بتقص بينهم.
- الدفعة بتشيل المستندات نفسها مش نسخة منها: التعديل على مستند بعد `PdfBatch.of` بيظهر في اللي بيتكتب بعده.

### المعاينة (`PdfPreview`)

وحدة `smart-report-fx` فيها نافذة معاينة لأي برنامج JavaFX:

<p align="center"><img src="docs/screenshots/ar/preview-window.png" alt="نافذة معاينة الطباعة" width="560"></p>

<div dir="ltr">

```java
import com.smart.report.fx.PdfPreview;

PdfPreview.of(paper -> StatementPdf.document(statement, companyName, paper))
        .papers(Paper.A4, Paper.A5)       // مقاس واحد = بلا اختيار مقاس في النافذة
        .title("كشف حساب عربية 1751")
        .fileName("كشف 1751")              // الاسم المقترح عند «حفظ PDF»؛ و / : * ? وأمثالها تصير -
        .rightToLeft(true)                 // نافذة عربية؛ false = إنجليزية
        .remember("statement")             // آخر طابعة ومقاس، لكل نوع مستند
        .stylesheet(appStylesheetUrl)      // اختياري: CSS بتاع برنامجك
        .show(ownerWindow);

PdfPreview.of(document).show(ownerWindow);   // أو مستند جاهز على ورقته
PdfPreview.of(batch).show(ownerWindow);      // أو دفعة: كل مستنداتها، وبتتطبع مهمة واحدة
PdfPreview.ofBatch(paper -> PdfBatch.of(statementsOn(paper)))   // دفعة بتتبني على الورقة اللي المستخدم يختارها
        .papers(Paper.A4, Paper.A5)
        .show(ownerWindow);

PdfPreview.ofPdf(pdfBytes).show(ownerWindow);                  // أي PDF جاهز: تقرير Jasper، ملف (v2.11.0)
PdfPreview.ofPdf(paper -> jasperPdfOn(paper)).show(ownerWindow);  // أو مبني على الورقة اللي المستخدم يختارها
```

</div>

- الـ PDF الجاهز بيفتح على ورقة أول صفحة فيه (A4 أو A5 بالطول أو بالعرض لو هي). وتقرير Jasper البرنامج ملاه بنفسه
  بيبقى بايتات PDF بـ `JasperReportProvider.pdf(jasperPrint)` في `smart-report-jasper`.
- النافذة بتاخد أيقونات النافذة الأم، فبتظهر بأيقونة البرنامج في شريط المهام.
- النافذة بتعرض الصفحات بنفس الرسم اللي الطابعة بتستلمه، وما بتحجزش البرنامج.
- الدفعة بتتعرض وتتطبع زي مستند واحد: عدّاد الصفحات في النافذة على الدفعة كلها، وكل صفحة مطبوعة برقمها في
  مستندها. الدفعة اللي مستنداتها على ورق مختلف النافذة بتقول إنها ما اتبنتش.
- لما المستخدم يغيّر المقاس، المستند بيتبني من جديد على المقاس الجديد.
- الدالة اللي بتبني المستند بتتنادى **خارج thread الواجهة**: اقرا بياناتك قبلها وما تلمسش فيها عناصر JavaFX.
- كلام النافذة عربي أو إنجليزي حسب `rightToLeft`، و`texts(PreviewTexts)` يبدّله بمصطلحات برنامجك.
- المفاتيح: Ctrl+P يطبع (لما زر الطباعة يكون متاح بس)، Ctrl+S يحفظ، PageUp/PageDown يقلّبوا الصفحات و Esc يقفل النافذة. على الماك ⌘P و ⌘S.
- لرسم الصفحات كصور بنفسك (معاينة مخصّصة، صورة مصغّرة): `PdfPages.open(pdf).render(pageIndex, scale)` في `smart-report-pdf`.

#### الطباعة على طول (`printOrShow`)

الكاشير ما ينفعش يفتح المعاينة مع كل إيصال. مع `remember(key)`، `printOrShow` بتبعت المستند للطابعة اللي
المستخدم طبع عليها آخر مرة من النافذة، وما بتفتحش النافذة إلا لو لسه مفيش طابعة زي دي:

<div dir="ltr">

```java
PdfPreview.of(paper -> ReceiptPdf.document(sale, shop, paper))
        .papers(Paper.ROLL_80)
        .remember("receipt")
        .printOrShow(ownerWindow)
        .thenAccept(outcome -> {
            switch (outcome) {
                case PrintOutcome.Sent sent -> status.setText("أُرسل إلى " + sent.printer());
                case PrintOutcome.Failed failed -> showError("تعذرت طباعة الإيصال", failed.reason());
                case PrintOutcome.Shown shown -> { }   // لسه مفيش طابعة محفوظة: النافذة اتفتحت
            }
        });
```

</div>

- أول مرة، أو لو الطابعة المحفوظة اتشالت من الجهاز، نافذة المعاينة بتتفتح. الطابعة اللي المستخدم يطبع عليها
  منها بتتحفظ، ومن بعدها المستند بيروح لها على طول.
- بتطبع نسخة واحدة، على المقاس اللي النافذة كانت هتفتح عليه: اللي في `paper(...)`، وإلا آخر مقاس اتطبع،
  وإلا أول مقاس في `papers(...)`.
- بترجع على طول: سؤال الطابعات وبناء المستند والطباعة كلهم خارج thread الواجهة. النتيجة بتكمل على thread
  JavaFX، فاللي بيستناها يقدر يحدّث عناصر برنامجك.
- لو الطابعة المحفوظة موجودة لكن الطباعة فشلت (المستند ما اتبناش، أو الطابعة رفضت المهمة)، النتيجة
  `Failed` و**النافذة ما بتتفتحش**: نافذة بتطلع لوحدها وسط البيعة اللي بعدها بتاخد الكيبورد من الكاشير.
  `failed.reason()` للسجل؛ ولو عايز المستخدم يختار طابعة تانية نادِ `show(ownerWindow)` من الفرع ده.
- لتغيير الطابعة بعدين: افتح النافذة بـ `show(ownerWindow)` واطبع منها مرة.

### إعداد الطباعة لكل نوع مستند (`PrintSettings`)

البرنامج بيطبع أكتر من ورقة (إيصال بيع، كشف حساب، سند)، وكل واحدة ليها ورقها وطابعتها وطريقة خروجها ونسخها
(v2.11.0). عرّف الأنواع مرة، والمكتبة بتحفظ الإعدادات وبتدّيك شاشة إعدادات جاهزة:

<div dir="ltr">

```java
import com.smart.report.print.*;       // في smart-report-api

PrintSettings settings = PrintSettings.of(
        PrintSettingsStore.preferences(Preferences.userRoot().node("my-shop/print")),
        List.of("normal", "thermal"),                                     // أدوار الطابعات اللي برنامجك بيسمّيها
        DocumentKind.of("sale-receipt", "إيصال البيع",
                PrintProfile.of("80mm", OutputMode.PRINT, PrinterTarget.role("thermal"), 1),
                "80mm", "58mm", "A5"),                                     // الأوراق المسموحة
        DocumentKind.of("statement", "كشف حساب",
                PrintProfile.of("A4", OutputMode.PREVIEW, PrinterTarget.role("normal"), 1), "A4", "A5"));

PrintProfile profile = settings.profile("sale-receipt");   // وقت الطباعة، مش مرة لعمر الشاشة
Optional<String> printer = settings.printerName(profile);  // الدور بقى اسم طابعة؛ فاضي = الافتراضية

settingsTab.setContent(PrintSettingsPane.of(settings)     // في smart-report-fx
        .rightToLeft(true)
        .roleLabel("thermal", "طابعة الإيصالات")
        .build());
```

</div>

- الطابعات نفسها لها شاشة جاهزة كمان (v2.12.0). `PrintersPane` بتعرض طابعة كل دور، وبتعلّم بالأحمر اللي ما بقتش
  مثبتة (وبتسيبها مختارة: مفيش تبديل بصمت)، وبتقول هل طابعة المكتب بتعلن ورق الدور، وبتطبع صفحة تجربة فيها نص
  عربي وباركود وQR. وفيها جزء درج النقدية: بيحفظ `DrawerSettings` (موجود ولا لأ، والدور المتوصل بيه، والسن 2 أو
  5، والنبضة) في نفس `PrintSettings`، ومعاه زر «افتح الدرج الآن».

  <div dir="ltr">

  ```java
  printersTab.setContent(PrintersPane.of(settings)          // in smart-report-fx
          .rightToLeft(true)
          .roleLabel("thermal", "طابعة الإيصالات").paper("thermal", Paper.ROLL_80)
          .build());

  PdfPrinter.openCashDrawer(settings);     // at the till: opens as the pane was set; false if no drawer is fitted
  ```

  </div>
- الإعداد هو الورقة (باسمها زي ما `Paper.parse` بيقراه)، وطريقة الإخراج (`PRINT` أو `PREVIEW` أو `SAVE_PDF` أو
  `ASK`)، والطابعة، والنسخ. الطابعة دور، أو طابعة متعرّفة باسمها، أو الافتراضية. الدور بيتحول لاسم طابعة وقت
  الطباعة، فتغيير الطابعة الحرارية مرة بينقل كل الأوراق اللي عليها.
- اللي ما لوش معنى بيترفض وقت ما يتبني: ورقة النوع ما بياخدهاش، أو دور البرنامج ما عرّفوش، أو نسخ برّه 1 لـ 99.
- المحفوظ سطر نص لكل نوع (`paper=A5;mode=preview;printer=role:normal;copies=1`)، بيتقرا بتسامح: قيمة كتبتها
  نسخة تانية ما توقفش الطباعة أبدًا، وأي جزء ما يتقريش بياخد الافتراضي بتاع النوع.
- `PrintSettingsStore` تلات دوال (get و put و remove): `preferences(node)`، أو `inMemory()` للاختبارات، أو نسختك
  على جدول إعدادات برنامجك.
- الشاشة فيها صف لكل نوع (الورق، والإخراج، والطابعة، والنسخ، وزر الافتراضي، وطباعة تجربة) وطابعة لكل دور. أي
  تغيير بيتحفظ على طول. و`.sample("statement", paper -> ...)` بيطبع مستندك انت كورقة تجربة؛ من غيره ورقة التجربة
  فيها النوع والورق والطابعة والوقت.
- `PdfPreview.remember(key)` شغال زي ما هو.

**نداء واحد بيعمل اللي الإعداد بيقوله** (v2.11.0):

<div dir="ltr">

```java
PdfPreview.of(paper -> ReceiptPdf.document(sale, paper))
        .fileName("إيصال " + sale.number())
        .print(settings, "sale-receipt", ownerWindow)           // الإعداد بيتقرا دلوقتي
        .thenAccept(result -> {
            switch (result) {
                case PrintResult.Printed printed -> status.setText("أُرسل إلى " + printed.printer());
                case PrintResult.Saved saved -> status.setText("حُفظ في " + saved.file());
                case PrintResult.Failed failed -> showError("تعذرت الطباعة", failed.reason());
                case PrintResult.Shown shown -> { }
                case PrintResult.Cancelled cancelled -> { }
            }
        });

preview.print(settings, "sale-receipt", p -> p.withMode(OutputMode.PREVIEW), ownerWindow);   // المرة دي بس
```

</div>

- `PRINT` بيبعت نسخ الإعداد لطابعته على ورقه. `PREVIEW` بيفتح النافذة على ورق الإعداد وطابعته ونسخه، وأوراق النوع
  للاختيار. `SAVE_PDF` بيسأل فين يحفظ، من غير نافذة. `ASK` بيسأل كل مرة: طباعة، أو معاينة، أو حفظ.
- لو طابعة الإعداد مش على الجهاز، النافذة بتفتح وفوق الصفحة سطر بيقول كده. **المستند ما بيروحش لطابعة تانية من
  غير ما حد يعرف.**
- التغيير لمرة واحدة بيغيّر حاجة للطباعة دي بس (ورقة تانية، معاينة الأول) وما بيحفظش حاجة.
- المستند الجاهز (`PdfPreview.of(document)`) بيفضل على ورقته.
- والنافذة نفسها تقدر تبدأ من مكان: `.printer(name)`، و`.copies(n)`، و`.notice(text)` لسطر منك فوق الصفحة.

### الخط

المكتبة فيها خط **Noto Naskh Arabic** مضمَّن (عادي وعريض)، فالناتج واحد على كل جهاز من غير أي إعداد.
لتغييره للبرنامج كله، بالترتيب ده:

1. الخاصية `smart.report.pdf.font` (واختياريًا `smart.report.pdf.font.bold`) — مسار ملف `.ttf`.
2. مورد على الـ classpath اسمه `fonts/report-font.ttf` (و`fonts/report-font-bold.ttf`).

**خط لمستند واحد.** `PdfOptions.withFont(PdfFont)` بيدي مستندًا واحدًا خطه الخاص، وكل مستند تاني بيفضل على خط
البرنامج:

```java
// اعمله مرة واستخدمه على طول: الملفات بتتقرا وتتفحص هنا.
PdfFont amiri = PdfFont.of(Path.of("fonts/Amiri-Regular.ttf"), Path.of("fonts/Amiri-Bold.ttf"));

PdfDocument.rtl(Paper.A4)
        .options(o -> o.withFont(amiri))
        .title("فاتورة ضريبية")
        // ...
        .save(Path.of("invoice.pdf"));
```

- بملف واحد، `PdfFont.of(regular)`، النص العريض بيترسم منه بتسميك. `PdfFont.of(byte[])` و
  `PdfFont.of(byte[], byte[])` بياخدوا البايتات بدل المسار، لخط جوّه الـ jar بتاع البرنامج.
- الملف لازم يكون خط TrueType (`.ttf`) مسموح بتضمينه. مجموعة خطوط (`.ttc`) أو OpenType بحدود CFF (أغلب ملفات
  `.otf`) بترمي `ReportException` وقت عمل الـ `PdfFont`، مش وقت الطباعة.
- العربي بيترسم بصور الحروف الجاهزة (U+FB50–U+FDFF و U+FE70–U+FEFF)، فالمستند العربي محتاج خطًا فيه الصور دي،
  زي Noto Naskh Arabic و Amiri و Arial و Tahoma. الخط اللي ما فيهوش الصور دي مقبول (المستند اللاتيني مش محتاجها)،
  بس العربي فيه بيترسم من خط النظام، وده بيختلف من جهاز لجهاز ومش موجود في container فاضي؛ الـ log بيحذّر من ده
  مرة لكل خط.
- التقرير العام بياخده في الـ parameters: `.parameter(PdfReportProvider.FONT, amiri)`.

**الحرف اللي مش في الخط** بيترسم من **Liberation Sans** اللي جاي جوّه PDFBox (رخصة SIL Open Font License)،
فهو واحد على كل جهاز: `²` و `³` و `½` و `±` و `µ` و `‰` و `≤` و `≥` ورموز تانية مش في Noto Naskh، فـ"م³" بتتطبع صح.
الحرف اللي مش في Liberation Sans كمان بيتجرّب في خط النظام (Arial وغيره)، واللي مش في ولا خط بيوقّف المستند (تحت).
والمحارف اللي ما لهاش شكل، زي محدد الشكل U+FE0F اللي الموبايل بيحطه بعد `©` أو `✔`، بتتشال، والمسافة أو الـ tab اللي
الخط ما يعرفهاش بتترسم مسافة.

**الحرف اللي مش في ولا خط بيوقّف المستند** (من `v3.0.0`) بدل ما يتطبع `?`: في فاتورة أو ملصق، `?` مكان حرف معناها
مستند غلط. الخطأ بييجي قبل ما أي حاجة تتحفظ أو تتطبع، وهو `MissingGlyphException`، يعني `ReportException` فيها الحرف
والنص اللي هو فيه، فالبرنامج يقدر يقول للمستخدم يصلّح إيه؛ ونافذة المعاينة بتعرضهم كمان:

```java
try {
    PdfDocument.rtl(Paper.A4).text("رقم الصنف 中 12").toBytes();
} catch (MissingGlyphException e) {
    showError("الحرف «" + e.character() + "» لا يُطبع، احذفه من: " + e.text());   // 中، رقم الصنف 中 12
}
```

- ده في كل مستند: المستندات الجاهزة (`Invoice` و`AccountStatement`...) والتقرير العام و`PdfLabels`. وفي `PdfBatch`
  بيبقى سبب الخطأ، والخطأ نفسه بيسمّي المستند.
- **عشان يتطبع `?`**، لما حرف غلط أحسن من مفيش مستند: `withFailOnMissingGlyphs(false)` في خيارات الـ `PdfDocument`
  (واللي راجع من مستند جاهز كمان: `invoice.toPdf(paper, layout).options(o -> o.withFailOnMissingGlyphs(false))`)،
  و`.failOnMissingGlyphs(false)` على الـ `PdfLabels`، و`.parameter(PdfReportProvider.FAIL_ON_MISSING_GLYPHS, false)`
  في التقرير العام.
- **اللي بيقف مع الخط اللي جاي مع المكتبة**: الإيموجي، و`✔ ✓ ☎ ★`، و`①`، و`℃`، ورموز `₺ ₹ ₽ ₸`، والصيني وأي كتابة مش
  في Liberation Sans. أما حروف العربي كلها، وحروف اللاتيني واليوناني والسيريلي والعبري المستعملة النهارده،
  و`€ £ ﷼ ₿ ™ № × …`، والرموز اللي فوق، فبتترسم.
- **النتيجة بتفرق من جهاز لجهاز** بس في الحرف اللي مش في خط المستند ولا في Liberation Sans: بيعدّي على الجهاز اللي فيه
  خط نظام بيرسمه، فممكن يطبع على ويندوز ويقف على سيرفر فاضي. اختار خط فيه الحرف (`PdfOptions.withFont`)، أو امنعه وقت
  إدخال البيانات.

> العربي بيتظبط تلقائيًا قبل الرسم: الحروف بتتوصّل ببعضها وبتترتب من اليمين لليسار، مع دمج لام-ألف،
> ومعاها حروف زي ڤ و چ و گ و پ و ک و ی.
> ده شغل `ArabicTextShaper`، وما بيحتاجش أي dependency إضافية (لا ICU4J ولا غيره).
> الحركات (التشكيل) بتتوسّط فوق حروفها تقريبيًا — PDFBox ما بيطبّقش جداول GPOS في الخط.

## PDF أو Excel عام (بدون قالب)

نفس الـ `ReportRequest` يشتغل مع النوعين، بس تغيّر `ReportType`:

<div dir="ltr">

```java
import com.smart.report.*;

ReportRequest<Employee> request = ReportRequest.<Employee>builder()
        .title("تقرير الموظفين")
        .data(employees)
        .addColumn("id", "الرقم")
        .addColumn("name", "الاسم")
        .addColumn("salary", "الراتب")
        .build();

byte[] pdf = ReportService.generate(ReportType.PDF, request);     // محتاج smart-report-pdf
byte[] xlsx = ReportService.generate(ReportType.EXCEL, request);  // محتاج smart-report-excel

ReportService.generateToFile(ReportType.PDF, request, Path.of("employees.pdf"));
```

</div>

اسم كل عمود (`addColumn("id", ...)`) بيتقرا من الكائن عن طريق reflection: `getId()`، `isId()`، `id()`
(مكوّنات الـ record)، وأخيرًا الحقل مباشرة.

العمود ممكن ياخد خياراته في تقرير الـ PDF — نمط تنسيق، محاذاة، ووزن من عرض الجدول:

<div dir="ltr">

```java
.addColumn(ColumnDefinition.of("amount", "المبلغ").withFormat("#,##0.00").withAlign(Alignment.END).withWeight(2))
.addColumn(ColumnDefinition.of("date", "التاريخ").withFormat("d MMMM yyyy"))   // 26 نوفمبر 2026
```

</div>

- `withFormat`: نمط `DecimalFormat` للأرقام (التقريب لفوق من النص) أو نمط `DateTimeFormatter` للتواريخ. أسماء
  الشهور والأيام بلغة التقرير والأرقام لاتينية. النمط اللي ما ينفعش مع قيمة (`HH:mm` على تاريخ من غير وقت)
  بيرمي `ReportException` باسم العمود.
- `withAlign`: `START` أو `CENTER` أو `END`، منسوبة لاتجاه التقرير. من غيرها، عمود الأرقام لنهاية السطر وأي
  عمود تاني لبدايته.
- `withWeight`: نصيب العمود من عرض الجدول (2 = ضعف العمود العادي).
- `withTotal`: بيجمع العمود في صف إجمالي تحت الجدول، في التقريرين (شوف [الإجمالي](#الإجمالي)).

تقرير الـ Excel بياخد النمط (محوَّلًا لصيغة Excel، فالرقم بيفضل رقم والتاريخ تاريخ) والمحاذاة، وبيتجاهل الوزن:
عرض أعمدته على قد محتواها. حرف نمط تاريخ مالوش مقابل في Excel (المنطقة الزمنية `z`)، أو ساعة Excel هيعرضها بشكل تاني (`hh` من غير `a`)،
بيرمي `ReportException` باسم العمود.

التقريرين بيبقوا من اليمين لليسار لو العنوان أو أي رأس عمود فيه عربي (في Excel الورقة نفسها بتبقى من اليمين).
تقرير الـ PDF على A4 طولي. للتغيير:

<div dir="ltr">

```java
.parameter(PdfReportProvider.PAPER, "A5-landscape")        // أو كائن Paper
.parameter(PdfReportProvider.LANDSCAPE_FROM_COLUMNS, 8)   // من 8 أعمدة تنقلب الورقة بالعرض (v2.11.0)
.parameter(PdfReportProvider.RIGHT_TO_LEFT, true)
.parameter(ExcelReportProvider.RIGHT_TO_LEFT, true)       // اتجاه ورقة الـ Excel
```

</div>

في الـ PDF، الأرقام بفواصل الآلاف (`1,234,567.5`، `1,200.50`) والتواريخ بصيغة `2026-11-26` و`2026-11-26 10:30:00`،
والعمود اللي قيمه كلها أرقام (أو المتجمّع) بيتحاذى لنهاية السطر فالأرقام تيجي تحت بعض.

في Excel، الأرقام والمنطقيات والتواريخ بتتكتب بأنواعها الأصلية مش كنصوص. صف رأس الأعمدة بيفضل ظاهر وانت بتنزل
في الورقة وعليه أزرار الفلتر، فالورقة تتفرز وتتفلتر على طول. عرض كل عمود على قد رأسه ومحتواه لحد أقصى عرض في Excel
(255 حرف)، والعنوان مش داخل في الحساب. عشان التقرير الكبير يفضل سريع، النصوص بتتقاس في أول 500 صف بس: النص الأطول
بعدها بيتقص عند حافة العمود (والخلية فيها النص كله). الأرقام والتواريخ بتاخد عرضها في كل الصفوف، فمفيش رقم بيظهر `####`.

لو طلبت نوعًا وحدته مش على الـ classpath، `ReportException` بتقول لك تضيف أنهي dependency.

### جدول على الشاشة (`TableViewReport`)

أغلب شاشات التقارير في برنامج سطح المكتب `TableView`. `TableViewReport` (`smart-report-fx`) بيحوّله لنفس الطلب،
فـ«اطبع اللي الجدول ده عارضه» نداء واحد لـ PDF ولـ Excel:

<div dir="ltr">

```java
ReportRequest<Map<String, Object>> request = TableViewReport.of(customersTable)
        .title("أرصدة العملاء")
        .exclude(actionsColumn)                      // buttons, checkboxes
        .number(balanceColumn, "#,##0.00")           // a real number: at the end side, numeric in Excel
        .total(balanceColumn).totalsLabel("الإجمالى")
        .request();                                  // on the JavaFX thread; plain data afterwards

byte[] pdf = ReportService.generate(ReportType.PDF, request);
byte[] sheet = ReportService.generate(ReportType.EXCEL, request);
```

</div>

- الأعمدة هي الظاهرة، بترتيبها على الشاشة، بعناوينها وعرضها بنفس النسب. والعمود اللي من غير عنوان (عمود أزرار)
  بيتشال لوحده.
- نص الخلية هو اللي الـ cell factory بتاعها بيعرضه، فالتاريخ أو الحالة بيتطبعوا زي الشاشة.
- عمود `number` بيفضل رقم: بيتكتب بالنمط في الـ PDF، وكتنسيق خلية في Excel. ومفيش حاجة بتتجمع إلا اللي تتسمّى
  بـ `total`: الكود وحد الائتمان أرقام برضه.
- الصفوف هي عناصر الجدول زي ما الشاشة مرتباها ومفلتراها.
- وصف التقرير ممكن يبقى `Map` من اسم الحقل لقيمته، وده اللي بيطلع من هنا؛ وكودك يقدر يعمل نفس الشيء لبيانات
  مالهاش صنف.

### الإجمالي

علّم الأعمدة اللي تتجمع بـ `withTotal()`، والتقرير بياخد صف إجمالي تحت الجدول:

<div dir="ltr">

```java
ReportRequest<Expense> request = ReportRequest.<Expense>builder()
        .title("المصروفات")
        .data(expenses)
        .addColumn("item", "البيان")
        .addColumn(ColumnDefinition.of("amount", "المبلغ").withFormat("#,##0.00").withTotal())
        .addColumn(ColumnDefinition.of("vat", "الضريبة").withFormat("#,##0.00").withTotal())
        .totalsLabel("إجمالي المصروفات")   // اختياري: "الإجمالى" افتراضيًا، و"Total" في التقرير اللي من الشمال
        .build();
```

</div>

كل مجموع تحت عموده وبنمط العمود نفسه. الكلمة تحت أول عمود مش متجمّع (ولو كل الأعمدة متجمّعة، الصف من غير كلمة).
القيمة الفاضية (`null`) ما بتزوّدش حاجة. القيمة اللي مش رقم في عمود متجمّع (نص، تاريخ، `NaN`) بترمي
`ReportException` باسم العمود ورقم الصف، في التقريرين: الإجمالي اللي بيتخطاها كان هيطلع غلط ومحدش ياخد باله. من غير
بيانات الإجمالي صفر.

في الـ PDF صف الإجمالي زي `PdfTable.totals`: خط عريض على خلفية مميّزة. مجموعه بالظبط: القيم بتتجمع كـ `BigDecimal`،
والـ `double` أو `float` بالرقم العشري اللي بيظهر بيه (`0.1 + 0.2` مجموعهم `0.3`).

في Excel صف بخط عريض، فوقه خط وتحته خطين، بعد سطر فاضي من البيانات. كل مجموع هناك معادلة `=SUM(...)` حقيقية على صفوف
البيانات، فبيتغير مع أي تعديل في الورقة. والملف شايل قيمة المعادلة كمان، للبرامج اللي بتعرض الملف من غير ما تعيد
حسابه. القيمة دي بحساب Excel نفسه: الأرقام زي ما هي متخزنة في الخلايا (`double`، حوالي 15 رقم معنوي) متجمّعة من أول
صف لتحت، فإعادة الحساب ما بتغيرهاش. عشان كده إجمالي الـ Excel ممكن يختلف عن إجمالي الـ PDF اللي بالظبط في آخر خانات
`float` (الـ `0.1f` بتتخزن `0.10000000149011612`) أو رقم أطول من حوالي 15 خانة؛ في المبالغ بخانتين عشريتين وإجمالي
أقل من 15 خانة، الإجماليين واحد. الفلتر على الرأس والبيانات بس، والسطر الفاضي بيمنع Excel إنه ياخد صف الإجمالي في الترتيب. الصفين الزيادة داخلين
في حد الورقة (1,048,576 صف).

#### الإجمالي الفرعي لكل مجموعة

ابتداءً من `v2.10.0` يحدّد `groupBy` الخاصيةَ التي تُقسَّم الصفوف بحسبها إلى مجموعات، كما في كشف حساب مقسَّم حسب
العميل أو حسب الشهر. يأتي تحت كل مجموعة صفُّ إجمالي فرعي للأعمدة المعلَّمة بـ `withTotal()`، يحمل قيمةَ المجموعة،
ويبقى الإجمالي الكلي في نهاية الجدول:

<div dir="ltr">

```java
ReportRequest<Entry> request = ReportRequest.<Entry>builder()
        .title("كشف حساب العملاء")
        .data(entries)                       // مرتَّبة مسبقًا حسب العميل
        .addColumn("customer", "العميل")
        .addColumn("date", "التاريخ")
        .addColumn(ColumnDefinition.of("debit", "مدين").withFormat("#,##0.00").withTotal())
        .addColumn(ColumnDefinition.of("credit", "دائن").withFormat("#,##0.00").withTotal())
        .groupBy("customer")
        .subtotalLabel("إجمالى العميل: ")   // اختياري: "إجمالى: " افتراضيًا، و"Total: " في التقرير الذي يبدأ من اليسار
        .build();
```

</div>

لا تُرتَّب الصفوف: تبدأ مجموعة جديدة حيثما تتغير القيمة عن الصف السابق، فرتِّب البيانات حسب هذه الخاصية أولًا. ولكشف
حساب شهري، اجعل التقسيم بخاصية تحمل الشهر (من نوع `YearMonth` مثلًا). لا يُشترط أن تكون الخاصية عمودًا في التقرير،
فإن كانت كذلك ظهرت قيمتها في الكلمة بتنسيق عمودها. توضع الكلمة حيث توضع كلمة الإجمالي الكلي، أي تحت أول عمود غير
مجموع، وتليها قيمة المجموعة («إجمالى: أحمد»، «Total: Ahmed»). والقيمة الفارغة (`null`) مجموعة مستقلة تظهر هكذا:
«إجمالى: —». ويحتفظ كل إجمالي فرعي بتنسيق عموده كما يفعل الإجمالي الكلي. ويحتاج التقرير الذي فيه `groupBy` إلى عمود
واحد على الأقل معلَّم بـ `withTotal()`، وإلا رمى `ReportException`.

اجعل عمود المجموعة أول الأعمدة لتقع الكلمة تحته. وهناك خياران (v2.11.0) للتقريرين:

<div dir="ltr">

```java
.groupHeader(true)          // سطر بقيمة المجموعة فوق صفوفها
.pageBreakPerGroup(true)    // كل مجموعة تبدأ في صفحة جديدة: كشف كل عميل وحده
```

</div>

- في PDF يضع `groupHeader` عنوانًا بالقيمة فوق كل مجموعة، ولكل مجموعة جدولها برأس أعمدته؛ ولا يبقى العنوان وحده
  أسفل صفحة. ومع `pageBreakPerGroup` تبدأ كل مجموعة في صفحة جديدة، ويأتي الإجمالي الكلي تحت آخر مجموعة.
- في Excel يضيف `groupHeader` صفًّا بخط عريض فيه القيمة (في عمود المجموعة، فيُبقيه الفلتر على ذلك العمود مع صفوفه،
  أو في أول عمود)، ويضيف `pageBreakPerGroup` فاصل صفحات للطباعة بعد كل إجمالي فرعي.
- كلاهما يحتاج `groupBy`، وإلا رمى التقرير `ReportException`.

في ملف PDF يشبه صفُّ الإجمالي الفرعي صفَّ الإجمالي، ولا يبدأ صفحةً وحده أبدًا: إذا لم يتسع له المكان تحت آخر صف في
مجموعته، انتقل ذلك الصف معه إلى الصفحة التالية تحت رأس الجدول المكرَّر. ويُرسم فوق الإجمالي الكلي في التقرير المقسَّم
إلى مجموعات خطٌّ سميك وتحته خطان، حتى لا يُقرأ على أنه إجمالي فرعي آخر.

وفي Excel يكون الإجمالي الفرعي صفًّا بخط عريض فوقه خط وتحته خط، فيه معادلة `=SUBTOTAL(9, ...)` على صفوف مجموعته مع
قيمتها المحسوبة. ويصبح الإجمالي الكلي حينئذ `=SUBTOTAL(9, ...)` على الصفوف كلها: فالدالة `SUBTOTAL` تتجاهل
الإجماليات الفرعية الواقعة في نطاقها، فلا يُحسب شيء مرتين. وإذا كانت خاصية المجموعة عمودًا في التقرير، حمل صفُّ
الإجمالي الفرعي قيمةَ المجموعة نفسها في ذلك العمود، بنوع صفوفها وتنسيقها، ووُضعت الكلمة (`إجمالى`، `Total`) تحت
العمود التالي غير المجموع؛ وإن لم تكن عمودًا، وُضعت الكلمة كاملة حيث توضع كلمة الإجمالي الكلي. ويُحسب كل صف إجمالي
فرعي ضمن حد صفوف الورقة.

الورقة المقسَّمة إلى مجموعات وفلتر الرأس: تقع الإجماليات الفرعية بين صفوف البيانات، فيشملها الفلتر أيضًا. فإذا صُفّي
عمود المجموعة على عميل واحد بقيت صفوفه وإجماليه الفرعي ظاهرة، وجمع الإجمالي الكلي ما أبقاه الفلتر ظاهرًا فقط. أما
التصفية على عمود آخر فلا تُبقي إجماليًّا فرعيًّا إلا إذا طابقت خليتُه الشرط، غير أن كل إجمالي فرعي ظاهر لا يجمع إلا
الصفوف الظاهرة من مجموعته. وفرز الورقة المقسَّمة يخلط صفوف الإجماليات الفرعية بالبيانات ويُفسد نطاقاتها، كما يحدث مع
أمر الإجماليات الفرعية في Excel نفسه: فتراجع عن الفرز، أو استعمل التصفية بدلًا منه.

## JasperReports (قالب مصمم بصريًا)

<div dir="ltr">

```java
import com.smart.report.JasperExportFormat;

ReportRequest<Employee> request = ReportRequest.<Employee>builder()
        .data(employees)
        .template("reports/employee.jrxml") // ملف على القرص أو مورد على الـ classpath
        .parameter("ReportTitle", "تقرير الموظفين")
        .exportFormat(JasperExportFormat.PDF) // أو XLSX / HTML / CSV
        .build();

byte[] pdf = ReportService.generate(ReportType.JASPER, request);  // محتاج smart-report-jasper
```

</div>

`request.data()` بيتحوّل تلقائيًا لـ `JRBeanCollectionDataSource`، و`request.parameters()` بتتبعت كـ
report parameters (`$P{...}`). القوالب المصرَّفة بتتخزّن ويُعاد استخدامها.

**ما تحمّلش غير القوالب اللي بتثق فيها.** القالب كود: تعبيرات الـ `.jrxml` بتتصرّف وتتنفّذ، والـ `.jasper` جواه كود
متصرّف. استخدم القوالب اللي جاية مع برنامجك، وما تستخدمش أبدًا ملف مستخدم رفعه أو بعته. JasperReports 7 بيرفض `.jasper`
فيه class برّه القايمة بتاعته، قبل ما أي كود فيه يشتغل (‏CVE-2025-10492 و CVE-2026-6009، وما اتصلّحوش في الإصدار 6). بس
تعبيرات التقرير الحقيقي لسه بتتنفّذ.

### نقل القوالب لـ JasperReports 7

من `v3.0.0` الوحدة بتيجي بـ JasperReports 7 (‏7.1.1)، ولحد `v2.12.x` كانت بـ 6.21.5. ‏JasperReports 7 **ما بيقراش قوالب
الإصدار 6 واللي قبله**، والمكتبة دي ما تقدرش تحوّلها. لحد ما القالب يتحوّل، تقريره بيقف بـ `ReportException` بتسمّي
القالب وبتدلّك على هنا؛ فخليك على `v2.12.x` لحد ما تحوّلهم كلهم.

1. **احتفظ بنسخة** من كل قالب، ومن الورق اللي بيطبعه النهارده، عشان تقارن.
2. **‏`.jrxml`**: افتح كل واحد في [Jaspersoft Studio](https://community.jaspersoft.com/downloads/community-edition/) 7
   أو أحدث واحفظه. والتقارير الفرعية كمان، وقوالب الأشكال (`.jrtx`): الـ `.jrtx` القديم بيقف بـ
   "Unable to load template".
3. **‏`.jasper`**: صرّف الـ `.jrxml` المحفوظ من جديد بالإصدار 7، والتقارير الفرعية معاه. الملف المتصرّف ما بيتحوّلش،
   فلازم تلاقي الـ `.jrxml` بتاعه.
4. **الرسوم البيانية والباركود وحاجات تانية بقت وحدات لوحدها.** في الإصدار 6 كانت في jar واحد، أو بتشتغل لما مكتبتها
   تكون موجودة. ضيف الوحدة بنفس الإصدار اللي `smart-report-jasper` جايباه، `7.1.1`، والـ groupId هو
   `net.sf.jasperreports`:

   | القالب بيستخدم | ضيف |
   |---|---|
   | رسوم بيانية (JFreeChart)؛ والـ 3D بتطلع مسطّحة | `jasperreports-charts`، و`jasperreports-chart-themes` للـ theme |
   | باركود | `jasperreports-barcode4j` أو `jasperreports-barbecue` |
   | بيانات JSON | `jasperreports-json` |
   | ملف XLS / XLSX كمصدر بيانات | `jasperreports-excel-poi` |
   | XPath (بيانات XML) | `jasperreports-jaxen` |
   | دوال التقارير (`DATE` و`IF`...) | `jasperreports-functions` |
   | تعبيرات بـ JavaScript | `jasperreports-javascript` |
   | Data adapters | `jasperreports-data-adapters` |

   الرسم أو الباركود من غير وحدته بيقف بـ "Could not resolve type id": `'chart'` أو `'barcode4j:Code128'`. مصدّر الـ PDF والمصرّف
   جايين مع `smart-report-jasper`. والخرائط وأجزاء العارض التفاعلي و PL/SQL اتشالوا من JasperReports.
5. **ما تضيفش `jasperreports-pdf` بنفسك.** بيطلب نسخة OpenPDF مش على Maven Central (`1.3.43.jaspersoft.2`)؛
   و`smart-report-jasper` بتشغّله على OpenPDF بتاع Maven Central. و`jasperreports-groovy` فيه نفس المشكلة: محتاج مستودع
   Jaspersoft نفسه.
6. **كود برنامجك اللي بيستخدم JasperReports.** فيه حزم اتنقلت: `JRPdfExporter` بقى في `net.sf.jasperreports.pdf`.
   البرنامج اللي بيعدّي من `ReportService` ما بيغيّرش حاجة.
7. **قارن** الورق بالنسخ. على 83 قالب بالصيغتين، بنص عربي وإنجليزي، 7.1.1 طلّع نفس الـ PDF والـ XLSX والـ CSV بتاع
   6.21.5، كل حرف في مكانه وبخطه. الفرق الوحيد كان في الـ HTML: الخط الأفقي بيترسم كحد سفلي للخانة بدل الحد العلوي.

اللي الوحدة بتعمله للعربي زي ما هو: الخط، والارتفاعات اللي في القسم الجاي، والتحذيرات.

### العربي في الـ PDF

الـ PDF بيرسم كل حرف من خط مضمَّن في الملف. الخط اللي JasperReports بيستخدمه لما القالب ما يسمّيش خطًا
(`SansSerif`، وبيترسم Helvetica) ما فيهوش عربي، فالنص العربي كان بيختفي من الـ PDF من غير أي خطأ.
`smart-report-jasper` فيها **Noto Naskh Arabic** (عادي وعريض، نفس خط `smart-report-pdf`) كـ font extension
لـ JasperReports، والقالب بيختار خطه كده:

- **القالب اللي ما بيسمّيش خطًا** (أو بيسمّي `SansSerif`) مش محتاج حاجة. حروفه العربية وأرقامه الهندية وعلامات
  الترقيم العربية (، ؛ ؟) بتترسم بـ Noto Naskh Arabic، والعريض منها بالملف العريض، من اليمين للشمال. أي حرف تاني
  بيفضل بخط JasperReports الافتراضي، فالتقرير اللي مفيهوش عربي بيطلع زي ما كان بالظبط.
- **القالب اللي بيسمّي خطًا** بيفضل بخطه، وكذلك البرنامج اللي غيّر خط JasperReports الافتراضي
  (`net.sf.jasperreports.default.font.name`). لو الخط ده ما فيهوش عربي، حط `fontName="Noto Naskh Arabic"` على
  الخانات اللي فيها عربي: نصها كله بيترسم بيه ساعتها، اللاتيني كمان، والعريض بيتسمّك.
- **سيب مساحة للعربي.** سطر Noto Naskh طوله حوالي 1.7 من حجم الخط (مكان للتشكيل): خانة 10 نقطة محتاجة 18 نقطة،
  وعنوان 18 نقطة محتاج 31 نقطة. JasperReports ما بيطبعش أي حاجة من نص أول سطر فيه أطول من خانته، فـ
  `ReportService` بيعبّي بـ `ArabicTextMeasurerFactory`، واللي بيغيّر الحالة دي بس. في خانة ما بتكبرش (`textAdjust`
  بـ `CutText`، الافتراضي)، النص العربي اللي ما دخلش منه ولا سطر بيترسم أول سطر فيه برضه لو الخانة على الأقل حوالي
  1.15 من حجم الخط (خانة بتشيل نفس السطر باللاتيني): الخانة بتفضل بمقاسها، ولو أقصر من حوالي 1.5 من حجم الخط
  ذيول حروف زي ي و ج ممكن تعدّي حافتها التحتانية. النص اللي لسه مش بيطلع منه حاجة، بأي لغة، بيتسجّل له تحذير
  في الـ log باسم التقرير والخانة؛ وكذلك السطر اللي اترسم أطول من خانته. النص اللي بيدخل، والنص اللي مفيهوش عربي،
  والخانات اللي بـ `StretchHeight` و `ScaleFont` بيطلعوا زي ما كانوا بالظبط. البرنامج اللي بيعبّي بـ
  `JasperFillManager` بنفسه يقدر يحط
  `net.sf.jasperreports.text.measurer.factory=com.smart.report.jasper.ArabicTextMeasurerFactory`.

الـ extension متسجّل بـ `jasperreports_extension.properties` في جذر الـ jar. الـ fat jar لازم يدمج الملف ده من كل
الـ jars بدل ما يسيب واحد بس (maven-shade-plugin: `AppendingTransformer`). ولو `jasperreports-fonts` (DejaVu) على
الـ classpath، الـ `SansSerif` بتاعه بيغلب والخط الافتراضي بيرجع من غير عربي: سمّي `DejaVu Sans` أو
`Noto Naskh Arabic` في القالب.

## مع Claude Code

المجلد `claude-skill/pdf-print` فيه skill يربط المكتبة بأي مشروع حالي أو جديد: الاعتماد، بناء المستند من
بيانات البرنامج، نافذة المعاينة، والاختبار. انسخه إلى `~/.claude/skills/` ثم قل لـ Claude: «ضيف طباعة PDF
للفاتورة» أو «اعمل معاينة قبل الطباعة».

## الترقية من 2.x

- `smart-report-jasper` بقت بـ JasperReports 7، وده ما بيقراش قوالب الإصدار 6: شوف
  [نقل القوالب لـ JasperReports 7](#نقل-القوالب-لـ-jasperreports-7).
- **الحرف اللي مش في ولا خط بيوقّف الـ PDF** بدل ما يتطبع `?`: إيموجي في اسم صنف مثلًا
  ([إيه اللي بيقف، وإزاي ترجّع `?`](#الخط)). قبل ما ترقّي محل، دوّر في الـ log بتاعه على `No PDF font has a glyph for`،
  تحذير 2.x: كل واحد منهم مستند هيقف. اعرض للمستخدم الحرف والنص من الـ `MissingGlyphException`، وشيل
  `failOnMissingGlyphs(true)`: بقى هو الافتراضي.
- المسافة اللي ولا خط يعرفها (U+2028 و U+3000...) والـ tab أو السطر الجديد في اسم صنف الملصق كانوا بيتطبعوا `?`؛ دلوقتي
  مسافة، و U+2028 في مستند سطر جديد. والإيموجي في نص عربي كان بيتطبع `??`؛ دلوقتي حرف واحد.
- **طريقة كتابة المستند انتقلت لـ [`PdfOptions`](#الخيارات-pdfoptions)**، والدوال اللي في الجدول اتشالت من
  `PdfDocument`؛ والـ compiler بيسمّي كل نداء. كل واحدة بقت الدالة اللي بنفس الاسم وقبلها `with`، جوّه
  `options(o -> ...)`: `document.printerDpi(203).compactRows(true)` بقت
  `document.options(o -> o.withPrinterDpi(203).withCompactRows(true))`. والبرنامج اللي بيحط نفس الخيارات على كل
  مستند يقدر يحطها في `PdfOptions` واحد ويديه لـ `options(...)`.

  <div dir="ltr">

  | 2.x, on `PdfDocument` | 3.0.0, on `PdfOptions` |
  |---|---|
  | `style`, `font`, `failOnMissingGlyphs`, `textScale`, `compactRows`, `totalsFontSize` | `withStyle`, `withFont`, `withFailOnMissingGlyphs`, `withTextScale`, `withCompactRows`, `withTotalsFontSize` |
  | `pageNumbers`, `pageNumberStyle`, `letterheadOnEveryPage` | `withPageNumbers`, `withPageNumberStyle`, `withLetterheadOnEveryPage` |
  | `prePrinted`, `plainPaper`, `printedOn`, `printedBy` | `withPrePrinted`, `withPlainPaper`, `withPrintedOn`, `withPrintedBy` |
  | `showLetterhead`, `showTitle`, `showSubtitle` | `withLetterheadShown`, `withTitleShown`, `withSubtitleShown` |
  | `arabicIndicDigits`, `printerDpi`, `pdfA3` | `withArabicIndicDigits`, `withPrinterDpi`, `withPdfA3` |

  </div>

  و`ReportLook.applyTo` والمستندات الجاهزة و`PdfLabels` و`PdfBatch` و`PdfPrinter` و`PdfPreview` بيتنادوا زي الأول.
  فرق واحد: `withStyle(null)` بيرجّع شكل الورقة، و`style(null)` كان بيرمي خطأ.

## الترقية من 1.0

- المكتبة بقت وحدات: بدّل `smart-report-plugin` بالوحدة اللي بتستخدمها (`smart-report-pdf` / `-excel` / `-jasper`).
- `JasperExportFormat` اتنقل من `com.smart.report.jasper` لـ `com.smart.report`.
- لو كاتب `ReportProvider` خاصًا بيك: زاد عليه `type()`، وبيتسجّل في `META-INF/services/com.smart.report.ReportProvider`.
- تقرير الـ PDF العام بقى يلتف النص الطويل بدل تقطيعه بـ `...`، والتقرير العربي جدوله من اليمين.

## الاختبارات والبناء

<div dir="ltr">

```bash
./mvnw test       # كل الوحدات
./mvnw verify     # الاختبارات، ومقارنة API كل وحدة بآخر إصدار
./mvnw install    # يبني الوحدات وينزّلها في المستودع المحلي
```

</div>

`./mvnw` (أو `mvnw.cmd` من موجه أوامر ويندوز) بينزّل Maven 3.10.2 ويشغّله، وهو نفس الـ Maven اللي JitPack بيبني بيه
المكتبة. خطوات الإصدار، واللي يتعمل لو JitPack ما قدرش يبني إصدار: [RELEASING.md](RELEASING.md).
وكل وحدة بتبني كمان jar للكود وjar للتوثيق (javadoc) من v2.11.0، فالـ IDE بيعرض التوثيق؛ و`{@link}` بايظ في تعليق
بيوقّف البناء.

والـ CI بيشغّل المكتبة كمان بالطريقة اللي برنامج بنظام الوحدات بيحمّلها بيها
([module-path-check.sh](.github/scripts/module-path-check.sh): برنامج صغير له `module-info` وكل الـ jars على الـ
module path)، وبيشغّل اختبارات JavaFX مرة تانية على JavaFX 25. و`ReceiptPrintTimeTest` بيقيس الإيصال بياخد قد إيه
لحد ما يوصل خدمة الطباعة، وبيكتب الأرقام في `smart-report-pdf/target/receipt-print-time.txt`: على لابتوب مطوّر،
إيصال 10 سطور على لفة 80 مم بيتبني ويتسلّم في حوالي 65 ملّي ثانية، و60 سطر في حوالي 180، بعد حوالي 130 و250
لأول واحد. واللي الطابعة ودرايفرها بيزوّدوه بيتقاس في فحص الأجهزة على جهازك.

اختبارات الـ PDF بتقرا **مواضع** الحروف المرسومة مش النص المستخرج بس: عيوب الاتجاه (عمود في الناحية
الغلط، إجمالي تحت عمود تاني، آخر الجملة في السطر الأول) ما بتظهرش في النص.

واللي الاختبارات ما تقدرش تتأكد منه (طابعة حرارية حقيقية بتقص بين النسخ، ودرج النقدية، وباركود بيتقري بالماسح، وملصقات على
ورق ملصقات حقيقي) ليه فحص بإرشادات تشغّله بنفسك على أجهزتك: [docs/HARDWARE-CHECK.md](docs/HARDWARE-CHECK.md).

## الرخص

المشروع مرخّص تحت [Apache License 2.0](LICENSE) (وشوف كمان [NOTICE](NOTICE))؛ الإصدارات 3.1.0 وما قبلها
اتنشرت تحت MIT License. الخط المضمَّن Noto Naskh Arabic مرخّص تحت
[SIL Open Font License 1.1](smart-report-pdf/src/main/resources/com/smart/report/pdf/fonts/OFL.txt). الرموز اللي
مش فيه بتترسم من Liberation Sans، اللي جاي جوّه jar الـ PDFBox بنفس الرخصة (شوف `META-INF/LICENSE` في PDFBox)؛
والـ PDF اللي بيستخدمها بيتضمّن فيه جزء منه.

</div>
