package com.smart.report;

import org.junit.jupiter.api.Test;
import org.w3c.dom.Element;
import org.w3c.dom.Node;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * كل ميزة بتتوصف تلات مرات: {@code README.md} و{@code README.ar.md} و{@code claude-skill/pdf-print/SKILL.md}، وبتتعدل
 * من أكتر من جهاز. المحتوى بلغتين ما ينفعش يتقارن كلمة بكلمة، فالاختبار ده بيقارن اللي ينفع ويمسك اللي بيتنسي
 * ({@code docs/REVIEW.md} 🟡 6): رقم الإصدار وإحداثيات الـ dependency في التلاتة، وترتيب أقسام وأمثلة الـ README
 * باللغتين، والأمثلة نفسها من غير تعليقاتها ونصوصها، وإصدارات «ما الجديد».
 *
 * <p>بيقرا الملفات من جذر المستودع، فبيشتغل في {@code ./mvnw verify} قبل أي tag وفي الـ CI؛ JitPack ورفع Central
 * مش بيشغّلوا الاختبارات.</p>
 */
class DocumentationAgreesTest {

    private static final Path ROOT = repositoryRoot();
    private static final String README = "README.md";
    private static final String README_AR = "README.ar.md";
    private static final String SKILL = "claude-skill/pdf-print/SKILL.md";

    private static final Pattern DEPENDENCY = Pattern.compile(
            "<dependency>\\s*<groupId>([^<]+)</groupId>\\s*<artifactId>(smart-report[^<]*)</artifactId>"
                    + "\\s*<version>([^<]+)</version>\\s*</dependency>");
    private static final Pattern RELEASED = Pattern.compile("(?m)^## \\[(\\d+\\.\\d+\\.\\d+)]");
    private static final Pattern VERSION_HEADING = Pattern.compile("^### (\\d+\\.\\d+\\.\\d+)\\s*$");
    private static final Pattern FENCE = Pattern.compile("^\\s*```(\\w*)\\s*$");
    private static final Pattern HEADING = Pattern.compile("^(#{1,4}) (.*)$");

    /**
     * كل سطر {@code <version>} لوحدة من المكتبة في التلات ملفات بنفس الرقم: من غير {@code v} لـ Maven Central، وبيها
     * لـ JitPack. والرقم ده هو أحدث إصدار في {@code CHANGELOG.md} (الاتنين بيتغيروا في commit ملاحظات الإصدار)، ومش
     * أقدم من رقم الـ poms: ملاحظات الإصدار بتسبق رفع الرقم، فالعكس معناه إن الملاحظات اتنست.
     */
    @Test
    void everyVersionLineNamesTheNewestRelease() throws Exception {
        Pom pom = Pom.read(ROOT.resolve("pom.xml"));
        String released = newestRelease();
        List<String> problems = new ArrayList<>();
        for (String file : List.of(README, README_AR, SKILL)) {
            List<Snippet> snippets = snippets(file);
            if (snippets.isEmpty()) {
                problems.add(file + ": no dependency on a module of the library found; this test needs one");
            }
            for (Snippet snippet : snippets) {
                String expected = snippet.groupId().equals(pom.groupId()) ? released
                        : snippet.groupId().equals(pom.baselineGroupId()) ? "v" + released : null;
                if (expected == null) {
                    problems.add(snippet.where() + ": groupId " + snippet.groupId() + " is neither "
                            + pom.groupId() + " (Maven Central) nor " + pom.baselineGroupId() + " (JitPack)");
                } else if (!snippet.version().equals(expected)) {
                    problems.add(snippet.where() + ": " + snippet.version() + " instead of " + expected);
                }
                if (!pom.modules().contains(snippet.artifactId())) {
                    problems.add(snippet.where() + ": " + snippet.artifactId() + " is not one of " + pom.modules());
                }
            }
        }
        assertTrue(problems.isEmpty(), "The newest release in CHANGELOG.md is " + released + ":\n  "
                + String.join("\n  ", problems));
        assertTrue(compare(released, pom.version()) >= 0, "The poms are at " + pom.version() + " and the documents at "
                + released + ": the release notes (CHANGELOG.md and the version lines) come before the version bump");
    }

    /** «What's New» و«ما الجديد» بنفس الإصدارات وبنفس الترتيب، وأولها أحدث إصدار في CHANGELOG.md. */
    @Test
    void whatsNewListsTheSameReleasesInBothReadmes() throws IOException {
        List<String> english = releasesUnder(README, "## What's New");
        List<String> arabic = releasesUnder(README_AR, "## ما الجديد");
        assertFalse(english.isEmpty(), README + ": no \"### X.Y.Z\" under \"## What's New\"");
        assertEquals(english, arabic, "The releases of \"What's New\" in " + README + " and of its Arabic twin in "
                + README_AR);
        assertEquals(newestRelease(), english.getFirst(),
                "The first release of \"What's New\" is the newest one of CHANGELOG.md");
    }

    /**
     * الـ README باللغتين بنفس الأقسام ({@code #} لحد {@code ####}) ونفس الأمثلة بنفس الترتيب: قسم أو مثال اتضاف
     * لواحد بس بيبان هنا، بأول مكان بيختلفوا فيه.
     */
    @Test
    void bothReadmesHaveTheSameSectionsAndExamplesInTheSameOrder() throws IOException {
        List<Item> english = outline(README);
        List<Item> arabic = outline(README_AR);
        for (int i = 0; i < Math.min(english.size(), arabic.size()); i++) {
            Item en = english.get(i);
            Item ar = arabic.get(i);
            if (!en.kind().equals(ar.kind())) {
                fail("The two READMEs first differ here:\n  " + README + ":" + en.line() + " " + en.describe()
                        + "\n  " + README_AR + ":" + ar.line() + " " + ar.describe());
            }
        }
        assertEquals(english.size(), arabic.size(), "Sections and examples in " + README + " and " + README_AR
                + "; the last one of the longer: " + (english.size() > arabic.size()
                ? README + ":" + english.getLast().line() : README_AR + ":" + arabic.getLast().line()));
    }

    /**
     * كل مثال في الـ README الإنجليزي هو نفسه في العربي، من غير التعليقات ومن غير محتوى النصوص ({@code "..."}): دول
     * بيتترجموا، والكود لأ. اسم دالة اتغير في واحد بس، أو سطر ناقص من مثال، بيبان هنا.
     */
    @Test
    void everyExampleIsTheSameCodeInBothReadmes() throws IOException {
        List<Block> english = blocks(README);
        List<Block> arabic = blocks(README_AR);
        assertEquals(english.size(), arabic.size(), "Not as many examples in both READMEs; "
                + "bothReadmesHaveTheSameSectionsAndExamplesInTheSameOrder says where");
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < english.size(); i++) {
            Block en = english.get(i);
            Block ar = arabic.get(i);
            List<String> a = en.code();
            List<String> b = ar.code();
            if (!a.equals(b)) {
                int at = 0;
                while (at < Math.min(a.size(), b.size()) && a.get(at).equals(b.get(at))) {
                    at++;
                }
                problems.add(README + ":" + en.line() + " and " + README_AR + ":" + ar.line() + " (```"
                        + en.language() + "), first different line:\n    en: "
                        + (at < a.size() ? a.get(at).strip() : "(end of the example)")
                        + "\n    ar: " + (at < b.size() ? b.get(at).strip() : "(end of the example)"));
            }
        }
        assertTrue(problems.isEmpty(), "Examples that are not the same code in both READMEs (comments and the text "
                + "of strings left out):\n  " + String.join("\n  ", problems));
    }

    /** التعليق والنص المترجمين مش اختلاف؛ اسم دالة أو سطر ناقص اختلاف. */
    @Test
    void onlyTheWordsOfAnExampleAreLeftOut() {
        List<String> english = withoutWords("java", List.of(
                "status.setText(\"Sent to \" + printer);   // the status line",
                "/* a note */ document.save(path);", "", "// a whole line"));
        List<String> arabic = withoutWords("java", List.of(
                "status.setText(\"أُرسل إلى \" + printer);   // سطر الحالة",
                "/* ملحوظة */ document.save(path);"));
        assertEquals(english, arabic);
        assertEquals(List.of("status.setText(\"\" + printer);", " document.save(path);"), english);
        assertFalse(english.equals(withoutWords("java", List.of(
                "status.setText(\"Sent to \" + printer);", "document.write(path);"))), "a renamed method");
        assertEquals(List.of("./mvnw test"), withoutWords("bash", List.of("./mvnw test       # كل الوحدات")));
        assertEquals(List.of("<a/>"), withoutWords("xml", List.of("<!-- a", "note --><a/>")));
    }

    // ---------------------------------------------------------------------------------------------------------

    private record Snippet(String file, int line, String groupId, String artifactId, String version) {
        String where() {
            return file + ":" + line;
        }
    }

    /** قسم أو مثال: {@code kind} هو {@code ##} أو {@code ```java} مثلًا، وده اللي بيتقارن. */
    private record Item(String kind, int line, String text) {
        String describe() {
            return kind.startsWith("```") ? "an example " + kind : kind + " " + text;
        }
    }

    private record Block(String language, int line, List<String> code) {
    }

    private record Pom(String groupId, String version, String baselineGroupId, Set<String> modules) {
        static Pom read(Path file) throws Exception {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            Element project = factory.newDocumentBuilder().parse(file.toFile()).getDocumentElement();
            Set<String> modules = new LinkedHashSet<>();
            for (Element module : children(child(project, "modules"), "module")) {
                modules.add(module.getTextContent().strip());
            }
            return new Pom(text(project, "groupId"), text(project, "version"),
                    text(child(project, "properties"), "api.baseline.groupId"), modules);
        }

        private static String text(Element parent, String name) {
            return child(parent, name).getTextContent().strip();
        }

        private static Element child(Element parent, String name) {
            List<Element> found = children(parent, name);
            assertFalse(found.isEmpty(), "pom.xml: no <" + name + "> under <" + parent.getTagName() + ">");
            return found.getFirst();
        }

        private static List<Element> children(Element parent, String name) {
            List<Element> found = new ArrayList<>();
            for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
                if (node instanceof Element element && element.getTagName().equals(name)) {
                    found.add(element);
                }
            }
            return found;
        }
    }

    private static List<Snippet> snippets(String file) throws IOException {
        String text = read(file);
        List<Snippet> snippets = new ArrayList<>();
        Matcher m = DEPENDENCY.matcher(text);
        while (m.find()) {
            int line = lineOf(text, m.start(3));
            snippets.add(new Snippet(file, line, m.group(1).strip(), m.group(2).strip(), m.group(3).strip()));
        }
        return snippets;
    }

    /** أحدث إصدار نزل في CHANGELOG.md؛ «Unreleased» مش منهم. */
    private static String newestRelease() throws IOException {
        Matcher m = RELEASED.matcher(read("CHANGELOG.md"));
        assertTrue(m.find(), "CHANGELOG.md: no \"## [X.Y.Z]\"");
        return m.group(1);
    }

    private static List<String> releasesUnder(String file, String section) throws IOException {
        List<String> releases = new ArrayList<>();
        boolean inside = false;
        for (String line : lines(file)) {
            if (line.startsWith("## ")) {
                inside = line.strip().equals(section);
            } else if (inside) {
                Matcher m = VERSION_HEADING.matcher(line);
                if (m.matches()) {
                    releases.add(m.group(1));
                }
            }
        }
        return releases;
    }

    /** الأقسام والأمثلة بترتيبها؛ السطور اللي جوه مثال مش عناوين حتى لو بدأت بـ {@code #}. */
    private static List<Item> outline(String file) throws IOException {
        List<Item> items = new ArrayList<>();
        boolean inCode = false;
        List<String> lines = lines(file);
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            Matcher fence = FENCE.matcher(line);
            if (fence.matches()) {
                if (!inCode) {
                    items.add(new Item("```" + fence.group(1), i + 1, ""));
                }
                inCode = !inCode;
            } else if (!inCode) {
                Matcher heading = HEADING.matcher(line);
                if (heading.matches()) {
                    items.add(new Item(heading.group(1), i + 1, heading.group(2).strip()));
                }
            }
        }
        return items;
    }

    private static List<Block> blocks(String file) throws IOException {
        List<Block> blocks = new ArrayList<>();
        List<String> lines = lines(file);
        String language = null;
        int start = 0;
        List<String> code = null;
        for (int i = 0; i < lines.size(); i++) {
            Matcher fence = FENCE.matcher(lines.get(i));
            if (fence.matches()) {
                if (code == null) {
                    language = fence.group(1);
                    start = i + 1;
                    code = new ArrayList<>();
                } else {
                    blocks.add(new Block(language, start, withoutWords(language, code)));
                    code = null;
                }
            } else if (code != null) {
                code.add(lines.get(i));
            }
        }
        return blocks;
    }

    /**
     * المثال من غير اللي بيتترجم: محتوى النصوص في Java (النص بيفضل {@code ""})، والتعليقات ({@code //} و{@code /* *}{@code /}
     * في Java، و{@code <!-- -->} في XML، و{@code #} في bash)، والمسافات في آخر السطر، والسطور الفاضية.
     */
    static List<String> withoutWords(String language, List<String> code) {
        String text = String.join("\n", code);
        if (language.equals("java")) {
            List<String> strings = new ArrayList<>();
            for (String line : text.split("\n", -1)) {
                strings.add(line.replaceAll("\"(?:[^\"\\\\\\n]|\\\\.)*\"", "\"\""));
            }
            text = String.join("\n", strings).replaceAll("(?s)/\\*.*?\\*/", "").replaceAll("(?m)//.*$", "");
        } else if (language.equals("xml")) {
            text = text.replaceAll("(?s)<!--.*?-->", "");
        } else if (language.equals("bash")) {
            text = text.replaceAll("(?m)(^|\\s)#.*$", "");
        }
        List<String> kept = new ArrayList<>();
        for (String line : text.split("\n")) {
            if (!line.isBlank()) {
                kept.add(line.stripTrailing());
            }
        }
        return kept;
    }

    static int compare(String a, String b) {
        String[] x = a.split("\\.");
        String[] y = b.split("\\.");
        for (int i = 0; i < 3; i++) {
            int c = Integer.compare(Integer.parseInt(x[i]), Integer.parseInt(y[i]));
            if (c != 0) {
                return c;
            }
        }
        return 0;
    }

    private static int lineOf(String text, int offset) {
        int line = 1;
        for (int i = 0; i < offset; i++) {
            if (text.charAt(i) == '\n') {
                line++;
            }
        }
        return line;
    }

    private static String read(String file) throws IOException {
        return Files.readString(ROOT.resolve(file), StandardCharsets.UTF_8).replace("\r\n", "\n");
    }

    private static List<String> lines(String file) throws IOException {
        return List.of(read(file).split("\n", -1));
    }

    /** الاختبارات بتشتغل من فولدر الوحدة؛ الجذر هو أول فولدر فوقه فيه RELEASING.md و README.ar.md. */
    private static Path repositoryRoot() {
        for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            if (Files.isRegularFile(dir.resolve("RELEASING.md")) && Files.isRegularFile(dir.resolve(README_AR))) {
                return dir;
            }
        }
        throw new IllegalStateException("No repository root above " + Path.of("").toAbsolutePath());
    }
}
