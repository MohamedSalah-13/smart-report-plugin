# تقييم المشروع: smart-report-plugin

- **تاريخ المراجعة:** 2026-11-29، على 2.11.1. هي مراجعة جديدة لأن 2.11 أضاف قرابة نصف حجم المكتبة؛ المراجعة السابقة كانت تحديثًا على 2.10.0 في 2026-11-28.
- **الإصدار:** 2.11.1 (الوسم `v2.11.1`)، وما بعده على `master` أداة فحص الأجهزة فقط ([#80](https://github.com/MohamedSalah-13/smart-report-plugin/pull/80)). 2.11.0 أغلق 18 issue من [#33](https://github.com/MohamedSalah-13/smart-report-plugin/issues/33) إلى [#54](https://github.com/MohamedSalah-13/smart-report-plugin/issues/54) (PRs من [#56](https://github.com/MohamedSalah-13/smart-report-plugin/pull/56) إلى [#75](https://github.com/MohamedSalah-13/smart-report-plugin/pull/75))، و 2.11.1 أصلح باركود EAN-13 على الملصق ([#77](https://github.com/MohamedSalah-13/smart-report-plugin/pull/77)).
- **ما شُغّل:** `./mvnw verify` على Windows و JDK 21: **852 اختبارًا** بلا فشل ولا تخطٍّ (api 329، pdf 346، excel 82، fx 54، jasper 41)، و japicmp بلا تغيير غير متوافق مع v2.11.1، و javadoc jar لكل وحدة مع doclint. وجُرّبت دفعة PDF/A-3 بـ veraPDF لهذه المراجعة (البند 🟠 1). وقُرئت نتيجة أول تشغيل لفحص الأجهزة على جهاز صاحب المشروع (XP-80C و XP-330B).

## الخلاصة

- **ما هو:** مكتبة Java 21 للتقارير والطباعة للبرامج العربية، أساسها محرك PDF مبني على PDFBox، ومعه نافذة معاينة JavaFX، وإعدادات طباعة لكل نوع مستند، ومستندات جاهزة (فاتورة وإيصال وكشف حساب وسند)، وملصقات، وطباعة حرارية، وتقرير Excel عام، وتقارير Jasper. الحجم نحو 15,000 سطر كود في 82 ملفًا و5 وحدات Maven، ونحو 13,600 سطر اختبار.
- **الحكم:** المكتبة صارت تغطي ما تكتبه برامج المحلات حول الطباعة بنفسها، والاختبارات تحمي ما تقدر عليه (مواضع الحروف، ولقطات التخطيط، و veraPDF، والطابعة الوهمية). لكن جزءًا متزايدًا من الميزات لا يُختبر إلا على جهاز حقيقي، وأول تشغيل لأداة الفحص لم يكتمل. ووُجد خلل حقيقي واحد: دفعة PDF/A-3 لا تخرج PDF/A.
- **أهم شيء الآن:** إصلاح دفعة PDF/A-3، ثم فحص الأجهزة كاملًا على طابعة الإيصالات وطابعة A4 حقيقية قبل أي ميزة جديدة.

## نقاط القوة

1. **صحة العربي مختبرة بمواضع الحروف لا بالنص فقط.** اختبارات PDF تقرأ إحداثيات كل حرف وعرضه ([Glyphs.java:16](../smart-report-pdf/src/test/java/com/smart/report/pdf/Glyphs.java#L16))، لأن أخطاء الاتجاه لا تظهر في النص المستخرج. والأرقام العربية (`١٢٣`) تُبدَّل بعد ترتيب الاتجاه ([Typesetter.java:51](../smart-report-pdf/src/main/java/com/smart/report/pdf/Typesetter.java#L51))، فيبقى كل رقم في مكانه، والاختبار يقارن موضعه بموضع الرقم اللاتيني. وقد تبيّن أن مستخرج نص PDFBox يعيد ترتيب الأرقام العربية، فلم يكن الاعتماد على النص المستخرج ليصلح.
2. **شبكات أمان أوسع من قبل.**
   - japicmp يقارن الواجهة بآخر إصدار في كل بناء.
   - لقطات المواضع صارت 36: العشرون القديمة، و16 للمستندات الجاهزة بالعربي والإنجليزي ([ReadyDocumentsTest.java:90](../smart-report-pdf/src/test/java/com/smart/report/pdf/ReadyDocumentsTest.java#L90)).
   - ناتج PDF/A-3 يُفحص بـ veraPDF، المدقق المرجعي، مع اختبار ضابط يتأكد أن المستند نفسه بلا `pdfA3` يفشل ([PdfA3Test.java:98](../smart-report-pdf/src/test/java/com/smart/report/pdf/PdfA3Test.java#L98)).
   - الباركود يُرسم بدقة الطابعة نفسها، ويُعدّ كل خط بالبكسل، ثم يقرؤه ZXing ([PrinterDotsTest.java:106](../smart-report-pdf/src/test/java/com/smart/report/pdf/PrinterDotsTest.java#L106)).
   - أداة فحص الأجهزة تعمل كاملة بلا طابعات في كل بناء ([HardwareCheckTest.java:20](../smart-report-fx/src/test/java/com/smart/report/fx/manual/HardwareCheckTest.java#L20))، وتشغيلها التجريبي وجد خلل EAN-13 قبل أن يصل إلى طابعة ([#77](https://github.com/MohamedSalah-13/smart-report-plugin/pull/77)).
3. **قواعد الصفحات ما زالت في مكان واحد.** دخلت الصورة في المستند وباركود EAN-13 ومحتوى المستندات الجاهزة كلها على عقد الأجزاء ([Part.java:12](../smart-report-pdf/src/main/java/com/smart/report/pdf/Part.java#L12)) دون قاعدة صفحات جديدة في `PageWriter`. أما الملصقات فصفحات ثابتة المقاس لها رسّامها، لا مستند ينقسم.
4. **عمق في الطباعة الحرارية والمحلات.**
   - كل خط في الباركود عدد صحيح من نقاط الطابعة ([SymbolParts.java:215](../smart-report-pdf/src/main/java/com/smart/report/pdf/SymbolParts.java#L215)).
   - نسخ الإيصال على اللفة كل واحدة في مهمة مستقلة لتُقص ([PdfPrinter.java:133](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfPrinter.java#L133)).
   - درج النقدية بأمر ESC/POS، مع رسالة واضحة حين لا يقبل الدرايفر بايتات خام ([PdfPrinter.java:202](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfPrinter.java#L202)).
   - كود المستند يُقرأ حتى لو كتبه الماسح بأرقام عربية ([DocumentCode.java:108](../smart-report-api/src/main/java/com/smart/report/util/DocumentCode.java#L108)).

   هذه أشياء كان كل برنامج يكتبها بنفسه.
5. **مسار الطباعة في البرنامج صار نداءً واحدًا.** إعداد نوع المستند يُقرأ وقت الطباعة لا مرة لعمر الشاشة ([PrintSettings.java:104](../smart-report-api/src/main/java/com/smart/report/print/PrintSettings.java#L104))، و `PdfPreview.print` يطبع أو يعاين أو يحفظ أو يسأل ([PdfPreview.java:457](../smart-report-fx/src/main/java/com/smart/report/fx/PdfPreview.java#L457)). والطابعة الغائبة تفتح المعاينة بسطر تنبيه، ولا يذهب المستند إلى طابعة أخرى بصمت ([PdfPreview.java:545](../smart-report-fx/src/main/java/com/smart/report/fx/PdfPreview.java#L545)).
6. **التوثيق يُقرأ لغير العرب، ولا يكسر البناء بصمت.**
   - توثيق الواجهة العامة كله بالإنجليزية (58 ملفًا)، ويُبنى منه javadoc jar، و doclint يوقف البناء عند رابط مكسور ([pom.xml:184](../pom.xml#L184)).
   - README بلغتين، و `RELEASING.md` لخطوات الإصدار، و [HARDWARE-CHECK.md](HARDWARE-CHECK.md) للفحص اليدوي.
7. **الأخطاء ما زالت تفشل بصوت عالٍ.** أمثلة من 2.11:
   - ملصق أصغر من باركوده (باسم الصنف).
   - رمز لا يتسع بعدد صحيح من النقاط (بالدقة وعدد النقاط).
   - إعداد طباعة على ورقة لا يأخذها نوعه.
   - مرفق باسم مكرر.

## نقاط الضعف

| الخطورة | المعنى |
|---------|--------|
| 🔴 حرجة | خطر على البيانات أو الأمان أو صحة النتائج |
| 🟠 مهمة | تعطل التطوير أو تسبب أخطاء متكررة |
| 🟡 تحسين | جودة وصيانة، لا ضرر عاجل |

### 🔴 حرجة

لا شيء.

### 🟠 مهمة

**1. دفعة من مستندات PDF/A-3 لا تخرج PDF/A، ولا يقال ذلك.**

- `PdfBatch` يبني كل مستند وحده ثم يدمج الصفحات بـ `PDFMergerUtility` ([PdfBatch.java:108](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfBatch.java#L108)). الملفات المرفقة تبقى، لكن ربطها بالمستند (`/AF` في الكتالوج، [PdfArchive.java:43](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfArchive.java#L43)) يضيع في الدمج.
- جُرّب لهذه المراجعة: دفعة من مستندين بـ `pdfA3(true)` ومرفق لكل منهما يرفضها veraPDF بالبند 6.8 (علاقة الملف المرفق بالمستند)، والمرفقان موجودان في الملف.
- الأثر: برنامج يؤرشف فواتير اليوم كدفعة واحدة يظن أنها PDF/A-3 وليست كذلك. والاختبارات تغطي المستند الواحد فقط.
- **اتجاه الحل:** أن تبني الدفعة `/AF` والبيانات الوصفية بعد الدمج، أو ترفض `pdfA3` داخل دفعة برسالة واضحة، مع اختبار veraPDF للدفعة.

**2. ميزات تصل إلى المستخدمين قبل أن تُجرَّب على جهاز.**

- 2.11.0 أضاف درج النقدية، والقص بين النسخ، والطباعة على الوجهين، وخطوط الباركود بنقاط الطابعة، والملصقات. هذه كلها لا تثبتها إلا طابعة حقيقية.
- الدليل: خلل EAN-13 على ملصق 40 مم صدر في 2.11.0 ووجده التشغيل التجريبي لأداة الفحص بعد الإصدار ([#77](https://github.com/MohamedSalah-13/smart-report-plugin/pull/77)). وأول تشغيل على الأجهزة لم يُثبت الماسح ولا الدرج ولا القص، بسبب مشكلات في إدخال الأداة نفسها أُصلحت بعده في [#80](https://github.com/MohamedSalah-13/smart-report-plugin/pull/80)، وطُبعت فحوص A4 على «Microsoft Print to PDF» لا على ورق.
- **اتجاه الحل:** تشغيل [HARDWARE-CHECK.md](HARDWARE-CHECK.md) كاملًا قبل كل إصدار يمس الطباعة، وإضافته خطوةً في `RELEASING.md`.

### 🟡 تحسين

**1. Jasper مثبَّت على 6.x** ([dependabot.yml:18](../.github/dependabot.yml#L18)). القرار ما زال صحيحًا، لكنه يجرّ مكتبات قديمة. والحل في إصدار رئيسي ([#37](https://github.com/MohamedSalah-13/smart-report-plugin/issues/37)).

**2. الحرف الناقص ما زال `?` افتراضيًا** ([PdfDocument.java:130](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfDocument.java#L130)). التوصية بالوضع الصارم موجودة في README، وجعله الافتراضي ينتظر الإصدار الرئيسي ([#38](https://github.com/MohamedSalah-13/smart-report-plugin/issues/38)).

**3. تكرار صغير في الكود الجديد.**

- `letterhead(...)` مكتوبة ثلاث مرات بالنص نفسه في بُناة الفاتورة والكشف والسند ([Invoice.java:171](../smart-report-pdf/src/main/java/com/smart/report/pdf/Invoice.java#L171)، [AccountStatement.java:118](../smart-report-pdf/src/main/java/com/smart/report/pdf/AccountStatement.java#L118)، [Voucher.java:110](../smart-report-pdf/src/main/java/com/smart/report/pdf/Voucher.java#L110)).
- حلقة رسم خطوط Code 128 موجودة في المستند وفي الملصق ([SymbolParts.java:179](../smart-report-pdf/src/main/java/com/smart/report/pdf/SymbolParts.java#L179)، [PdfLabels.java:475](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfLabels.java#L475)).

إصلاح يُطبَّق على نسخة وينسى الأخرى هو الخطر هنا. اختيار عرض الخط وحده صار مشتركًا (`fitModule`).

**4. `PdfDocument` يجمع المحتوى والإعدادات معًا.**

- 882 سطرًا. بجانب دوال المحتوى (العنوان والجدول والصورة) صار فيه إعدادات تخص طريقة الكتابة لا المحتوى: `printerDpi` ([PdfDocument.java:350](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfDocument.java#L350))، و `pdfA3` ([PdfDocument.java:318](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfDocument.java#L318))، و `totalsFontSize` ([PdfDocument.java:269](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfDocument.java#L269))، والأرقام العربية، وسطر الطباعة، والورق المطبوع.
- لا ضرر الآن، لكن كل خيار جديد يمر من هنا. وقاعدة الإضافة في `RELEASING.md` تمنع حمل هذه الخيارات إلى `PdfStyle`.

**5. الواجهة العامة كبرت، وكل ما فيها مجمّد بـ japicmp.**

- في حزمة `com.smart.report.pdf` وحدها 25 نوعًا عامًا، المحرك والمستندات الجاهزة والملصقات معًا.
- كل دالة عامة الآن لا تُحذف ولا تتغير إلا في إصدار رئيسي. والمستندات الجاهزة جديدة ولم تستعملها برامج حقيقية بعد.

**6. كل ميزة موثّقة ثلاث مرات.**

- README بالإنجليزية (1,081 سطرًا)، و README.ar.md (1,189)، و `SKILL.md` (591).
- تغيير قاعدة واحدة يمسّ ثلاثة ملفات، كما حدث في حد خطوط EAN-13 في 2.11.1. لا فحص آليًا يتأكد أنها متفقة.

**7. الـ records العامة ما زالت موضعية.** `PdfStyle` له 18 مكوّنًا ([PdfStyle.java:29](../smart-report-pdf/src/main/java/com/smart/report/pdf/PdfStyle.java#L29)). القاعدة المكتوبة اتُّبعت في 2.11 كله: الخيارات الجديدة دوال `with…` و `ReportLook` وصنفًا جديدًا، لا مكوّنات.

**الأمان:** لا جديد يستحق بندًا. الملفات المرفقة تُضمَّن كما هي ولا تُنفَّذ، و `PrintSettingsStore` يحفظ نصًا في Preferences المستخدم، وقوالب Jasper ما زالت كودًا يُعامَل كمصدر موثوق.

## أفكار التطوير

### تحسينات تقنية

| الفكرة | من يستفيد ولماذا | الأثر | الجهد | تعتمد على |
|---|---|---|---|---|
| إصلاح دفعة PDF/A-3، مع اختبار veraPDF للدفعة | من يؤرشف فواتير اليوم ملفًا واحدًا (🟠 1) | عالٍ | صغير | — |
| فحص الأجهزة خطوة في `RELEASING.md` قبل كل إصدار يمس الطباعة | كل مستخدمي الطباعة الحرارية والملصقات (🟠 2) | عالٍ | صغير | أداة الفحص ✅ |
| دالة واحدة لرسم خطوط Code 128، وبيانات الترويسة مشتركة بين المستندات الجاهزة | من يصلح خللًا في أحدهما (🟡 3) | منخفض | صغير | — |
| فحص المكتبات (`deps-check`): PDFBox 3.0.8 و POI 6.0.0 و ZXing 3.5.4 و JavaFX | الأمان والصيانة؛ لم يُفحص في هذه المراجعة | متوسط | صغير | — |
| إصدار 3.0: Jasper 7 ([#37](https://github.com/MohamedSalah-13/smart-report-plugin/issues/37))، والوضع الصارم افتراضيًا ([#38](https://github.com/MohamedSalah-13/smart-report-plugin/issues/38))، وفرصة لترتيب الحزم وفصل إعدادات الكتابة عن `PdfDocument` | المكتبة على المدى الطويل (🟡 1، 2، 4، 5) | متوسط | كبير | استعمال 2.11 في برنامج حقيقي أولًا |
| النشر على Maven Central (الباقي من [#36](https://github.com/MohamedSalah-13/smart-report-plugin/issues/36)) | من لا يريد JitPack؛ نقطة فشل أقل | متوسط | متوسط | حساب Central ومفتاح توقيع عند صاحب المشروع |

### ميزات للمنتج

| الفكرة | من يستفيد ولماذا | الأثر | الجهد | تعتمد على |
|---|---|---|---|---|
| استعمال 2.11 في أحد برامج سطح المكتب: إعداد الطباعة، والفاتورة والإيصال الجاهزان، والملصقات بدل كودها الحالي | البرنامج يخسر كودًا، والمكتبة تُختبر في استخدام حقيقي قبل أن تُجمَّد في 3.0 | عالٍ | متوسط | — |
| مستندات جاهزة أخرى على نموذج الفاتورة: عرض سعر، وإذن صرف أو استلام مخزن بلا أسعار، وأمر شراء | كل برنامج محاسبي ومخزني؛ الفرق عنوان وأعمدة | متوسط | صغير | المستندات الجاهزة ✅ |
| فاتورة بلغتين في الصفحة نفسها: عناوين الأعمدة والحقول بالعربي والإنجليزي | محلات الخليج والفاتورة الضريبية السعودية | متوسط | متوسط | المستندات الجاهزة ✅ |
| رمز الإيصال الإلكتروني المصري | البرامج في مصر؛ المكتبة تبني رمز الفاتورة السعودية فقط ([ZatcaQr](../smart-report-api/src/main/java/com/smart/report/util/ZatcaQr.java)) | متوسط | يحتاج دراسة المواصفة أولًا | — |

## التوصية

1. **إصلاح دفعة PDF/A-3 (🟠 1) في 2.11.2.** هو الخلل الوحيد المؤكَّد في صحة الناتج، وإصلاحه صغير، ومن يعتمد على الأرشفة لا يعرف بوجوده.
2. **فحص الأجهزة كاملًا على XP-80C وطابعة A4 حقيقية (🟠 2).** نصف ميزات 2.11 لا يثبتها غير ذلك، وآخر مرة وجد الفحص خللًا قبل أن يراه أحد.
3. **ثم استعمال 2.11 في برنامج حقيقي قبل التخطيط لـ 3.0.** الإصدار الرئيسي هو الفرصة الوحيدة لتغيير الواجهة، والأفضل أن يُبنى على ما ظهر في الاستعمال لا على التوقع.

## ما تغير منذ المراجعة السابقة

المراجعة السابقة (على 2.10.0) لم تجد بندًا حرجًا ولا مهمًا، ووجدت أربعة تحسينات، ثم أضافت 12 فكرة من كود الطباعة في البرامج المستخدِمة. الحالة الآن:

| البند في المراجعة السابقة | الحالة | الإصدار | PR |
|---|---|---|---|
| 🟡 Jasper مثبَّت على 6.x | ⏳ باقٍ (🟡 1) | — | — |
| 🟡 الحرف الناقص `?` افتراضيًا | ⏳ باقٍ (🟡 2)؛ التوصية في README كانت موجودة | — | — |
| 🟡 التوثيق للغرباء والتوزيع | ✅ في أغلبه: javadoc jar، والتوثيق العام بالإنجليزية. Maven Central باقٍ | 2.11.0 | [#73](https://github.com/MohamedSalah-13/smart-report-plugin/pull/73)، [#75](https://github.com/MohamedSalah-13/smart-report-plugin/pull/75) |
| 🟡 الـ records موضعية | ⏳ باقٍ (🟡 7)، والقاعدة اتُّبعت | — | — |

ومن أفكار التطوير، كلها صدرت في 2.11.0 عدا ما ذُكر:

| الفكرة | PR |
|---|---|
| ملصقات الباركود و EAN-13 ([#33](https://github.com/MohamedSalah-13/smart-report-plugin/issues/33))، وأصلح 2.11.1 عرضها على ملصق 40 مم | [#63](https://github.com/MohamedSalah-13/smart-report-plugin/pull/63)، [#77](https://github.com/MohamedSalah-13/smart-report-plugin/pull/77) |
| تنسيق الخلية وصورة في المستند ([#34](https://github.com/MohamedSalah-13/smart-report-plugin/issues/34)، [#35](https://github.com/MohamedSalah-13/smart-report-plugin/issues/35)) | [#64](https://github.com/MohamedSalah-13/smart-report-plugin/pull/64) |
| الأرقام العربية ([#39](https://github.com/MohamedSalah-13/smart-report-plugin/issues/39)) | [#69](https://github.com/MohamedSalah-13/smart-report-plugin/pull/69) |
| عنوان أو صفحة لكل مجموعة ([#40](https://github.com/MohamedSalah-13/smart-report-plugin/issues/40)) | [#67](https://github.com/MohamedSalah-13/smart-report-plugin/pull/67) |
| مدى الصفحات والوجهين ([#41](https://github.com/MohamedSalah-13/smart-report-plugin/issues/41)) | [#65](https://github.com/MohamedSalah-13/smart-report-plugin/pull/65) |
| إعداد الطباعة لكل نوع مستند والطريق الذي يطبّقه ([#43](https://github.com/MohamedSalah-13/smart-report-plugin/issues/43)، [#44](https://github.com/MohamedSalah-13/smart-report-plugin/issues/44)) | [#61](https://github.com/MohamedSalah-13/smart-report-plugin/pull/61)، [#62](https://github.com/MohamedSalah-13/smart-report-plugin/pull/62) |
| شكل التقرير يختاره المحل مرة ([#45](https://github.com/MohamedSalah-13/smart-report-plugin/issues/45)) | [#71](https://github.com/MohamedSalah-13/smart-report-plugin/pull/71) |
| مستندات جاهزة ([#46](https://github.com/MohamedSalah-13/smart-report-plugin/issues/46)) | [#72](https://github.com/MohamedSalah-13/smart-report-plugin/pull/72) |
| الطابعات الحرارية: مهمة لكل نسخة، ودرج النقدية، والمقاسات المعلنة ([#47](https://github.com/MohamedSalah-13/smart-report-plugin/issues/47)) | [#66](https://github.com/MohamedSalah-13/smart-report-plugin/pull/66) |
| خطوط الباركود بنقاط الطابعة ([#48](https://github.com/MohamedSalah-13/smart-report-plugin/issues/48)) | [#60](https://github.com/MohamedSalah-13/smart-report-plugin/pull/60) |
| كود مستند يُقرأ بالماسح ([#49](https://github.com/MohamedSalah-13/smart-report-plugin/issues/49)) | [#59](https://github.com/MohamedSalah-13/smart-report-plugin/pull/59) |
| التفقيط: 12 عملة والمبلغ السالب ([#50](https://github.com/MohamedSalah-13/smart-report-plugin/issues/50)) | [#57](https://github.com/MohamedSalah-13/smart-report-plugin/pull/57) |
| المعاينة لأي PDF، وسطر التنبيه، وأيقونة النافذة ([#51](https://github.com/MohamedSalah-13/smart-report-plugin/issues/51)) | [#62](https://github.com/MohamedSalah-13/smart-report-plugin/pull/62)، [#68](https://github.com/MohamedSalah-13/smart-report-plugin/pull/68) |
| PDF/A-3 مع XML الفاتورة الإلكترونية ([#52](https://github.com/MohamedSalah-13/smart-report-plugin/issues/52))، والدفعة باقية (🟠 1) | [#70](https://github.com/MohamedSalah-13/smart-report-plugin/pull/70) |
| QR والباركود كصورة PNG ([#53](https://github.com/MohamedSalah-13/smart-report-plugin/issues/53)) | [#58](https://github.com/MohamedSalah-13/smart-report-plugin/pull/58) |
| اسم ملف آمن وصفحة بالعرض للتقرير العريض ([#54](https://github.com/MohamedSalah-13/smart-report-plugin/issues/54)) | [#56](https://github.com/MohamedSalah-13/smart-report-plugin/pull/56) |
| الفحوص اليدوية ([#42](https://github.com/MohamedSalah-13/smart-report-plugin/issues/42)) | أداة الفحص [#78](https://github.com/MohamedSalah-13/smart-report-plugin/pull/78)، [#80](https://github.com/MohamedSalah-13/smart-report-plugin/pull/80)؛ التشغيل الكامل باقٍ (🟠 2) |

ووجدت مراجعة Codex الآلية للـ PRs خمسة أخطاء أصلحها [#74](https://github.com/MohamedSalah-13/smart-report-plugin/pull/74) و [#78](https://github.com/MohamedSalah-13/smart-report-plugin/pull/78):
- طابعة تعلن أدراجًا بلا مقاسات.
- «1 / 3» مقلوبة في المستند العربي.
- الرصيد الختامي السالب بلا لون أحمر.
- JavaFX لا يُغلق بعد أداة الفحص.
- معالج إغلاق نافذة المعاينة يُستبدل.

## ما لم يُفحص

- **على الأجهزة:**
  - الدرج والماسح والقص بين النسخ والطباعة على الوجهين لم تُثبَت على جهاز حقيقي بعد. أول تشغيل لأداة الفحص لم يكتمل (🟠 2)، والذي ثبت منه: ملصقات 40×25 على XP-330B، والعلامة المائية عند النسخ، وفلتر Excel.
  - لم تُجرَّب المكتبة على module path، ولا على Linux بلا خطوط نظام، ولا Jasper بقوالب برامج حقيقية.
- **الأداء:** لم يُقس من جديد. أرقام التقرير العام (20,000 صف في نحو 4 ثوانٍ) من المراجعة السابقة، ولم تُقس المستندات الجاهزة ولا الملصقات بأعداد كبيرة.
- **المكتبات:** لم يُشغَّل `deps-check`، فإصدارات PDFBox و POI و ZXing و JavaFX لم تُقارن بآخر المتاح ولا بقوائم الثغرات.
- **التوثيق:** لم يُقرأ `README.ar.md` ولا `SKILL.md` سطرًا سطرًا. وترجمة التوثيق إلى الإنجليزية فُحصت بعينات، والكود تحتها فُحص آليًا أنه لم يتغير.
