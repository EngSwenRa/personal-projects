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

/** Builds the iCalendar (RFC 5545) file for one reservation. */
@Service
public class CalendarService {
    private static final ZoneId RIYADH = ZoneId.of("Asia/Riyadh");
    private static final DateTimeFormatter UTC =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'", Locale.ROOT).withZone(ZoneOffset.UTC);

    private final Labels labels;

    /**
     * Creates the service.
     *
     * @param labels translated texts
     */
    public CalendarService(Labels labels) {
        this.labels = labels;
    }

    /**
     * Renders a reservation as a calendar with one event, with times in UTC.
     *
     * @param r the reservation
     * @param locale language of the summary and description
     * @return the file content with CRLF line endings
     */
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

    /**
     * Interprets a local time as Riyadh time.
     *
     * @param time the local time
     * @return the instant
     */
    private static Instant instant(LocalDateTime time) {
        return time.atZone(RIYADH).toInstant();
    }

    /**
     * Escapes a text value: backslash, semicolon, comma and line feed are escaped and carriage returns removed.
     *
     * @param value the text
     * @return the escaped text
     */
    static String escape(String value) {
        return value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\r", "")
                .replace("\n", "\\n");
    }

    /**
     * Appends one content line. Lines are folded at 75 octets without splitting a character.
     *
     * @param out the target
     * @param content the unfolded line
     */
    private static void line(StringBuilder out, String content) {
        int used = 0;
        for (int i = 0; i < content.length();) {
            int codePoint = content.codePointAt(i);
            String character = Character.toString(codePoint);
            int bytes = character.getBytes(StandardCharsets.UTF_8).length;
            if (used + bytes > 75) {
                // The leading space of a continuation line counts as one of its 75 octets.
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
