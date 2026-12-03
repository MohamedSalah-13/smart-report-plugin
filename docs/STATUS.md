# Project Status

- **Last reviewed:** 2026-12-03
- **Commit:** d606b01 (master)
- **Summary:** 33 done · 2 in progress · 0 remaining

CI passed on d606b01, the merge of PR 146: Ubuntu and Windows, Java 21 and 25. The build was not run for this review.
Of the 34 GitHub issues, 33 are closed (all as completed) and 1 is open, #42. No pull request is open, and `master` is
the only branch on GitHub. The code has no TODO, FIXME, disabled test or unimplemented method. The ten
`UnsupportedOperationException`s are `catch` clauses: tests with no display, and a font that cannot be read.

## Done

Releases

- [x] 2.12.3 released: tag, JitPack build, GitHub release, API baseline moved — PRs 115 and 116
- [x] 3.0.0 released on 2026-12-02 (JasperReports 7, #38, `PdfOptions`): tag `v3.0.0` on 90da9d1, JitPack build,
  GitHub release, API baseline moved and the japicmp excludes removed (PR 134). It went out without the hardware
  check (#42, below) — `CHANGELOG.md`, PRs 131 and 134
- [x] 3.0.1 released on 2026-12-03, a table wider than its page (below): tag `v3.0.1` on 2ca62eb, JitPack build,
  GitHub release, API baseline moved. The hardware check was skipped (#42) — PRs 136 and 137
- [x] 3.1.0 released on 2026-12-03, the public group rows (below): tag `v3.1.0` on f320dc9, CI, JitPack and the
  Central upload green on the tag, GitHub release (Latest), published on Central, API baseline `v3.1.0`. Nothing is
  drawn differently, so `RELEASING.md` let it skip the hardware check — `pom.xml:66`, PRs 140, 141 and 145
- [x] Maven Central (#36, closed): 3.0.0, 3.0.1 and 3.1.0 are published as `io.github.mohamedsalah-13:<module>:X.Y.Z`,
  with every pom, jar, signature, sources jar and javadoc jar. A program with an empty local repository and no JitPack
  resolves them from Central alone. The coordinates are in both READMEs and the skill, and `RELEASING.md` has Publish
  as step 4 after the tag. The tag uploads of 3.0.0 and 3.0.1 failed on an empty `MAVEN_GPG_KEY` and were uploaded
  again by hand; 3.1.0's went through on the tag — `.github/workflows/central.yml`, `RELEASING.md` ("Maven
  Central"), PRs 127 and 138

Documents and look

- [x] Ready documents: invoice, receipt, account statement, voucher (#46) — `smart-report-pdf/.../Invoice.java`, `AccountStatement.java`, `Voucher.java`
- [x] Discount per line, signatures, quotation (#89, #93) — `InvoiceLine.java`, `Invoice.java` (`validity`)
- [x] Wider account statement, with items under a movement (#90) — `AccountStatement.java` (`extraColumns`)
- [x] Financial statement in lines and shift report (#91, #93) — `FinancialStatement.java`, `ShiftReport.java`
- [x] Look a shop sets once: text size, own colour, compact rows, report parts, page numbers (#45, #84, #85, #86) — `ReportLook.java`
- [x] Cell formatting, image in the body, Arabic-Indic digits, group headers (#34, #35, #39, #40) — `CellStyle.java`, `ImageParts.java`, `Typesetter.java`, `ReportRequest.java`
- [x] PDF/A-3 with an attached file, for one document (#52) and for a batch (2.11.2) — `PdfArchive.java`, `PdfBatch.java:128`, `PdfA3Test.java:178`
- [x] A table wider than its page is set in smaller type, down to 6 points, so no figure breaks in two; past that a
  heading's word breaks first (3.0.1) — `TablePart.java:82` (`fittingScale`), `WideTableTest.java`, PR 135
- [x] A report of groups in one table: `rowAcross`, `subtotal` and `grandTotal` are public, released in 3.1.0; nothing
  is drawn differently — `PdfTable.java:126`, `GroupRowsTest.java`, `README.md:583`, PR 139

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
- [x] The letterhead rules and the Code 128 bars in one place each (`docs/REVIEW.md` 🟡 3), released in 3.0.0 —
  `LetterheadText.java`, `SymbolParts.java` (`drawCode128`), `LetterheadTextTest.java`, PR 117
- [x] `smart-report-jasper` on JasperReports 7.1.1 (#37), released in 3.0.0: no known vulnerability (OSV, 93 packages),
  a clear message for a template of version 6, and a migration guide — `pom.xml:60`, `JasperReportProvider.java`,
  `README.md:1219`, PR 119
- [x] Maven wrapper 3.10.2; JitPack builds with it — `.mvn/wrapper/maven-wrapper.properties`, PR 121
- [x] A character that is in no font stops the document instead of printing `?` (#38), released in 3.0.0: every
  document, the generic report and the labels, with the character and its text in the error and in the preview, and
  `withFailOnMissingGlyphs(false)` to print `?` as before — `MissingGlyphException.java`, `PdfOptions.java`,
  `PdfLabels.java:134`, `PreviewWindow.java:566`, `README.md:944`, PR 123
- [x] Hardware check written into the release steps — `RELEASING.md` ("Before the tag", step 2), PR 111
- [x] The writing options of `PdfDocument` are a separate immutable `PdfOptions` (#129, `docs/REVIEW.md` 🟡 4),
  released in 3.0.0: 19 setters removed, `options(...)` in their place, and an upgrade table in both READMEs;
  `PdfDocument` is 759 lines (946 before) — `PdfOptions.java`, `PdfDocument.java`, `README.md:628`, PR 130
- [x] The hardware check tool asks what it needs and reports in Arabic too. The office printer must list A4, the
  receipt printer must not be the office one, and the scanner is asked about before anything prints. The drawer
  passes on the first pin that opens it. `hardware-check-report.ar.md` is written next to the English report —
  `HardwareCheck.java`, `HardwareCheckTest.java` (8 tests), `docs/HARDWARE-CHECK.md`, PRs 132 and 133
- [x] The build checks that the documentation agrees (`docs/REVIEW.md` 🟡 6): every version line of both READMEs and
  of `SKILL.md` names the newest release of `CHANGELOG.md`, the "What's New" headings match, and the two READMEs have
  the same sections and examples in the same order, each example the same code. It found two examples where the
  Arabic README had drifted, fixed in the same change. `SKILL.md` is checked for its version lines only —
  `DocumentationAgreesTest.java`, `RELEASING.md` (step 4 before the tag), PR 146
- [x] Each README shows screenshots in its own language, and a Maven Central badge; "What's New" keeps the 3.x
  releases — `docs/screenshots/en`, `docs/screenshots/ar`, `README.md:3`, PR 143
- [x] The license is the Apache License 2.0 on master, not released yet; 3.1.0 and earlier stay under MIT, as `NOTICE`
  says. The next release is the first under it — `LICENSE`, `NOTICE`, `pom.xml:21`, `README.md:1360`,
  `CHANGELOG.md` ("Unreleased"), PR 144

## In progress

- [ ] **Manual checks on real devices (#42)** — the tool is fixed (above); no full run exists, and none of #42's 10
  boxes is ticked — `docs/HARDWARE-CHECK.md`
  - Three releases that change what is drawn went out without it:
    - 3.0.0: PR 117 (letterheads, Code 128) and PR 123 (spaces no font knows, an emoji in Arabic text);
    - 3.0.1: PR 135 (wide tables).
    #42 records 3.0.1 as skipped; 3.0.0 has no comment there. 3.1.0 drew nothing differently and needed none.
  - A run on 2026-12-02, before PRs 132 and 133, could not be used. One label printer stood for both the A4 printer
    and the receipt printer, and the scanner's answer was typed by hand.
  - Of the run of 2026-11-28, before the input was fixed: 40 × 25 mm labels on an XP-330B (E), the watermark left out
    on a copy (J) and the grouped Excel report (K) passed. The A4 invoice (A), the page range and duplex (G, H)
    passed only on "Microsoft Print to PDF", which does not count. The receipts (B), the scanner (C), the drawer (D)
    and labels on an A4 sheet (F) prove nothing or were not run.
  - Outside the tool: Linux with no system fonts, and converting a real program's template with Jaspersoft Studio 7,
    the one step of the Jasper 7 guide nobody has tried. 6.21.5 and 7.1.1 give the same paper on 83 generated
    templates, but none of them is a real program's.
- [ ] **Use in a real desktop program** — under way outside this repository, paper by paper. Two changes came from
  it: the wide lists that broke figures (PR 135) and a paper of selected invoices with their totals (PR 139), steps
  3 and 4 of moving its papers. Its other papers, its receipts and its labels are not moved yet. Its own evidence is
  not in this repository.

## Remaining

Nothing declared is left: no open pull request, no TODO, and the one open issue, #42, is in progress above.

Ideas of `docs/REVIEW.md` that have no issue and are not counted: stock note and purchase order, an invoice in two
languages, the code of the Egyptian e-receipt.

## Open questions

- 3.0.0 and 3.0.1 changed what is drawn and went out without the hardware check. Does the next release that touches
  printing wait for it? And should #42 record 3.0.0's skip, as it does 3.0.1's?
- 2.12.2 changed the preview window's toolbar (PR 112). Its layout has a test, but no hardware check is recorded for
  the release. Was it run, or not needed because only the layout changed?
- Dependabot alerts are still disabled on the repository (checked 2026-12-03), so a known vulnerability does not show
  by itself. Turn them on?
- Dependabot stored `mvnw.cmd` with CRLF in PR 120, against `.gitattributes`, and may do so again with the next wrapper.
  Leave it to the review of its pull requests, or ignore the wrapper in `.github/dependabot.yml`?
- Are the three uncounted ideas above planned? If so, each needs an issue.
- `DocumentationAgreesTest` compares the two READMEs fully but `SKILL.md` only by its version lines, since the skill is
  shorter and ordered differently. Is a feature missing from the skill caught well enough by review?
- `docs/REVIEW.md` describes 2.11.1. Eight of its findings are solved since: the PDF/A-3 batch, the hardware check as
  a release step, the repeated code, Jasper on 6.x, `?` by default, `PdfDocument` holding the writing options, Maven
  Central, and the READMEs drifting apart. Update it, or leave it as a dated review?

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
- 2026-12-03 (c5db4fe): 3.0.0 and 3.0.1 released and published on Maven Central (#36 closed, PRs 130-138); the
  hardware check tool fixed and its report in Arabic (PRs 132, 133); the group rows public and 3.1.0 under way (PRs
  139-141). Neither release ran the hardware check; nothing is ticked on #42.
- 2026-12-03 (d606b01): 3.1.0 released and published on Central, and the API baseline moved (PRs 141, 145); the
  documentation check in the build (PR 146), which closes the one remaining item; screenshots per language (PR 143);
  Apache 2.0 on master, unreleased (PR 144). Nothing is ticked on #42.
