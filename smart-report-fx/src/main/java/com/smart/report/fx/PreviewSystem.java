package com.smart.report.fx;

import com.smart.report.ReportException;
import com.smart.report.pdf.Paper;
import com.smart.report.pdf.PdfPrinter;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.List;
import java.util.Optional;

/**
 * What the preview touches outside the application: the computer's printers and the save dialog. Tests replace
 * it with a fake on {@link PdfPreview}, so no test sends paper to a real printer or opens a save dialog that waits
 * for someone to close it.
 */
interface PreviewSystem {

    /** The computer itself: {@link PdfPrinter} and the system's save dialog. */
    PreviewSystem REAL = new PreviewSystem() {
        @Override
        public List<String> printerNames() {
            return PdfPrinter.printerNames();
        }

        @Override
        public Optional<String> defaultPrinter() {
            return PdfPrinter.defaultPrinter();
        }

        @Override
        public void print(byte[] pdf, String printer, Paper paper, int copies) throws ReportException {
            PdfPrinter.print(pdf, printer, paper, copies);
        }

        @Override
        public void print(byte[] pdf, String printer, Paper paper, com.smart.report.pdf.PrintOptions options)
                throws ReportException {
            PdfPrinter.print(pdf, printer, paper, options);
        }

        @Override
        public File chooseSaveFile(FileChooser chooser, Window owner) {
            return chooser.showSaveDialog(owner);
        }
    };

    /** Called off the UI thread: with network printers it takes seconds. */
    List<String> printerNames();

    Optional<String> defaultPrinter();

    /** Called off the UI thread. */
    void print(byte[] pdf, String printer, Paper paper, int copies) throws ReportException;

    /** With a page range and two-sided printing; older fakes take the copies only. Called off the UI thread. */
    default void print(byte[] pdf, String printer, Paper paper, com.smart.report.pdf.PrintOptions options)
            throws ReportException {
        print(pdf, printer, paper, options.copies());
    }

    /** Called from the UI thread; {@code null} = the user cancelled. */
    File chooseSaveFile(FileChooser chooser, Window owner);

    /** Whether the printer says it takes this paper ({@link PdfPrinter#declaresPaper}). Called off the UI thread. */
    default boolean declaresPaper(String printer, Paper paper) throws ReportException {
        return PdfPrinter.declaresPaper(printer, paper);
    }

    /** Sends the cash drawer pulse through the printer ({@link PdfPrinter#openCashDrawer}). Called off the UI thread. */
    default void openCashDrawer(String printer, int pin, int pulseMs) throws ReportException {
        PdfPrinter.openCashDrawer(printer, pin == 5 ? PdfPrinter.DrawerPin.PIN_5 : PdfPrinter.DrawerPin.PIN_2, pulseMs);
    }

    /**
     * The {@link com.smart.report.print.OutputMode#ASK} question: print, preview or save; {@code null} = the user
     * cancelled. Called from the UI thread, and waits for the answer.
     */
    default com.smart.report.print.OutputMode ask(Window owner, PrintTexts texts) {
        javafx.scene.control.ButtonType print = new javafx.scene.control.ButtonType(texts.print());
        javafx.scene.control.ButtonType preview = new javafx.scene.control.ButtonType(texts.preview());
        javafx.scene.control.ButtonType save = new javafx.scene.control.ButtonType(texts.save());
        javafx.scene.control.ButtonType cancel = new javafx.scene.control.ButtonType(texts.cancel(),
                javafx.scene.control.ButtonBar.ButtonData.CANCEL_CLOSE);
        javafx.scene.control.Alert alert = new javafx.scene.control.Alert(
                javafx.scene.control.Alert.AlertType.CONFIRMATION, texts.askHeader(), print, preview, save, cancel);
        alert.setTitle(texts.askTitle());
        alert.setHeaderText(null);
        if (owner != null) {
            alert.initOwner(owner);
        }
        alert.getDialogPane().setNodeOrientation(texts.rightToLeft()
                ? javafx.geometry.NodeOrientation.RIGHT_TO_LEFT : javafx.geometry.NodeOrientation.LEFT_TO_RIGHT);
        javafx.scene.control.ButtonType chosen = alert.showAndWait().orElse(cancel);
        return chosen == print ? com.smart.report.print.OutputMode.PRINT
                : chosen == preview ? com.smart.report.print.OutputMode.PREVIEW
                : chosen == save ? com.smart.report.print.OutputMode.SAVE_PDF : null;
    }
}
