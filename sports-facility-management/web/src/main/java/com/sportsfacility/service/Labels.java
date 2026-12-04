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

    public Labels(MessageSource messages) {
        this.messages = messages;
    }

    public String text(Locale locale, String key, Object... args) {
        return messages.getMessage(key, args, locale);
    }

    public String pitch(Locale locale, Pitch pitch) {
        return text(locale, "pitch." + pitch.getKind());
    }

    public String equipment(Locale locale, String code) {
        return messages.getMessage("equipment." + code, null, code, locale);
    }

    public String rentals(Locale locale, java.util.List<Equipment> items) {
        return items.stream().map(e -> equipment(locale, e.getType()) + " × " + e.getQuantity())
                .collect(java.util.stream.Collectors.joining(locale.getLanguage().equals("ar") ? "، " : ", "));
    }

    public String money(Locale locale, BigDecimal amount) {
        return text(locale, "money", amount.stripTrailingZeros().toPlainString());
    }

    public String date(Locale locale, LocalDate date, String pattern) {
        return DateTimeFormatter.ofPattern(pattern, locale).withDecimalStyle(DecimalStyle.STANDARD).format(date);
    }

    public String longDate(Locale locale, LocalDate date) {
        return date(locale, date, "EEEE d MMMM yyyy");
    }

    public static String hour(int hour) {
        return String.format(Locale.ROOT, "%02d:00", hour % 24);
    }

    public static String range(int start, int end) {
        return hour(start) + " – " + (end == 24 ? "24:00" : hour(end));
    }
}
