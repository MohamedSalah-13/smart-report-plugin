# Project Status

- **Last reviewed:** 2026-12-26
- **Commit:** bb281c3 (master)
- **Summary:** 43 done · 2 in progress · 0 remaining

CI passed on bb281c3, the merge of PR 172: Ubuntu and Windows, Java 21 and 25. `./mvnw verify` was run on 2026-12-25 for
that pull request: 1106 tests, none failed or skipped, and japicmp found no change of the API from v3.2.3; three long
lines of a test were wrapped after it and the width tests run again. It was not run again for this review. Of the 34
GitHub issues, 33 are closed (all as completed) and 1 is open, #42. No pull request is open; beside `master` GitHub has
only the merged branch of PR 171. Nothing is released after 3.2.3: of the 23 commits on `master` since the tag, one
changes the library's code, the fix of PR 172 in `TablePart.java`; the others are merges, or change the build,
Dependabot's settings, a test and the documentation. The code has no TODO, FIXME, disabled test or unimplemented method.
The ten `UnsupportedOperationException`s are `catch` clauses: tests with no display, and a font that cannot be read.

## Done

Releases

- [x] 2.12.3 released: tag, JitPack build, GitHub release, API baseline moved — PRs 115 and 116
- [x] 3.0.0 released on 2026-12-02 (JasperReports 7, #38, `PdfOptions`): tag `v3.0.0` on 90da9d1, JitPack build,
  GitHub release, API baseline moved and the japicmp excludes removed (PR 134). It went out without the hardware
  check (#42, below) — `CHANGELOG.md`, PRs 131 and 134
- [x] 3.0.1 released on 2026-12-03, a table wider than its page (below): tag `v3.0.1` on 2ca62eb, JitPack build,
  GitHub release, API baseline moved. The hardware check was skipped (#42) — PRs 136 and 137
- [x] 3.1.0 released on 2026-12-03, the public group rows (below): tag `v3.1.0` on f320dc9, CI, JitPack and the
  Central upload green on the tag, GitHub release, published on Central, API baseline moved to `v3.1.0`. Nothing is
  drawn differently, so `RELEASING.md` let it skip the hardware check — PRs 140, 141 and 145
- [x] 3.2.0, 3.2.1 and 3.2.2 released on 2026-12-04: tags `v3.2.0` on 49c7c6e, `v3.2.1` on 32d3d9f and `v3.2.2` on
  88c84d5, JitPack builds, GitHub releases, published on Central, API baseline moved after each. All three change what
  a page looks like and went out without the hardware check (#42, below) — `CHANGELOG.md`, PRs 150, 151, 153, 155, 157
  and 158
- [x] 3.2.3 released: tag `v3.2.3` on 51d609e, CI and JitPack green, published on Central and the API baseline moved on
  2026-12-05; its GitHub release (Latest) was created on 2026-12-13. It changes the widths of a table's columns and
  went out without the hardware check (#42, below) — `pom.xml:66`, PRs 160 and 161
- [x] Maven Central (#36, closed): every release from 3.0.0 to 3.2.3 is published as
  `io.github.mohamedsalah-13:<module>:X.Y.Z`, with every pom, jar, signature, sources jar and javadoc jar. A program with an empty local repository and no JitPack
  resolves them from Central alone. The coordinates are in both READMEs and the skill, and `RELEASING.md` has Publish
  as step 4 after the tag. The tag uploads of 3.0.0 and 3.0.1 failed on an empty `MAVEN_GPG_KEY` and were uploaded
  again by hand, and 3.2.0's failed because the runner could not download Maven and was run again; the others went
  through on the tag — `.github/workflows/central.yml`, `RELEASING.md` ("Maven Central"), PRs 127 and 138

Documents and look

- [x] Ready documents: invoice, receipt, account statement, voucher (#46) — `smart-report-pdf/.../Invoice.java`, `AccountStatement.java`, `Voucher.java`
- [x] Discount per line, signatures, quotation (#89, #93) — `InvoiceLine.java`, `Invoice.java` (`validity`)
- [x] Wider account statement, with items under a movement (#90) — `AccountStatement.java` (`extraColumns`)
- [x] Financial statement in lines and shift report (#91, #93) — `FinancialStatement.java`, `ShiftReport.java`
- [x] Look a shop sets once: text size, own colour, compact rows, report parts, page numbers (#45, #84, #85, #86) — `ReportLook.java`
- [x] Cell formatting, image in the body, Arabic-Indic digits, group headers (#34, #35, #39, #40) — `CellStyle.java`, `ImageParts.java`, `Typesetter.java`, `ReportRequest.java`
- [x] PDF/A-3 with an attached file, for one document (#52) and for a batch (2.11.2) — `PdfArchive.java`, `PdfBatch.java:128`, `PdfA3Test.java:178`
- [x] A table wider than its page is set in smaller type, down to 6 points, so no figure breaks in two; past that a
  heading's word breaks first (3.0.1) — `TablePart.java:577` (`fittingScale`), `WideTableTest.java`, PR 135
- [x] A report of groups in one table: `rowAcross`, `subtotal` and `grandTotal` are public, released in 3.1.0; nothing
  is drawn differently — `PdfTable.java:262`, `GroupRowsTest.java`, PR 139
- [x] The parts of an account statement, released in 3.2.0: `head`, `figure`, `figureTotal` and `note` on the
  document, `rowSpanning`, `totalsSpanning`, `detailColumn` and `details` on the table. In both READMEs and the skill —
  `PdfDocument.java:500`, `PdfTable.java:126`, `StatementPartsTest.java` (29 tests), `README.md:633`, PR 148
- [x] Nothing is left alone on a page: the closing sentence (3.2.0), a heading over the text before the signatures and
  the amount in words under a summary (3.2.1) — `PageWriter.java:392` (`textUnder`), `PageFurnitureTest.java`, PRs
  148, 152 and 154
- [x] A column at its narrowest keeps its figure whole (3.2.2), and a column of words has room for its longest text in
  two lines (3.2.3) — `TablePart.java:36` (`ROUNDING_ROOM`), `TablePart.java:488` (`twoLineWidths`),
  `WideTableTest.java`, PRs 156 and 159
- [x] A column left empty to write in, a signature or a note, keeps a width for its heading on a page too narrow for
  every heading; on `master` and not released. It was left no width, and its heading was drawn over the column next to
  it. The heading stays whole while the page holds it with the figures; past that it is cut in its column, and never at
  the cost of a figure that is whole without it — `TablePart.java:543` (`cellsFirst`), `WideTableTest.java`, PR 172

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
- [x] The letterhead rules and the Code 128 bars in one place each (🟡 3 of the 2.11.1 review), released in 3.0.0 —
  `LetterheadText.java`, `SymbolParts.java` (`drawCode128`), `LetterheadTextTest.java`, PR 117
- [x] `smart-report-jasper` on JasperReports 7.1.1 (#37), released in 3.0.0: no known vulnerability (OSV, 93 packages),
  a clear message for a template of version 6, and a migration guide — `pom.xml:60`, `JasperReportProvider.java`,
  `README.md:1287`, PR 119
- [x] Maven wrapper 3.10.3 (3.10.2 in PR 121); JitPack builds with it. Dependabot moved it in PR 162 and stored
  `mvnw.cmd` with CRLF, as it had in PR 120, against `.gitattributes`: the file was put back, both READMEs and
  `RELEASING.md` name the new Maven, and Dependabot now leaves the wrapper alone, so Maven is moved by hand —
  `.mvn/wrapper/maven-wrapper.properties`, `.github/dependabot.yml:28`, PRs 121, 162 and 164
- [x] A character that is in no font stops the document instead of printing `?` (#38), released in 3.0.0: every
  document, the generic report and the labels, with the character and its text in the error and in the preview, and
  `withFailOnMissingGlyphs(false)` to print `?` as before — `MissingGlyphException.java`, `PdfOptions.java`,
  `PdfLabels.java:134`, `PreviewWindow.java:566`, `README.md:1012`, PR 123
- [x] Hardware check written into the release steps — `RELEASING.md` ("Before the tag", step 2), PR 111
- [x] The writing options of `PdfDocument` are a separate immutable `PdfOptions` (#129, 🟡 4 of the 2.11.1 review),
  released in 3.0.0: 19 setters removed, `options(...)` in their place, and an upgrade table in both READMEs;
  `PdfDocument` went from 946 lines to 759 (849 now) — `PdfOptions.java`, `PdfDocument.java`, `README.md:696`, PR 130
- [x] The hardware check tool asks what it needs and reports in Arabic too. The office printer must list A4, the
  receipt printer must not be the office one, and the scanner is asked about before anything prints. The drawer
  passes on the first pin that opens it. `hardware-check-report.ar.md` is written next to the English report —
  `HardwareCheck.java`, `HardwareCheckTest.java` (8 tests), `docs/HARDWARE-CHECK.md`, PRs 132 and 133
- [x] The build checks that the documentation agrees (🟡 6 of the 2.11.1 review): every version line of both READMEs and
  of `SKILL.md` names the newest release of `CHANGELOG.md`, the "What's New" headings match, and the two READMEs have
  the same sections and examples in the same order, each example the same code. It found two examples where the
  Arabic README had drifted, fixed in the same change. `SKILL.md` is checked for its version lines only —
  `DocumentationAgreesTest.java`, `RELEASING.md` (step 4 before the tag), PR 146
- [x] Each README shows screenshots in its own language, and a Maven Central badge; "What's New" keeps the 3.x
  releases — `docs/screenshots/en`, `docs/screenshots/ar`, `README.md:3`, PR 143
- [x] The license is the Apache License 2.0, released from 3.2.0 on; 3.1.0 and earlier stay under MIT, as `NOTICE`
  says — `LICENSE`, `NOTICE`, `pom.xml:21`, `CHANGELOG.md` (3.2.0), PR 144
- [x] Library updates of Dependabot, on `master` and not released: OpenPDF 1.3.43 to 1.3.45 (`smart-report-jasper`),
  ZXing core 3.5.4 to 3.6.0, POI 6.0.0 to 6.0.1, maven-surefire-plugin 3.6.1 to 3.7.0 and maven-source-plugin 3.4.0
  to 3.5.0. For PR 167 the dependency tree changes in the named versions only, and ZXing 3.6.0 draws 29 sample
  symbols (QR, Code 128, EAN-13) exactly as 3.5.4 did. Dependabot closed its PR 166 itself, as no longer needed —
  `pom.xml:58`, `smart-report-jasper/pom.xml:27`, PRs 162, 165 and 167
- [x] `docs/REVIEW.md` is a review of 3.2.3, written on 2026-12-25: no critical finding, one important one (the
  hardware check, #42 below) and seven improvements. The numbers this file and `DocumentationAgreesTest` cite are
  those of the 2.11.1 review, kept in a table at the end of the new one — `docs/REVIEW.md`, PR 168
- [x] The repository's settings (🟡 3 of `docs/REVIEW.md`), set on 2026-12-25. Dependabot alerts and its security
  updates are on, so a known vulnerability in a library shows by itself and Dependabot opens a pull request for its
  fix; no alert is open (checked on 2026-12-26). The ruleset `master: CI before merge` asks for the four "Build and
  test" jobs before a merge and refuses a direct push of a commit that has not passed them, the maintainer's too.
  The release steps follow it: the release commits go through a pull request and only the tag is pushed — GitHub's
  settings (ruleset 30501928), `RELEASING.md` ("Before the tag", steps 1 and 7 to 9), PR 170
- [x] The widths of a table's columns are tested on random sheets (part of 🟡 2 of `docs/REVIEW.md`): 300 in each build,
  from a fixed seed, held to what the code promises of every table. It found the fault of the empty column (above) and
  covers such columns since its fix. A failure prints the sheet as code and the seed that draws it again —
  `ColumnWidthPropertyTest.java` (6 tests), PRs 171 and 172

## In progress

- [ ] **Manual checks on real devices (#42)** — the tool is fixed (above); no full run exists, and none of #42's 10
  boxes is ticked (checked on 2026-12-26; the issue was last touched on 2026-12-03) — `docs/HARDWARE-CHECK.md`
  - One change to what is drawn is on `master` and waits for the check before its release: PR 172 (the width of a
    column left empty in a table too wide for its headings, and a heading in a column narrower than its padding).
    ZXing 3.6.0 (PR 167) is the one library update that could have changed a symbol, and the 29 samples compared came
    out the same.
  - Six releases that change what is drawn went out without it:
    - 3.0.0: PR 117 (letterheads, Code 128) and PR 123 (spaces no font knows, an emoji in Arabic text);
    - 3.0.1: PR 135 (wide tables);
    - 3.2.0: PR 148 (the statement's parts, the closing sentence);
    - 3.2.1: PRs 152 and 154 (what moves to the next page together);
    - 3.2.2 and 3.2.3: PRs 156 and 159 (column widths, and the type of a table almost too wide).
    #42 records 3.0.1 as skipped and has no comment for the others. The pull requests of 3.2.0 and 3.2.1 say it was
    skipped; those of 3.2.2 and 3.2.3 do not mention it. 3.1.0 drew nothing differently and needed none.
  - A run on 2026-12-02, before PRs 132 and 133, could not be used. One label printer stood for both the A4 printer
    and the receipt printer, and the scanner's answer was typed by hand.
  - Of the run of 2026-11-28, before the input was fixed: 40 × 25 mm labels on an XP-330B (E), the watermark left out
    on a copy (J) and the grouped Excel report (K) passed. The A4 invoice (A), the page range and duplex (G, H)
    passed only on "Microsoft Print to PDF", which does not count. The receipts (B), the scanner (C), the drawer (D)
    and labels on an A4 sheet (F) prove nothing or were not run.
  - Outside the tool: Linux with no system fonts, and converting a real program's template with Jaspersoft Studio 7,
    the one step of the Jasper 7 guide nobody has tried. 6.21.5 and 7.1.1 give the same paper on 83 generated
    templates, but none of them is a real program's.
- [ ] **Use in a real desktop program** — under way outside this repository, paper by paper. Every change
  in the code from 3.0.1 to 3.2.3 came from it: the wide lists that broke figures (PR 135), a paper of selected invoices with their totals (PR 139),
  the account statement (PR 148), the price quotation (PRs 152 and 154), the invoice on A5 (PR 156) and the inventory
  sheet (PR 159). Which of its papers are fully moved, and its receipts and labels, cannot be seen from here: its own
  evidence is not in this repository. No change has come from it since 3.2.3, of 2026-12-05: PR 172 came from
  the random sheets.

## Remaining

Nothing declared is left: no TODO, no open pull request, and the one open issue, #42, is in progress above.

Findings and ideas of `docs/REVIEW.md` (2026-12-25) that have no issue and are not counted:

- Process and build: one release for a batch of fixes instead of one for each; the rules of the column widths moved
  out of `TablePart`, which PR 172 made longer; a coverage report and a timing step in CI; the README's examples
  compiled by a test, a table of contents and a link to the javadoc.
- Product: buttons a program adds to the preview window; column headers on two levels, with a trial balance; the
  account statement and the financial statement as an Excel sheet; a printer report from the printers screen; the
  amount in words in French. And, from the 2.11.1 review: stock note and purchase order, an invoice in two languages,
  the code of the Egyptian e-receipt.

## Open questions

- Six releases changed what is drawn and went out without the hardware check, though `RELEASING.md` asks for it. Does
  the next one, which carries PR 172, wait for it, or does the rule change to say when it may be skipped?
  `docs/REVIEW.md` (🟠 1) suggests one full run, then two rules: a change of layout is covered by the snapshots and the
  preview, a change in how a job reaches a printer needs a device. And should #42 record the skips of 3.0.0 and 3.2.0
  to 3.2.3, as it does 3.0.1's?
- 2.12.2 changed the preview window's toolbar (PR 112). Its layout has a test, but no hardware check is recorded for
  the release. Was it run, or not needed because only the layout changed?
- The fix of PR 172 and the library updates are on `master` and not released, and `CHANGELOG.md` has no entry for
  either; it named PDFBox 3.0.8 and slf4j 2.0.20 when they came (`CHANGELOG.md:361`). Do they go out as 3.2.4 now, or
  wait for more fixes?
- The `maven-release-tag` skill merges into `master` locally and pushes `master` itself, which the new ruleset
  refuses. Is the skill changed to go through a pull request, or is a release made by hand along `RELEASING.md`
  (steps 4 to 9 before the tag), as 3.2.0 to 3.2.3 were?
- Which of the uncounted findings and ideas above are planned? Each one that is needs an issue.
- `DocumentationAgreesTest` compares the two READMEs fully but `SKILL.md` only by its version lines, since the skill is
  shorter and ordered differently. Is a feature missing from the skill caught well enough by review?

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
- 2026-12-13 (0c5936c): 3.2.0, 3.2.1 and 3.2.2 released everywhere, the first under Apache 2.0 (PRs 148-158); 3.2.3
  on JitPack and Central on 2026-12-05, its GitHub release added during this review (PRs 159-161).
  Dependabot's PR 162 is open. Nothing is ticked on #42.
- 2026-12-25 (7cfb54f): Dependabot's library updates merged (PRs 162, 165 and 167) and its wrapper updates turned off
  (PR 164); `docs/REVIEW.md` rewritten for 3.2.3 (PR 168); the merged branches removed from GitHub. No source file
  changed and nothing was released. Nothing is ticked on #42.
- 2026-12-25 (eea5e0e): Dependabot alerts and security updates turned on, and a ruleset put on `master` that asks
  for CI before a merge; `RELEASING.md` follows it, with the release commits on a branch and only the tag pushed.
  Since 7cfb54f only this file changed (PR 169). No source file changed and nothing was released. Nothing is ticked
  on #42.
- 2026-12-26 (bb281c3): the release steps follow the ruleset (PR 170); the column widths tested on random sheets (PR
  171), which found that a column left empty could be left no width, and its fix (PR 172), the first change to the
  library's code since 3.2.3. Nothing was released. Nothing is ticked on #42.
