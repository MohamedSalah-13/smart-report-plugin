package com.smart.report.print;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * The cash drawer of this computer: whether one is fitted, the printer role it is wired to (a drawer opens through
 * a receipt printer), the pin, and the pulse length. Stored with the print settings
 * ({@link PrintSettings#drawer()}), so the settings screen and the till read the same value.
 *
 * <p>{@link #encode()} gives one line of text and {@link #decode} reads it leniently: a part that cannot be read
 * takes its value from {@link #NONE}. The class is immutable.</p>
 */
public final class DrawerSettings {

    /** The shortest and the longest pulse a drawer command takes, in milliseconds. */
    public static final int MIN_PULSE_MS = 2;
    public static final int MAX_PULSE_MS = 510;

    /** No drawer: the default until the shop says it has one. Pin 2 and 100 ms are what most drawers take. */
    public static final DrawerSettings NONE = new DrawerSettings(false, "", 2, 100);

    private final boolean fitted;
    private final String role;
    private final int pin;
    private final int pulseMs;

    private DrawerSettings(boolean fitted, String role, int pin, int pulseMs) {
        this.fitted = fitted;
        this.role = Objects.requireNonNull(role, "role").strip();
        if (pin != 2 && pin != 5) {
            throw new IllegalArgumentException("A drawer is on pin 2 or pin 5: " + pin);
        }
        if (pulseMs < MIN_PULSE_MS || pulseMs > MAX_PULSE_MS) {
            throw new IllegalArgumentException("The drawer pulse is " + MIN_PULSE_MS + " to " + MAX_PULSE_MS + " ms: "
                    + pulseMs);
        }
        this.pin = pin;
        this.pulseMs = pulseMs;
    }

    /** Whether this computer has a cash drawer. */
    public boolean fitted() {
        return fitted;
    }

    /** The printer role the drawer is wired to; blank = the computer's default printer. */
    public String role() {
        return role;
    }

    /** The pin the drawer is on: 2 or 5. */
    public int pin() {
        return pin;
    }

    /** The pulse length in milliseconds. */
    public int pulseMs() {
        return pulseMs;
    }

    public DrawerSettings withFitted(boolean value) {
        return new DrawerSettings(value, role, pin, pulseMs);
    }

    /** @param value a printer role, or blank for the computer's default printer */
    public DrawerSettings withRole(String value) {
        return new DrawerSettings(fitted, value == null ? "" : value, pin, pulseMs);
    }

    /** @throws IllegalArgumentException if not 2 or 5 */
    public DrawerSettings withPin(int value) {
        return new DrawerSettings(fitted, role, value, pulseMs);
    }

    /** @throws IllegalArgumentException if outside {@link #MIN_PULSE_MS} to {@link #MAX_PULSE_MS} */
    public DrawerSettings withPulseMs(int value) {
        return new DrawerSettings(fitted, role, pin, value);
    }

    /** The settings as one line of text: {@code fitted=true;role=thermal;pin=2;pulse=100}. */
    public String encode() {
        return "fitted=" + fitted + ";role=" + role + ";pin=" + pin + ";pulse=" + pulseMs;
    }

    /** Reads {@link #encode()} leniently; {@code null}, blank or unreadable parts take {@link #NONE}'s values. */
    public static DrawerSettings decode(String text) {
        if (text == null || text.isBlank()) {
            return NONE;
        }
        Map<String, String> values = new HashMap<>();
        for (String pair : text.split(";")) {
            int equals = pair.indexOf('=');
            if (equals > 0) {
                values.putIfAbsent(pair.substring(0, equals).strip().toLowerCase(Locale.ROOT),
                        pair.substring(equals + 1).strip());
            }
        }
        DrawerSettings settings = NONE.withFitted("true".equalsIgnoreCase(values.get("fitted")))
                .withRole(values.getOrDefault("role", ""));
        try {
            settings = settings.withPin(Integer.parseInt(values.getOrDefault("pin", "2")));
        } catch (IllegalArgumentException unreadable) {
            // السن 2.
        }
        try {
            settings = settings.withPulseMs(Integer.parseInt(values.getOrDefault("pulse", "100")));
        } catch (IllegalArgumentException unreadable) {
            // 100 ملّي ثانية.
        }
        return settings;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof DrawerSettings that && fitted == that.fitted && role.equals(that.role)
                && pin == that.pin && pulseMs == that.pulseMs;
    }

    @Override
    public int hashCode() {
        return Objects.hash(fitted, role, pin, pulseMs);
    }

    @Override
    public String toString() {
        return "DrawerSettings[" + encode() + "]";
    }
}
