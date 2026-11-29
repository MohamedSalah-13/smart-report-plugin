package com.smart.report.pdf;

import java.util.Objects;

/**
 * A line in an invoice or receipt ({@link Invoice}). All values are ready-made text, formatted in the program's
 * language.
 *
 * <pre>{@code
 * InvoiceLine.of("مسمار 10 مم", "12", "2.50", "30.00").withCode("NL-10").withUnit("علبة")
 * }</pre>
 */
public final class InvoiceLine {

    private final String name;
    private final String quantity;
    private final String price;
    private final String total;
    private final String code;
    private final String unit;
    private final String discount;

    private InvoiceLine(String name, String quantity, String price, String total, String code, String unit,
                        String discount) {
        this.name = Objects.requireNonNull(name, "name");
        this.quantity = quantity == null ? "" : quantity;
        this.price = price == null ? "" : price;
        this.total = total == null ? "" : total;
        this.code = code == null ? "" : code;
        this.unit = unit == null ? "" : unit;
        this.discount = discount == null ? "" : discount;
    }

    /** The item, the quantity, the unit price, and the line total. */
    public static InvoiceLine of(String name, String quantity, String price, String total) {
        return new InvoiceLine(name, quantity, price, total, null, null, null);
    }

    /** The item code: shown in its own column in the detailed layout. */
    public InvoiceLine withCode(String value) {
        return new InvoiceLine(name, quantity, price, total, value, unit, discount);
    }

    /** The unit (piece, carton, kilo). */
    public InvoiceLine withUnit(String value) {
        return new InvoiceLine(name, quantity, price, total, code, value, discount);
    }

    /**
     * The discount on this line, as the program formats it: {@code "5.00"}, {@code "10%"}. On a page it gets a
     * column between the price and the total, drawn only when some line of the invoice has a discount; on a
     * receipt it is a short line under the item. {@code null} or blank = no discount on this line.
     */
    public InvoiceLine withDiscount(String value) {
        return new InvoiceLine(name, quantity, price, total, code, unit, value);
    }

    public String name() {
        return name;
    }

    public String quantity() {
        return quantity;
    }

    public String price() {
        return price;
    }

    public String total() {
        return total;
    }

    public String code() {
        return code;
    }

    public String unit() {
        return unit;
    }

    public String discount() {
        return discount;
    }
}
