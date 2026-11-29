/** A program with a module descriptor of its own that uses the library, as a JavaFX desktop program does. */
module smart.report.check {
    requires com.smart.report.api;
    requires com.smart.report.pdf;
    requires com.smart.report.fx;
    requires javafx.controls;
    // PdfPages.render gives a java.awt image.
    requires java.desktop;
    // The library's jars are automatic modules: they cannot say what they need. An automatic module reads every
    // module that is resolved, but a library with a real descriptor is resolved only when someone requires it.
    // These two have one, so the program names them; without them PDFBox fails with NoClassDefFoundError for
    // org.apache.commons.logging.LogFactory, and the library's own loggers for org.slf4j.Logger.
    requires org.apache.commons.logging;
    requires org.slf4j;
}
