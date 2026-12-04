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

    Fmt(Labels labels, Locale locale) {
        this.labels = labels;
        this.locale = locale;
    }

    public String pitch(Pitch pitch) {
        return labels.pitch(locale, pitch);
    }

    public String equipment(String code) {
        return labels.equipment(locale, code);
    }

    public String rentals(List<Equipment> items) {
        return labels.rentals(locale, items);
    }

    public String money(BigDecimal amount) {
        return labels.money(locale, amount);
    }

    public String longDate(LocalDate date) {
        return labels.longDate(locale, date);
    }

    public String shortDate(LocalDate date) {
        return labels.date(locale, date, "d MMM yyyy");
    }

    public String weekday(LocalDate date) {
        return labels.date(locale, date, "EEE");
    }

    public String month(LocalDate date) {
        return labels.date(locale, date, "MMM");
    }

    public String joined(Instant instant) {
        return shortDate(LocalDate.ofInstant(instant, ZoneId.of("Asia/Riyadh")));
    }

    public String hour(int hour) {
        return Labels.hour(hour);
    }

    public String range(int start, int end) {
        return Labels.range(start, end);
    }
}
