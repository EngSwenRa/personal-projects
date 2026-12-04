package com.sportsfacility.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DecimalStyle;
import java.util.Locale;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.Pitch;

/** Translated texts and formats shared by pages, the invoice, the calendar file and reports. */
@Component
public class Labels {
    private final MessageSource messages;

    /**
     * Creates the component.
     *
     * @param messages the message source
     */
    public Labels(MessageSource messages) {
        this.messages = messages;
    }

    /**
     * Looks up a translated message.
     *
     * @param locale language
     * @param key message key
     * @param args values for the placeholders
     * @return the formatted message
     * @throws org.springframework.context.NoSuchMessageException if the key is unknown
     */
    public String text(Locale locale, String key, Object... args) {
        return messages.getMessage(key, args, locale);
    }

    /**
     * Returns the translated name of a pitch.
     *
     * @param locale language
     * @param pitch the pitch
     * @return the name
     */
    public String pitch(Locale locale, Pitch pitch) {
        return text(locale, "pitch." + pitch.getKind());
    }

    /**
     * Returns the translated name of an equipment code.
     *
     * @param locale language
     * @param code equipment code
     * @return the name, or the code itself if there is no translation
     */
    public String equipment(Locale locale, String code) {
        return messages.getMessage("equipment." + code, null, code, locale);
    }

    /**
     * Lists rented equipment as name and quantity, joined with the comma of the language.
     *
     * @param locale language
     * @param items the rentals
     * @return the list, empty if there are none
     */
    public String rentals(Locale locale, java.util.List<Equipment> items) {
        return items.stream().map(e -> equipment(locale, e.getType()) + " × " + e.getQuantity())
                .collect(java.util.stream.Collectors.joining(locale.getLanguage().equals("ar") ? "، " : ", "));
    }

    /**
     * Formats an amount with the translated currency text, without trailing zeros.
     *
     * @param locale language
     * @param amount the amount
     * @return the formatted amount
     */
    public String money(Locale locale, BigDecimal amount) {
        return text(locale, "money", amount.stripTrailingZeros().toPlainString());
    }

    /**
     * Formats a date with a pattern, keeping Western digits in every language.
     *
     * @param locale language of day and month names
     * @param date the date
     * @param pattern a {@code DateTimeFormatter} pattern
     * @return the formatted date
     */
    public String date(Locale locale, LocalDate date, String pattern) {
        return DateTimeFormatter.ofPattern(pattern, locale).withDecimalStyle(DecimalStyle.STANDARD).format(date);
    }

    /**
     * Formats a date with weekday, day, month name and year.
     *
     * @param locale language
     * @param date the date
     * @return the formatted date
     */
    public String longDate(Locale locale, LocalDate date) {
        return date(locale, date, "EEEE d MMMM yyyy");
    }

    /**
     * Formats a full hour as {@code HH:00}; 24 wraps to {@code 00:00}.
     *
     * @param hour the hour
     * @return the text
     */
    public static String hour(int hour) {
        return String.format(Locale.ROOT, "%02d:00", hour % 24);
    }

    /**
     * Formats an hour range, showing an end of 24 as {@code 24:00}.
     *
     * @param start first hour
     * @param end end hour
     * @return the range
     */
    public static String range(int start, int end) {
        return hour(start) + " – " + (end == 24 ? "24:00" : hour(end));
    }
}
