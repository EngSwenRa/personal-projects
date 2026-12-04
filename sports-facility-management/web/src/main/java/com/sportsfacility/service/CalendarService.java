package com.sportsfacility.service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.sportsfacility.domain.Reservation;

/** iCalendar (RFC 5545) file for one reservation. */
@Service
public class CalendarService {
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");
    private static final DateTimeFormatter UTC =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final Labels labels;

    public CalendarService(Labels labels) {
        this.labels = labels;
    }

    public String ics(Reservation r, Locale locale) {
        String number = Integer.toString(r.getReservationId());
        StringBuilder out = new StringBuilder();
        line(out, "BEGIN:VCALENDAR");
        line(out, "VERSION:2.0");
        line(out, "PRODID:-//sports-facility//booking//EN");
        line(out, "BEGIN:VEVENT");
        line(out, "UID:reservation-" + number + "-" + r.getCreatedAt().toEpochMilli() + "@sports-facility");
        line(out, "DTSTAMP:" + UTC.format(r.getCreatedAt()));
        line(out, "DTSTART:" + UTC.format(instant(r.getStart())));
        line(out, "DTEND:" + UTC.format(instant(r.getEnd())));
        line(out, "SUMMARY:" + escape(labels.pitch(locale, r.getReservedPitch())));
        line(out, "DESCRIPTION:" + escape(labels.text(locale, "ticket.number", number)));
        line(out, "STATUS:" + (r.isConfirmed() ? "CONFIRMED" : "CANCELLED"));
        line(out, "END:VEVENT");
        line(out, "END:VCALENDAR");
        return out.toString();
    }

    private static Instant instant(LocalDateTime time) {
        return time.atZone(RIYADH).toInstant();
    }

    static String escape(String value) {
        return value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r", "")
                .replace("\n", "\\n");
    }

    /** Lines are folded at 75 octets without splitting a character. */
    private static void line(StringBuilder out, String content) {
        int used = 0;
        for (int i = 0; i < content.length();) {
            int codePoint = content.codePointAt(i);
            String character = Character.toString(codePoint);
            int bytes = character.getBytes(StandardCharsets.UTF_8).length;
            if (used + bytes > 75) {
                out.append("\r\n ");
                used = 1;
            }
            out.append(character);
            used += bytes;
            i += Character.charCount(codePoint);
        }
        out.append("\r\n");
    }
}
