# Changelog

## [3.2.3] - 2026-12-05

### Fixed
- A column of words keeps room for its longest text in two lines. A table that fitted its page with only the longest
  word of each column gave a column of words nothing more: an inventory sheet of seventeen columns on A4 on its side
  printed an item's name on four lines and grew a page. Such a column now asks for half its text and half its longest
  word, no more than a fifth of the page, and the table's type is made smaller, to 80% at most, where the page has not
  that room; past that the widths are shared as before. (#159)

## [3.2.2] - 2026-12-04

### Fixed
- A column held at its narrowest keeps its widest word whole. The wrap took the padding off a width that was the word
  plus the padding, and in float that came back a millionth of a point under the word: an invoice of eight columns on
  A5 printed "20.0" with "0" under it at text scale 1.1, and a thirteen-digit barcode broke the same way at scale 1.
  (#156)

## [3.2.1] - 2026-12-04

### Fixed
- A heading over the text before the signature boxes moves to a new page with them. The boxes took that text
  along rather than stand alone, and left the heading behind: a price quotation ended a page on its "Terms"
  heading alone, its terms and "signature and stamp" on the next. A heading over a table is unchanged. (#152)
- The text right under a summary - the amount in words - stays on the summary's page. It opened the next page
  alone, the figures it states on the page before, when a heading followed it or when it ended the document with
  the closing sentence: the summary now keeps room for its first line, and moves with it where there is none.
  (#154)

## [3.2.0] - 2026-12-03

### Added
- The parts of an account statement. `PdfDocument.head(title, under, opposite...)` - the title at the start with
  whose statement it is under it and the period opposite, where the printed line joins it - and `figure` /
  `figureTotal` - key figures in boxes of one width above the movements, the total filled in the header's colour -
  and `note` - a paragraph in small type and a muted colour that qualifies them.
  `PdfTable.rowSpanning(span, ...)` and `totalsSpanning(span, ...)` - a first cell across the first `span`
  columns, for the balance brought forward and the closing balance. `PdfTable.detailColumn(...)` and
  `details(title, lines)` - an invoice's items under its row, set in on a shade behind a bar, with columns of their
  own measured over every row, moving with their row and carrying on under their headings on the next page. (#148)

### Changed
- The license is now the Apache License 2.0, in place of MIT: it adds an explicit patent grant and matches
  PDFBox, POI and ZXing. A `NOTICE` file comes with it. Versions 3.1.0 and earlier stay under MIT.

### Fixed
- The closing sentence (`PdfDocument.footer`) no longer stands alone on a page: a document that ended at the foot
  of a page opened one holding that sentence and nothing else. The last thing drawn takes it along, and so do the
  signature boxes and a summary kept whole that end the document. (#148)

## [3.1.0] - 2026-12-03

### Added
- A report of groups in one table: `PdfTable.rowAcross(text, joinNext)` - a group's heading across every column,
  kept with its first row - `subtotal(...)` - a group's total, never alone at the top of a page - and
  `grandTotal(...)` - the closing total, set apart from the subtotals by a thick line above it and a double line
  below - are public. They were used by `FinancialStatement` and `AccountStatement` alone; nothing is drawn
  differently. (#139)

## [3.0.1] - 2026-12-03

### Fixed
- A table whose longest words do not fit the page is set in smaller type until they do, down to 6 points, where its
  widths were shared out and words and figures broke in two: "187,450" on one line and ".25" under it, read as another
  figure. Past 6 points a heading's word breaks before a figure does. A table that fits is drawn as before. (#135)

## [3.0.0] - 2026-12-02

### Upgrade notes
- `smart-report-jasper` brings JasperReports 7.1.1, which does not read templates of version 6. A report whose
  `.jrxml` or `.jasper` is not converted fails with a message that names the template, where JasperReports said only
  "Unable to load report". Convert them first, as the README says ("Moving templates to JasperReports 7"), and stay
  on 2.12.x until then. The other modules are not affected. (#37)
- A character that is in no font stops the document with a `MissingGlyphException` instead of printing `?`: an emoji
  in an item name stops the receipt until it is corrected. This holds for every document, the generic report and
  `PdfLabels`. To print `?` as before: `withFailOnMissingGlyphs(false)` in the options of the document,
  `failOnMissingGlyphs(false)` on the labels, or `FAIL_ON_MISSING_GLYPHS` set to `false` in the generic report. (#38)
- How a document is written moved from `PdfDocument` to `PdfOptions`. Its 19 methods for it, such as
  `printerDpi(203)`, `font(font)` or `showTitle(false)`, are now `options(o -> o.withPrinterDpi(203))` and so on; the
  README has the whole table ("Upgrading from 2.x"). A program that calls them is changed and compiled again.
  `withStyle(null)` goes back to the style of the paper, where `style(null)` threw. (#129)

### Added
- `PdfOptions`: the options of how a document is written, in one set that cannot change. A program can keep one for
  all its documents and give it with `document.options(shop)`, or change part of a document's with
  `document.options(o -> o.withCompactRows(true))`. `ReportLook.applyTo` changes only the options of the look, so
  the printer resolution, PDF/A-3 or Arabic-Indic digits that a program set before it stay. (#129)
- `MissingGlyphException` names the character and the text it is in (`character()`, `text()`). The preview window
  and the look pane show both, where they only said that the document could not be prepared. (#38)

### Changed
- The library's own groupId is `io.github.mohamedsalah-13`, the one it will have on Maven Central. JitPack still
  serves it as `com.github.MohamedSalah-13.smart-report-plugin`, so a program that takes it from JitPack changes only
  the version.

### Fixed
- `smart-report-jasper` no longer has the two vulnerabilities of JasperReports 6 that 2.12.3 named (CVE-2025-10492
  and CVE-2026-6009): a forged `.jasper` could run code of its own, and JasperReports 7 refuses it before any of it
  runs. (#37)
- A space that no font knows (U+2028, U+205F, U+3000) printed `?`. It is a space now, and U+2028 or U+2029 in a
  document starts a new line. (#38)
- A tab or a line break in the item name of a label printed `?`. It is a space now. (#38)
- An emoji in Arabic text printed `??`: putting the text in right-to-left order split it in two. (#38)

## [2.12.3] - 2026-12-01

### Fixed
- `smart-report-jasper` brings Jackson 2.18.11 instead of the 2.17.1 that JasperReports asks for, which has 16 known
  vulnerabilities, and with it woodstox 7.0.0. Two vulnerabilities of JasperReports 6 itself remain (CVE-2025-10492
  and CVE-2026-6009), fixed only in JasperReports 7: load only templates you trust. (#115)

## [2.12.2] - 2026-11-30

### Fixed
- The controls of the preview window fit again: what does not fit moves to a second row. Since 2.11.0 the print and
  save buttons could show "...", and the paper and the number of copies could not be read. (#112)

## [2.12.1] - 2026-11-29

### Fixed
- A cell indented with leading spaces (an item under its group in a tree report) no longer breaks its first word
  in two: the column is now as wide as the word with its indent. Before, a code such as `owala-5250` came out as
  `owala-525` with `0` under it when its column was at its narrowest. A wrapped indented cell keeps the indent on
  every line; it was dropped from all of them.

## [2.12.0] - 2026-11-29

### Fixed
- The generic PDF and Excel reports no longer need the `java.sql` module. They named the JDBC date types in
  code, so in a program on the module path that does not require `java.sql`, the first formatted cell failed
  with `NoClassDefFoundError: java/sql/Date`. JDBC dates are now recognised by name (`SqlTemporal`). (#94)

### Changed
- The account statement on a roll writes the date and description of a movement across the whole roll, above
  its amounts. Before, they were wrapped into the width of the first amount column.

### Added
- The library is checked on the module path: what a program with a `module-info` must require is in the README
  (Installation), and CI runs a small modular program against the jars. CI also runs the JavaFX tests on JavaFX
  25, and a test measures the time a receipt takes to reach the print service. (#94)
- A quotation from the ready invoice (`Invoice.Builder.validity` and `terms`), and a ready shift report for an
  80 or 58 mm roll, `ShiftReport`: head fields, sections of lines with totals, notes and signatures. (#93)
- A ready printers screen, `PrintersPane` (`smart-report-fx`): the printer of each role with a mark when it is
  not installed, whether it lists the role's paper, a test page, and the cash drawer with an "open now" button.
  The drawer is now a setting, `PrintSettings.drawer()` (`DrawerSettings`), and `PdfPrinter.openCashDrawer(
  settings)` opens it as set. (#92)
- A ready statement of figures in lines, `FinancialStatement`: section headings, rows, subtotals and a result,
  with one to three amount columns, for a profit and loss statement or a cash summary. (#91)
- A wider account statement: the opening balance as the first row (`opening`), up to two extra amount columns
  (`extraColumns`, `extras`), and the items of a document under its line (`detail`). (#90)
- The ready invoice takes a discount per line (`InvoiceLine.withDiscount`: a column on a page, a line under the
  item on a receipt, drawn only when a line has one) and signature boxes (`Invoice.Builder.signatures`). (#89)
- A JavaFX `TableView` as a report: `TableViewReport.of(table)` (`smart-report-fx`) gives one request for a PDF
  and an Excel sheet with the visible columns in screen order, the text each cell shows, and the rows as the
  screen sorts and filters them. Number columns and the columns to total are named by the program. A report row
  can now be a `Map` of field name to value. (#88)
- A ready settings screen for the look of the reports: `ReportLookPane` (`smart-report-fx`) has a control for
  every part of a `ReportLook` and a live preview of a real page as a report, an invoice or a receipt. (#87)
- What a report shows as part of the look: `ReportLook.withReportParts(letterhead, title, subtitle)` and
  `withClosingLine(shown, text)`, followed by the new `applyToReport`; `applyTo` stays for invoices, receipts
  and vouchers. `PdfDocument.showLetterhead`, `showTitle` and `showSubtitle` do it for one document. (#86)
- Compact table rows: `ReportLook.withCompactRows(true)` and `PdfDocument.compactRows(true)` fit about a fifth
  more rows on a page without changing the font. (#86)
- A colour of the program's own for the reports: `ReportLook.withBaseColor(0xRRGGBB)` and
  `PdfStyle.withBaseColor` work out the header, totals, stripes and lines from one colour and keep the text
  readable. Three more ready colour sets: `BLUE`, `PURPLE` and `CHARCOAL`. (#85)
- Larger or smaller text as one setting: `ReportLook.withTextScale(factor)` (0.7 to 1.6) is stored with the look
  and applies to every document, on a page and on a roll, the ready invoice, receipt, statement and voucher
  included. `PdfDocument.textScale(factor)` sets it for one document. (#84)

## [2.11.2] - 2026-11-29

### Fixed
- A `PdfBatch` of `pdfA3` documents is now a valid PDF/A-3B file. Before, the merge kept the attached files but
  lost their association with the document (veraPDF rule 6.8), and two documents attaching the same name kept only
  one of them. Now every attachment is in the batch, a repeated name gets its document number (`invoice-2.xml`),
  and a batch that mixes `pdfA3` and plain documents fails with a `ReportException`.

## [2.11.1] - 2026-11-28

### Fixed
- An EAN-13 barcode now fits a 40 mm label with `printerDpi(203)`. The narrowest bar may go down to two printer
  dots (0.25 mm), as label printers print it; before, it was rounded up to three dots and the label failed with
  "needs 42.4 mm". Without `printerDpi` nothing changes. (#77)

## [2.11.0] - 2026-11-28

### Added
- Print settings per kind of document: each kind (a sales receipt, a statement...) keeps its paper, printer or
  printer role, copies and way out (print, preview, save a PDF, or ask), with a ready settings pane and a trial
  print. One call, `PdfPreview.print(settings, kind, owner)`, then does what the settings say; a printer that is not
  installed opens the preview with a notice instead of printing elsewhere. (#43, #44)
- Ready-made documents: an invoice in three layouts that also prints as a receipt on an 80 or 58 mm roll, an account
  statement and a receipt/payment voucher, filled with the program's own text. (#46)
- Item labels with EAN-13 or Code 128 barcodes, on a label roll or an A4 sheet, and `ean13(...)` in documents. (#33)
- Barcode and QR modules in whole printer dots (`printerDpi(203)`), for codes that scan from thermal printers. (#48)
- PDF/A-3B with the e-invoice XML attached inside the PDF, checked with veraPDF. (#52)
- A report look a shop sets once: colour sets, a "printed on ... by ..." line, `1 / 3` page numbers, paper with a
  pre-printed letterhead, and the totals row in its own size. (#45)
- Negative amounts in red and bold cells in tables, and a stamp or signature image in the document body. (#34, #35)
- Arabic-Indic digits (`١٢٣`) for a whole document; codes for scanners stay Latin. (#39)
- Printing a page range and on both sides, from code and from the preview window. (#41)
- The cash drawer of a receipt printer, and asking a printer whether it lists a paper size. (#47)
- A header line above each group, or each group on a new page, in grouped generic reports. (#40)
- The preview window shows any PDF (a Jasper report, a file) and takes the program's icon. (#51)
- `AmountInWords`: 12 more currencies, lookup by ISO code, and negative amounts with a word of the program's. (#50)
- A scannable document code with a check digit (`DocumentCode`), and QR codes and barcodes as PNG images. (#49, #53)
- A wide generic PDF report can turn the page sideways from a number of columns. (#54)
- A javadoc jar for every module, and the public API documented in English. (#36)

### Changed
- Several copies on a thermal roll go out as one job each, so the printer cuts between them. (#47)
- The file name suggested by the preview's "Save PDF" no longer holds characters Windows refuses (`/ : * ?`). (#54)

## [2.10.0] - 2026-11-28
## [2.10.0] - 2026-11-28

### Added
- `PdfDocument.watermark("صورة")`: a large light word over every page, such as «صورة» on a copy of an invoice,
  «ملغاة» or `DRAFT`. It is translucent, so the content under it stays readable, and `watermark(text, color)` takes
  a colour. On a thermal roll it is repeated down the receipt. (#31)
- Subtotals by group in the generic PDF and Excel report: `groupBy("customer")` adds a subtotal row under each
  group, and `subtotalLabel(...)` changes its words. In the PDF a subtotal never starts a page alone, and in Excel
  the subtotals and the grand total are `SUBTOTAL` formulas that follow the header filter. (#32)

## [2.9.1] - 2026-11-28

### Changed
- The PDF page layout was rewritten so that every part of a document follows the same page rules. Documents come
  out exactly as before. (#30)

### Fixed
- A generic Excel report whose title starts or ends with an apostrophe (`'Q1' sales`) no longer fails: the sheet
  name drops the apostrophes at its ends, and the title cell keeps them. (#29)

## [2.9.0] - 2026-11-27

### Added
- `PdfDocument.pageBreak()`: the next part starts on a new page. It never leaves a blank page, and does nothing on a
  thermal roll. (#27)
- `PdfBatch`: several documents as one PDF and one print job, each with its own letterhead and page numbers.
  `PdfPreview.ofBatch` previews a batch and prints it. (#27)
- `PdfDocument.font(PdfFont)`: a font for one document, from a file or from bytes; other documents keep the
  program's font. (#26)
- `failOnMissingGlyphs(true)`: a character no font has stops the document with an error naming it, instead of
  printing `?`. The generic report takes both as parameters. (#26)

### Changed
- Copies of a document with more than one page are printed collated, as whole sets. (#27)

### Fixed
- `²`, `³`, `½`, `±` and other common symbols missing from the bundled font no longer print as `?` on a computer
  without Arial or DejaVu: they are drawn from Liberation Sans, which ships inside PDFBox. (#26)
- Invisible characters, such as the one phones add after `©`, no longer print as `?`. (#26)

## [2.8.0] - 2026-11-27

### Upgrade notes
- `ColumnDefinition` has a sixth component, `total`, so a record pattern that takes it apart
  (`case ColumnDefinition(var field, var header, var format, var align, var weight)`) needs a sixth variable.
  Compiled programs and every other use of the class keep working. (#23)

### Added
- Totals in the generic PDF and Excel report: `ColumnDefinition.withTotal()` adds a column up in a row under the
  table, in the column's format, and `totalsLabel` changes the row's label. In Excel each total is a `SUM` formula.
  (#23)

### Fixed
- An Arabic text in a Jasper template whose box is a little shorter than its line no longer prints nothing: its
  first line is drawn. A text that still prints nothing, in any language, is logged as a warning naming the report
  and the field. (#24)

## [2.7.1] - 2026-11-27

### Fixed
- 2.7.0 could not be downloaded from JitPack: its build ran on an old Maven that the new API check does not support.
  2.7.1 is the same release, built with a Maven wrapper; use it instead of 2.7.0.

## [2.7.0] - 2026-11-27

### Added
- `PdfPreview.printOrShow(owner)`: prints straight on the remembered printer without opening the preview, and opens
  the preview when there is none. (#16)
- Ctrl+P prints and Ctrl+S saves in the preview window. (#16)
- `ZatcaQr.phase2(...)`: the QR code of a ZATCA phase 2 simplified tax invoice. (#19)
- Amount in words for QAR, BHD, OMR and JOD, and in English (`AmountInWords.english`). (#19)

### Changed
- The generic Excel report freezes its header row with filter buttons, and is much faster on large reports. (#18)

### Fixed
- Arabic text disappeared from PDFs exported from Jasper templates. It is now drawn with the bundled Noto Naskh
  Arabic; Arabic text boxes need about 1.7 times the font size in height (see the README). (#20)
- A title on the generic Excel report no longer stretches the first column. (#18)

## [2.6.0] - 2026-11-27

### Added
- `PdfDocument.barcode(text)` (and `barcode(text, align)`, `barcode(text, heightMm, align)`): a Code 128 barcode
  drawn as vector bars with the code written under it, at the start, centre or end of the line in the document's
  direction, kept on one page. Its narrowest bar is 0.33 mm and narrows to fit a thin roll down to 0.25 mm; a code
  too long for that fails with a `ReportException` naming it rather than printing unreadable bars. Encoded by the
  ZXing core that `smart-report-pdf` already brings. (#13)

### Fixed
- Signature boxes no longer land alone at the top of a new page, away from the figures they sign for. When they
  do not fit under the summary before them, the summary moves to the next page with them, together with any text
  and space between the two (such as the amount in words). Text written straight before the boxes (no summary)
  moves with them the same way. When the group cannot move (it is taller than a page, or nothing but the first
  page's letterhead is above it), the last line of the text before the boxes goes with them instead. A thermal
  roll is drawn as before. (#14)

## [2.5.0] - 2026-11-27

### Upgrade notes
- `smart-report-excel` now brings Apache POI 6.0.0 (from 5.3.0), with its new dependencies (`jakarta.xml.bind-api`,
  `xmlsec` 4). A program that uses POI itself as well gets 6.0.0 unless it pins its own version. (#9)

### Added
- `PdfDocument.qrCode(text)` (and `qrCode(text, align)`, `qrCode(text, sizeMm, align)`): a QR code drawn as vector
  squares with its quiet zone, at the start, centre or end of the line in the document's direction, and kept on one
  page. A code wider than a thermal roll shrinks to fit, and the receipt is still cut right under it. Arabic text is
  encoded as UTF-8. The encoding is done by ZXing core 3.5.4 (Apache License 2.0, no dependencies of its own), which
  `smart-report-pdf` now brings. (#12)
- `ZatcaQr.payload(sellerName, vatNumber, timestamp, totalWithVat, vatTotal)` in `smart-report-api`: the text of the
  QR code a simplified tax invoice carries in Saudi Arabia (ZATCA e-invoicing, phase 1): the Base64 of its five TLV
  fields, with lengths in UTF-8 bytes. (#12)

### Changed
- Build plugins (compiler, surefire, jar, source) updated, the JavaFX the preview compiles against is 21.0.13.1, and
  the tests run on JUnit 6.1.3. (#6, #7)
- JasperReports 6.21.5 (from 6.21.3). (#10)

### Fixed
- The preview window opened a long receipt fitted whole into the window, as a strip too narrow to read. A roll now
  opens as wide as the window allows, up to twice its size; "Whole page" and "Fit width" still do what they say,
  and the view the user picks stays. (#11)
- The preview draws a page into an image of at most 8192 pixels a side, so a very long receipt no longer asks for
  an image hundreds of megabytes large; past that it is shown a little softer. Printing and saving are not affected.
  (#11)

## [2.4.0] - 2026-11-26

### Added
- `PdfDocument.letterheadOnEveryPage(true)` draws the letterhead (and logo) at the top of every page of a long
  document, with a continuing table's header under it.
- `PdfDocument.pageFooter(text)`: a small line at the bottom of every page, above the page number.
- `PdfDocument.signatures("المستلم", "المحاسب", "الختم")`: signature boxes side by side in reading order, kept together.
- Thermal receipt paper: `Paper.ROLL_80` and `Paper.ROLL_58` (and `Paper.roll` for other widths). A receipt is one
  page as long as its content, with a narrow style, and the printer is not asked for a paper size.
- The Excel report now applies a column's format (converted to an Excel format, values stay numbers and dates) and
  alignment; the weight stays PDF-only. (#5)

### Fixed
- A table header taller than a third of the page is drawn once (split if taller than a page) instead of repeating on
  every page and running off the paper.
- A field whose value is taller than a page continues on the next page instead of running off the paper. (#5)

### Changed
- PDFBox 3.0.8 (from 3.0.3) and slf4j 2.0.20 (from 2.0.16). (#5)

## [2.3.0] - 2026-11-26

### Added
- Amount in words (تفقيط): `AmountInWords.arabic` writes an amount the way an invoice does — «فقط سبعة آلاف ومائتا
  جنيه لا غير» — with the counted noun in the right form (singular, dual, plural, accusative) and numbers that agree
  with its gender. Ready currencies are EGP, SAR, AED, KWD and USD, and a program can define its own. (#4)

## [2.2.0] - 2026-11-26

### Added
- Per-column options for the generic PDF report: `ColumnDefinition.withFormat` (a number or date pattern, such as
  `#,##0.00` or `d MMMM yyyy`, with month names in the report's language), `withAlign` and `withWeight`, and
  `ReportRequest.Builder.addColumn(ColumnDefinition)`. Existing code that builds columns keeps working as before.

### Fixed
- A generic Excel report with an Arabic title or column headers now runs right to left, like the PDF report built
  from the same request; its direction can be set with `ExcelReportProvider.RIGHT_TO_LEFT`.
- The generic PDF report no longer prints values as raw `toString`: numbers get thousands separators
  (`1,234,567.5`), dates read `2026-11-26` or `2026-11-26 10:30:00`, and a column of numbers is aligned to the
  end of the line.
- Letters outside the basic Arabic block — ڤ, چ, گ, پ, ک, ی, ژ and the Urdu letters ٹ, ڈ, ڑ, ھ, ہ, ے — now join
  their neighbours instead of being drawn apart and breaking the word.

## [2.1.1] - 2026-11-26

### Fixed
- A table row taller than a whole page (a cell whose text wraps over more lines than the page holds) is no
  longer drawn past the bottom of the paper, where the rest of it was lost in print without any warning.
  The row now continues on the next page under the repeated table header. Rows that fit on a page are laid
  out exactly as before. (#1)
