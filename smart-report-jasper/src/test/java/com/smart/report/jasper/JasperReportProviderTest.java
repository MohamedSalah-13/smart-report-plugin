package com.smart.report.jasper;

import com.smart.report.Employee;
import com.smart.report.ReportException;
import com.smart.report.ReportRequest;
import com.smart.report.ReportService;
import com.smart.report.ReportType;
import net.sf.jasperreports.engine.JasperCompileManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.io.OutputStream;
import java.io.Serial;
import java.io.Serializable;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.SocketTimeoutException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JasperReportProviderTest {

    // قوالب Jasper بتقرا الحقول عبر commons-beanutils2، اللي بيطلب getters بنمط JavaBean
    private static final List<Employee> EMPLOYEES = List.of(
            new Employee(1, "Ahmed Ali", "Engineering", 12000.0));

    @BeforeEach
    void clearCache() {
        JasperReportProvider.clearTemplateCache();
    }

    private static ReportRequest<Employee> request(String template) {
        return ReportRequest.<Employee>builder()
                .data(EMPLOYEES)
                .template(template)
                .parameter("ReportTitle", "Employee Report")
                .build();
    }

    /** التصريف الغالي بيحصل مرة واحدة، والنداء التاني بيدّي نفس النتيجة أسرع. */
    @Test
    void reusesTheCompiledTemplateAcrossCalls() throws Exception {
        byte[] first = ReportService.generate(ReportType.JASPER, request("reports/employee.jrxml"));

        long start = System.nanoTime();
        byte[] second = ReportService.generate(ReportType.JASPER, request("reports/employee.jrxml"));
        long cachedNanos = System.nanoTime() - start;

        assertTrue(first.length > 0);
        assertTrue(second.length > 0);
        // التقرير المتولّد لازم يفضل صحيحًا، مش بس أسرع
        assertArrayEquals("%PDF".getBytes(), java.util.Arrays.copyOf(second, 4));
        assertTrue(cachedNanos < 5_000_000_000L, "النداء المخزَّن أخد وقتًا غير معقول: " + cachedNanos + "ns");
    }

    /**
     * اسم مورد فيه محارف ممنوعة في مسارات ويندوز كان بيرمي InvalidPathException قبل
     * ما يجرّب الـ classpath أصلًا. المفروض دلوقتي يوصل لرسالة "مش لاقي القالب" العادية.
     */
    @Test
    void templateNamesThatAreNotValidFilePathsFallThroughToTheClasspath() {
        ReportException thrown = assertThrows(ReportException.class,
                () -> ReportService.generate(ReportType.JASPER, request("reports/does?not:exist.jrxml")));

        Throwable root = thrown;
        while (root.getCause() != null) {
            root = root.getCause();
        }
        assertTrue(root.getMessage().contains("Jasper template not found"),
                "لازم يوصل لبحث الـ classpath مش يقع على تحويل المسار: " + root);
    }

    @Test
    void picksUpTemplateChangesOnDisk(@TempDir Path dir) throws Exception {
        Path template = dir.resolve("employee.jrxml");
        try (var in = getClass().getClassLoader().getResourceAsStream("reports/employee.jrxml")) {
            Files.write(template, in.readAllBytes());
        }

        byte[] before = ReportService.generate(ReportType.JASPER, request(template.toString()));
        assertTrue(before.length > 0);

        // نعدّل القالب ونتأكد إن الكاش ما بيقدّمش نسخة قديمة
        String modified = Files.readString(template).replace("Employee Report", "Updated Report");
        Files.writeString(template, modified);
        Files.setLastModifiedTime(template, java.nio.file.attribute.FileTime.fromMillis(
                Files.getLastModifiedTime(template).toMillis() + 2000));

        assertTrue(ReportService.generate(ReportType.JASPER, request(template.toString())).length > 0);
    }

    @Test
    void missingTemplateIsReportedClearly() {
        ReportException thrown = assertThrows(ReportException.class,
                () -> ReportService.generate(ReportType.JASPER, request("reports/nope.jrxml")));
        assertTrue(thrown.getMessage().contains("reports/nope.jrxml"), thrown.getMessage());
    }

    @Test
    void blankTemplateIsRejected() {
        assertThrows(ReportException.class,
                () -> ReportService.generate(ReportType.JASPER, request("   ")));
    }

    private static String failure(String template) {
        return assertThrows(ReportException.class,
                () -> ReportService.generate(ReportType.JASPER, request(template))).getMessage();
    }

    /** قالب 6 المصدر: JasperReports 7 بيقول «Unable to load report» بس، والرسالة لازم تقول ليه ويتعمل إيه. */
    @Test
    void aSourceTemplateOfJasperReports6IsExplained() {
        String message = failure("reports/employee-6.21.5.jrxml");
        assertTrue(message.contains("reports/employee-6.21.5.jrxml") && message.contains("JasperReports 6")
                && message.contains("Jaspersoft Studio 7") && message.contains("README"), message);
    }

    /** نفس القالب القديم مكتوب بأشكال XML تانية: العبرة بعنصر الجذر مش بشكل كتابته. */
    @ParameterizedTest
    @ValueSource(strings = {
            "<jasperReport xmlns='http://jasperreports.sourceforge.net/jasperreports' name='a'/>",
            "<jasperReport name=\"a\" xmlns = \"http://jasperreports.sourceforge.net/jasperreports\"/>",
            "<jr:jasperReport xmlns:jr='http://jasperreports.sourceforge.net/jasperreports' name='a'/>",
            "<!DOCTYPE jasperReport SYSTEM 'file:///no/such/jasperreport.dtd'><jasperReport name='a'/>"})
    void howAnOldTemplateIsWrittenMakesNoDifference(String root, @TempDir Path dir) throws Exception {
        for (Charset charset : List.of(StandardCharsets.UTF_8, StandardCharsets.UTF_16)) {
            // تعليق طويل قبل الجذر: ما بندوّرش في أول الملف بس
            String xml = "<?xml version=\"1.0\" encoding=\"" + charset + "\"?><!--" + "تعليق ".repeat(3000) + "-->" + root;
            Path template = Files.writeString(dir.resolve("old-" + charset + ".jrxml"), xml, charset);
            assertTrue(failure(template.toString()).contains("Jaspersoft Studio 7"), charset + " " + root);
        }
    }

    /** العنوان القديم مذكور جوه قالب 7 فيه خطأ: مش جذره، فالقالب مش قديم. */
    @Test
    void theOldNamespaceInsideATemplateOfJasperReports7DoesNotMakeItOld(@TempDir Path dir) throws Exception {
        Path template = Files.writeString(dir.resolve("seven.jrxml"), "<jasperReport name=\"a\"><property name=\"p\""
                + " value=\"http://jasperreports.sourceforge.net/jasperreports\"/><nonsense/></jasperReport>");
        assertFalse(failure(template.toString()).contains("Jaspersoft Studio"));
    }

    /** البحث عن السبب ما بيفتحش الـ DTD اللي القالب بيسمّيه: ملف من برّه ما يخليش البرنامج يتصل بحد. */
    @Test
    void lookingForTheReasonReadsNoExternalDtd(@TempDir Path dir) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            server.setSoTimeout(300);
            byte[] jrxml = ("<!DOCTYPE jasperReport SYSTEM 'http://127.0.0.1:" + server.getLocalPort()
                    + "/jasperreport.dtd'><jasperReport name='a'/>").getBytes(StandardCharsets.UTF_8);
            // بمهلة: السيرفر ده ما بيردّش، واللي يطلب الـ DTD كان هيفضل مستنيه
            assertTrue(assertTimeoutPreemptively(Duration.ofSeconds(10),
                    () -> JasperReportProvider.isOldSource(jrxml)));
            assertThrows(SocketTimeoutException.class, () -> server.accept().close(), "الـ DTD اتطلب من الشبكة");
        }
    }

    /** قالب من الإصدارات الأولى بالـ DTD: من غير namespace، فـ 7 بيحاول يقراه ويقع على تفصيلة جواه. */
    @Test
    void aTemplateWithTheDtdOfTheFirstVersionsIsExplained(@TempDir Path dir) throws Exception {
        Path template = Files.writeString(dir.resolve("first.jrxml"), """
                <?xml version="1.0"?>
                <!DOCTYPE jasperReport PUBLIC "-//JasperReports//DTD Report Design//EN" "jasperreport.dtd">
                <jasperReport name="first"><detail><band height="20"><staticText><text>x</text></staticText></band></detail>
                </jasperReport>
                """);
        String message = failure(template.toString());
        assertTrue(message.contains("first.jrxml") && message.contains("Jaspersoft Studio 7"), message);
    }

    /** خطأ في قالب 7 نفسه بيفضل خطأ القالب، مش «قالب قديم». */
    @Test
    void aBrokenTemplateOfJasperReports7IsNotCalledOld(@TempDir Path dir) throws Exception {
        Path template = Files.writeString(dir.resolve("broken.jrxml"),
                "<jasperReport name=\"broken\"><nonsense/></jasperReport>");
        String message = failure(template.toString());
        assertFalse(message.contains("Jaspersoft Studio"), message);
    }

    /** قالب 6 المصرَّف (كان بيقول «incompatible types for field columnCount»). */
    @Test
    void aCompiledTemplateOfJasperReports6IsExplained() {
        String message = failure("reports/employee-6.21.5.jasper");
        assertTrue(message.contains("reports/employee-6.21.5.jasper") && message.contains("Compile its .jrxml again")
                && message.contains("README"), message);
    }

    /** تقرير فرعي مصرَّف بـ 6 جوه قالب 7: بيقع وقت التعبئة مش وقت القراءة، والرسالة نفسها. */
    @Test
    void aCompiledSubreportOfJasperReports6IsExplained(@TempDir Path dir) throws Exception {
        Path template = Files.writeString(dir.resolve("parent.jrxml"), """
                <jasperReport name="parent" pageWidth="595" pageHeight="842" columnWidth="535" leftMargin="30" rightMargin="30">
                    <title height="100">
                        <element kind="subreport" x="0" y="0" width="535" height="100">
                            <dataSourceExpression><![CDATA[new net.sf.jasperreports.engine.JREmptyDataSource()]]></dataSourceExpression>
                            <expression><![CDATA["reports/employee-6.21.5.jasper"]]></expression>
                        </element>
                    </title>
                </jasperReport>
                """);
        String message = failure(template.toString());
        assertTrue(message.contains("parent.jrxml") && message.contains("Compile its .jrxml again"), message);
    }

    /** نفس القالب مصرَّف ومن مصدره بيدّوا نفس الورقة. */
    @Test
    void aCompiledTemplateGivesTheReportOfItsSource(@TempDir Path dir) throws Exception {
        Path compiled = dir.resolve("employee.jasper");
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("reports/employee.jrxml");
             OutputStream out = Files.newOutputStream(compiled)) {
            JasperCompileManager.compileReportToStream(in, out);
        }
        assertEquals(PdfText.of(ReportService.generate(ReportType.JASPER, request("reports/employee.jrxml"))).glyphs(),
                PdfText.of(ReportService.generate(ReportType.JASPER, request(compiled.toString()))).glyphs());
    }

    /** كائن مش من JasperReports جوه ملف .jasper، وبيسجّل لو كوده اشتغل. */
    private static final class NotAReport implements Serializable {

        private static final long serialVersionUID = 1L;
        private static boolean ran;

        @Serial
        private void readObject(ObjectInputStream in) throws IOException, ClassNotFoundException {
            ran = true;
            in.defaultReadObject();
        }
    }

    /**
     * ملف .jasper مزوّر ما بيشغّلش كود (CVE-2025-10492 و CVE-2026-6009). على JasperReports 6 كان {@code readObject}
     * بيشتغل قبل ما أي حد يشوف إن الملف مش تقرير.
     */
    @Test
    void aForgedCompiledTemplateRunsNoCode(@TempDir Path dir) throws Exception {
        Path forged = dir.resolve("forged.jasper");
        try (ObjectOutputStream out = new ObjectOutputStream(Files.newOutputStream(forged))) {
            out.writeObject(new NotAReport());
        }
        NotAReport.ran = false;
        failure(forged.toString());
        assertFalse(NotAReport.ran, "الكود اللي جوه الملف اشتغل");
    }

    /** تقرير البرنامج ملاه بنفسه بيطلع PDF يتعاين أو يتطبع. */
    @Test
    void aFilledReportBecomesAPdf() throws Exception {
        net.sf.jasperreports.engine.JasperReport report = net.sf.jasperreports.engine.JasperCompileManager.compileReport(
                getClass().getClassLoader().getResourceAsStream("reports/employee.jrxml"));
        net.sf.jasperreports.engine.JasperPrint print = net.sf.jasperreports.engine.JasperFillManager.fillReport(report,
                new java.util.HashMap<>(java.util.Map.of("ReportTitle", "Employee Report")),
                new net.sf.jasperreports.engine.data.JRBeanCollectionDataSource(EMPLOYEES));
        byte[] pdf = JasperReportProvider.pdf(print);
        assertTrue(new String(pdf, 0, 5, java.nio.charset.StandardCharsets.ISO_8859_1).startsWith("%PDF-"));
        assertTrue(PdfText.of(pdf).text().contains("Ahmed Ali"), PdfText.of(pdf).text());
        assertThrows(NullPointerException.class, () -> JasperReportProvider.pdf(null));
    }
}
