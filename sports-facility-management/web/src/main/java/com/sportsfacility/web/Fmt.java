package com.sportsfacility.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Locale;

import com.sportsfacility.domain.Equipment;
import com.sportsfacility.domain.Pitch;
import com.sportsfacility.service.Labels;

/** The formats of one request, for use in templates. */
public class Fmt {
    private final Labels labels;
    private final Locale locale;

    /**
     * Creates the helper for one locale.
     *
     * @param labels translated texts and formats
     * @param locale language of the request
     */
    Fmt(Labels labels, Locale locale) {
        this.labels = labels;
        this.locale = locale;
    }

    /**
     * Returns the translated pitch name.
     *
     * @param pitch the pitch
     * @return the name
     */
    public String pitch(Pitch pitch) {
        return labels.pitch(locale, pitch);
    }

    /**
     * Returns the translated equipment name.
     *
     * @param code equipment code
     * @return the name
     */
    public String equipment(String code) {
        return labels.equipment(locale, code);
    }

    /**
     * Lists rented equipment.
     *
     * @param items the rentals
     * @return the joined list
     */
    public String rentals(List<Equipment> items) {
        return labels.rentals(locale, items);
    }

    /**
     * Formats an amount of money.
     *
     * @param amount the amount
     * @return the text
     */
    public String money(BigDecimal amount) {
        return labels.money(locale, amount);
    }

    /**
     * Formats a date in long form.
     *
     * @param date the date
     * @return the text
     */
    public String longDate(LocalDate date) {
        return labels.longDate(locale, date);
    }

    /**
     * Formats a date as day, short month and year.
     *
     * @param date the date
     * @return the text
     */
    public String shortDate(LocalDate date) {
        return labels.date(locale, date, "d MMM yyyy");
    }

    /**
     * Returns the short weekday name.
     *
     * @param date the date
     * @return the name
     */
    public String weekday(LocalDate date) {
        return labels.date(locale, date, "EEE");
    }

    /**
     * Returns the short month name.
     *
     * @param date the date
     * @return the name
     */
    public String month(LocalDate date) {
        return labels.date(locale, date, "MMM");
    }

    /**
     * Formats the Riyadh date of an instant in short form.
     *
     * @param instant the time
     * @return the text
     */
    public String joined(Instant instant) {
        return shortDate(LocalDate.ofInstant(instant, ZoneId.of("Asia/Riyadh")));
    }

    /**
     * Formats a full hour.
     *
     * @param hour the hour
     * @return the text
     */
    public String hour(int hour) {
        return Labels.hour(hour);
    }

    /**
     * Formats an hour range.
     *
     * @param start first hour
     * @param end end hour
     * @return the text
     */
    public String range(int start, int end) {
        return Labels.range(start, end);
    }
}
