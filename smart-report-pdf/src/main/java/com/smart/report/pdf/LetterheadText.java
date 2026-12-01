package com.smart.report.pdf;

import java.util.ArrayList;
import java.util.List;

/**
 * نص الترويسة: اسم الجهة والسطور اللي تحته، من غير شعار. القاعدة في مكان واحد لـ {@link PdfDocument} ولكل المستندات
 * الجاهزة: الاسم {@code null} يبقى فاضي، والسطور الفاضية بتتشال.
 */
record LetterheadText(String name, List<String> lines) {

    static final LetterheadText NONE = new LetterheadText("", List.of());

    static LetterheadText of(String name, String... lines) {
        List<String> kept = new ArrayList<>();
        if (lines != null) {
            for (String line : lines) {
                if (line != null && !line.isBlank()) {
                    kept.add(line);
                }
            }
        }
        return new LetterheadText(name == null ? "" : name, List.copyOf(kept));
    }

    /** يحطها على المستند لو فيها حاجة؛ الفاضية ما بتلمسش المستند. */
    void writeTo(PdfDocument document) {
        if (!name.isBlank() || !lines.isEmpty()) {
            document.letterhead(name, lines.toArray(String[]::new));
        }
    }
}
