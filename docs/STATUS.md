# Project Status

- **Last reviewed:** 2026-12-02
- **Commit:** bd970b3 (master)
- **Summary:** 23 done · 4 in progress · 1 remaining

`./mvnw verify` passed on 9d8a5eb, the commit of PR 127, and so did CI: Ubuntu and Windows, Java 21 and 25. CI on the
merge commit was still running at review time. Of the 33 GitHub issues, 31 are closed (all as completed) and 2 are
open. No pull request is open; besides `master`, GitHub still has the branch of PR 127, `build/central-groupid`, which
is merged. The code has no TODO, FIXME, disabled test or unimplemented method.

## Done

Releases

- [x] 2.12.3 released: tag, JitPack build, GitHub release, API baseline moved — `pom.xml:65`, PRs 115 and 116

Documents and look

- [x] Ready documents: invoice, receipt, account statement, voucher (#46) — `smart-report-pdf/.../Invoice.java`, `AccountStatement.java`, `Voucher.java`
- [x] Discount per line, signatures, quotation (#89, #93) — `InvoiceLine.java`, `Invoice.java` (`validity`)
- [x] Wider account statement, with items under a movement (#90) — `AccountStatement.java` (`extraColumns`)
- [x] Financial statement in lines and shift report (#91, #93) — `FinancialStatement.java`, `ShiftReport.java`
- [x] Look a shop sets once: text size, own colour, compact rows, report parts, page numbers (#45, #84, #85, #86) — `ReportLook.java`
- [x] Cell formatting, image in the body, Arabic-Indic digits, group headers (#34, #35, #39, #40) — `CellStyle.java`, `ImageParts.java`, `Typesetter.java`, `ReportRequest.java`
- [x] PDF/A-3 with an attached file, for one document (#52) and for a batch (2.11.2) — `PdfArchive.java`, `PdfBatch.java:128`, `PdfA3Test.java:178`

Barcodes and printing

- [x] Labels, EAN-13, modules in whole printer dots, symbols as PNG, document code (#33, #48, #49, #53) — `PdfLabels.java`, `Ean13Symbol.java`, `SymbolImage.java`, `DocumentCode.java`
- [x] Page range and duplex, a job per copy on a roll, cash drawer (#41, #47) — `PdfPrinter.java`, in code only; on real devices see #42 below
- [x] Print settings per document kind and one print path (#43, #44) — `PrintSettings.java`, `PdfPreview.java`
- [x] Amount in words in more currencies; safe file names and landscape (#50, #54) — `AmountInWords.java`, `PdfPreview.java`

JavaFX

- [x] Preview of any PDF source, with a notice line (#51); toolbar that wraps (2.12.2) — `PdfPreview.java`, `PreviewWindow.java`
- [x] Ready settings screens: look, printers, print settings (#87, #92) — `ReportLookPane.java`, `PrintersPane.java`, `PrintSettingsPane.java`
- [x] A `TableView` as a PDF table and an Excel sheet (#88) — `TableViewReport.java`

Quality and process

- [x] Module path, JavaFX 25 and receipt print time checked (#94) — `.github/scripts/module-path-check.sh`, `.github/workflows/ci.yml`
- [x] Library versions and known vulnerabilities checked (OSV, 76 packages), and the fixes released in 2.12.3: Jackson
  2.18.11, japicmp 0.28.0, and the note to load only trusted templates — `smart-report-jasper/pom.xml`, `pom.xml`,
  `JasperReportProvider.java`, PR 115
- [x] The letterhead rules and the Code 128 bars in one place each (`docs/REVIEW.md` 🟡 3), on master after 2.12.3 —
  `LetterheadText.java`, `SymbolParts.java` (`drawCode128`), `LetterheadTextTest.java`, PR 117
- [x] `smart-report-jasper` on JasperReports 7.1.1 (#37), on master and not released: no known vulnerability (OSV, 93
  packages), a clear message for a template of version 6, and a migration guide — `pom.xml:59`,
  `JasperReportProvider.java`, `README.md:1173`, PR 119
- [x] Maven wrapper 3.10.2, on master after 2.12.3; JitPack builds with it — `.mvn/wrapper/maven-wrapper.properties`,
  PR 121
- [x] A character that is in no font stops the document instead of printing `?` (#38), on master and not released: every
  document, the generic report and the labels, with the character and its text in the error and in the preview, and
  `withFailOnMissingGlyphs(false)` to print `?` as before — `MissingGlyphException.java`, `PdfOptions.java`,
  `PdfLabels.java:134`, `PreviewWindow.java:566`, `README.md:1250`, PR 123
- [x] Hardware check written into the release steps — `RELEASING.md` ("Before the tag", step 2), PR 111
- [x] The writing options of `PdfDocument` are a separate immutable `PdfOptions` (#129, for 3.0.0, `docs/REVIEW.md`
  🟡 4): 19 setters removed, `options(...)` in their place, japicmp excludes exactly those until `v3.0.0` is the
  baseline, and an upgrade table in both READMEs; `PdfDocument` is 759 lines (946 before) — `PdfOptions.java`,
  `PdfDocument.java`, `pom.xml` (japicmp `excludes`), `README.md` ("Options")

## In progress

- [ ] **Release 3.0.0** — master carries two changes that break a program of 2.x, so the next release is 3.0.0:
  JasperReports 7, which needs every template of version 6 converted, and #38, which stops a document that 2.x printed
  with `?`. The poms are still 2.12.3, and neither the API check nor the release skill stops a 2.12.4: a fix for 2.12
  needs a branch from the tag `v2.12.3`. `README.md` already says "from `v3.0.0`", and "What's New" of both READMEs
  has a 3.0.0 section (PR 126) — `pom.xml:12`, PRs 119, 123 and 126. It is also the first release that goes to Maven
  Central (below). Missing:
  - Convert a real template with Jaspersoft Studio 7 and compare its paper: the one step of the guide nobody has tried.
  - The hardware check (#42), since PRs 117 and 123 changed code that draws.
  - A 3.0.0 entry in `CHANGELOG.md`: the newest one is 2.12.3.
  - `docs/REVIEW.md` asks for use in a real program first.
- [ ] **Manual checks on real devices (#42)** — the tool and its guide are ready; no full run exists, #42 has no
  comment and none of its 10 boxes is ticked. The only run known is a local one of 2026-11-28 20:51, before the input
  of the tool was fixed (05af89b) — `docs/HARDWARE-CHECK.md`
  - Passed on it: 40 × 25 mm labels on an XP-330B (E), watermark left out on copy (J), grouped Excel report (K).
  - Passed, but on "Microsoft Print to PDF", which does not count: A4 invoice (A), page range and duplex (G, H).
  - Proves nothing, the answers went into the wrong question: receipt copies and cut (B), scanner (C).
  - Not run: cash drawer (D), labels on an A4 sheet (F).
  - Outside the tool: the module path is done (#94, CI); Linux with no system fonts and Jasper with real programs'
    templates are not. JasperReports 7 makes the templates matter more: 6.21.5 and 7.1.1 were compared on 83
    generated templates and give the same paper, but none of them is a real program's.
  - The next release must run the check: PR 117 changed the code that draws letterheads and Code 128. What it draws
    was compared with 2.12.3 and is the same, but not on a printer. PR 123 changed text too: spaces no font knows, and
    an emoji in Arabic text.
- [ ] **Maven Central (#36)** — everything before the first release is done; nothing has been published —
  `.github/workflows/central.yml`, `RELEASING.md` ("Maven Central")
  - Done before: English Javadoc, the javadoc jar, the signing profile and the workflow (PRs 73, 75, 113).
  - Done on 2026-12-02: the account on central.sonatype.com and its verified namespace `io.github.mohamedsalah-13`,
    now the groupId (PR 127; JitPack still serves `com.github.MohamedSalah-13.smart-report-plugin`, checked on
    9d8a5eb); the signing key `1F68443EC4023430`, on keyserver.ubuntu.com; the four secrets; and `CENTRAL_PUBLISH`
    set to `true`, so every `v*` tag now uploads.
  - Missing: the first upload, on `v3.0.0`. It is also the first use of `MAVEN_GPG_KEY`, whose content GitHub does
    not show. Then Publish on central.sonatype.com, and the Central coordinates in both READMEs and
    `claude-skill/pdf-print/SKILL.md` (`RELEASING.md`, step 6). #36 closes once a release can be downloaded from
    Central.
- [ ] **Use in a real desktop program** — begun outside this repository on 2.12.2, for part of its reports only; the
  evidence is not in this repository. `docs/REVIEW.md` asks for it before 3.0 is planned.
  #38 makes it matter more: an item name that printed `?` stops the document in 3.0.0

## Remaining

- [ ] An automatic check that `README.md`, `README.ar.md` and `SKILL.md` agree — source: `docs/REVIEW.md` 🟡 6

Ideas of `docs/REVIEW.md` that have no issue and are not counted: stock note and purchase order, an invoice in two
languages, the code of the Egyptian e-receipt.

## Open questions

- 2.12.2 changed the preview window's toolbar (PR 112). Its layout has a test, but no hardware check is recorded for
  the release. Was it run, or not needed because only the layout changed?
- Dependabot alerts are disabled on the repository, so a known vulnerability does not show by itself. Turn them on?
- Dependabot stored `mvnw.cmd` with CRLF in PR 120, against `.gitattributes`, and may do so again with the next wrapper.
  Leave it to the review of its pull requests, or ignore the wrapper in `.github/dependabot.yml`?
- Are the three uncounted ideas above planned? If so, each needs an issue.
- `docs/REVIEW.md` describes 2.11.1. Five of its findings (the PDF/A-3 batch, the hardware check as a release step,
  the repeated code, Jasper on 6.x, and `?` by default) are solved since. Update it, or leave it as a dated review?

## History

- 2026-12-01 (0b2735f): first status review; nothing to compare with. The library check was done the same day.
- 2026-12-01 (e999197): 2.12.3 released with the library fixes; the letterhead and Code 128 code shared (PR 117).
  Nothing moved on #36, #37, #38 or #42.
- 2026-12-01 (354bc85): JasperReports 7.1.1 on master (PR 119, #37 closed), so the next release is 3.0.0; Maven wrapper
  3.10.2 (PR 121). Nothing moved on #36, #38 or #42.
- 2026-12-01 (7b3689b): a character that is in no font stops the document (PR 123, #38 closed), the second breaking
  change of 3.0.0. Nothing moved on #36 or #42.
- 2026-12-02 (bada486): only this file changed (PR 124). Nothing moved on #36 or #42, and nothing was released.
- 2026-12-02 (bd970b3): Maven Central set up up to the first release (#36): account, namespace, groupId (PR 127),
  signing key, secrets and `CENTRAL_PUBLISH`, which answers the open question whether Central is still wanted. "What's
  New" of 3.0.0 written (PR 126). Nothing moved on #42, and nothing was released.
