# Project Status

- **Last reviewed:** 2026-12-01
- **Commit:** e999197 (master)
- **Summary:** 19 done · 4 in progress · 3 remaining

The build and the tests were not run for the review itself. CI passed on the same content (06cfbfe, the tip of
PR 117): Ubuntu and Windows, Java 21 and 25. Of the 33 GitHub issues, 29 are closed (all as completed) and 4 are open.
No pull request is open, no branch is unmerged, and the code has no TODO, FIXME, disabled test or unimplemented
method.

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
- [x] Hardware check written into the release steps — `RELEASING.md` ("Before the tag", step 2), PR 111

## In progress

- [ ] **Manual checks on real devices (#42)** — the tool and its guide are ready; no full run exists, #42 has no
  comment and none of its 10 boxes is ticked. The only run known is a local one of 2026-11-28 20:51, before the input
  of the tool was fixed (05af89b) — `docs/HARDWARE-CHECK.md`
  - Passed on it: 40 × 25 mm labels on an XP-330B (E), watermark left out on copy (J), grouped Excel report (K).
  - Passed, but on "Microsoft Print to PDF", which does not count: A4 invoice (A), page range and duplex (G, H).
  - Proves nothing, the answers went into the wrong question: receipt copies and cut (B), scanner (C).
  - Not run: cash drawer (D), labels on an A4 sheet (F).
  - Outside the tool: the module path is done (#94, CI); Linux with no system fonts and Jasper with real programs'
    templates are not. 2.12.3 changed what Jasper runs with (Jackson 2.18.11, woodstox 7.0.0), so the templates matter
    more than before.
  - The next release must run the check: PR 117 changed the code that draws letterheads and Code 128. What it draws
    was compared with 2.12.3 and is the same, but not on a printer.
- [ ] **Maven Central (#36)** — English Javadoc, the javadoc jar, the signing profile and the workflow are done
  (PRs 73, 75, 113). Missing: an `io.github.…` groupId (`pom.xml:9` is still `com.github.…`), the four secrets and
  `CENTRAL_PUBLISH` (none is set). Nothing has been published — `.github/workflows/central.yml`, `RELEASING.md`
- [ ] **Strict missing glyphs by default (#38)** — step 1 is done: recommended in both READMEs and the skill
  (`README.md:951`, `claude-skill/pdf-print/SKILL.md:530`). Step 2, the default itself, waits for the next major
  version; it is still off — `PdfDocument.java:135`
- [ ] **Use in a real desktop program** — begun outside this repository on 2.12.2, for part of its reports only; the
  evidence is not in this repository. `docs/REVIEW.md` asks for it before 3.0 is planned

## Remaining

- [ ] Migrate `smart-report-jasper` to JasperReports 7, in a major version; `pom.xml:59` is 6.21.5, which has two
  known deserialization vulnerabilities (CVE-2025-10492, CVE-2026-6009) that only 7 fixes — source: #37
- [ ] Separate the writing options from the content in `PdfDocument` (882 lines when reviewed, 946 now), for 3.0 — source: `docs/REVIEW.md` 🟡 4
- [ ] An automatic check that `README.md`, `README.ar.md` and `SKILL.md` agree — source: `docs/REVIEW.md` 🟡 6

Ideas of `docs/REVIEW.md` that have no issue and are not counted: stock note and purchase order, an invoice in two
languages, the code of the Egyptian e-receipt.

## Open questions

- 2.12.2 changed the preview window's toolbar (PR 112). Its layout has a test, but no hardware check is recorded for
  the release. Was it run, or not needed because only the layout changed?
- Is publishing on Maven Central still wanted? What is left needs the maintainer's own account, key and secrets.
- Dependabot alerts are disabled on the repository, so a known vulnerability does not show by itself. Turn them on?
- Are the three uncounted ideas above planned? If so, each needs an issue.
- `docs/REVIEW.md` describes 2.11.1. Three of its findings (the PDF/A-3 batch, the hardware check as a release step,
  and the repeated code) are solved since. Update it, or leave it as a dated review?

## History

- 2026-12-01 (0b2735f): first status review; nothing to compare with. The library check was done the same day.
- 2026-12-01 (e999197): 2.12.3 released with the library fixes; the letterhead and Code 128 code shared (PR 117).
  Nothing moved on #36, #37, #38 or #42.
