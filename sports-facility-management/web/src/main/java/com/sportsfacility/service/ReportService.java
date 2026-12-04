package com.sportsfacility.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.sportsfacility.domain.Pitch;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.store.DataStore;

/** Figures over the confirmed reservations whose playing date falls in a range. */
@Service
public class ReportService {
    public static final int MAX_DAYS = 92;
    public static final int OPEN_HOURS = BookingService.CLOSING_HOUR - BookingService.OPENING_HOUR;

    private final DataStore store;
    private final Labels labels;

    public ReportService(DataStore store, Labels labels) {
        this.store = store;
        this.labels = labels;
    }

    public record Occupancy(Pitch pitch, int bookedHours, int availableHours) {
        public int percent() {
            return availableHours == 0 ? 0 : Math.round(100f * bookedHours / availableHours);
        }
    }

    /** heatmap[day of week, Sunday first][hour - opening hour] counts booked pitch hours. */
    public record Report(LocalDate from, LocalDate to, Map<LocalDate, BigDecimal> revenue,
            List<Occupancy> occupancy, int[][] heatmap, BigDecimal totalRevenue, int bookings,
            List<Reservation> rows) {
    }

    public Report report(LocalDate from, LocalDate to) {
        if (to.isBefore(from)) {
            to = from;
        }
        if (ChronoUnit.DAYS.between(from, to) >= MAX_DAYS) {
            from = to.minusDays(MAX_DAYS - 1);
        }
        LocalDate first = from;
        LocalDate last = to;
        List<Reservation> rows = store.read(v -> v.reservations().stream()
                .filter(r -> !r.getDate().isBefore(first) && !r.getDate().isAfter(last))
                .sorted(java.util.Comparator.comparing(Reservation::getStart))
                .toList());
        Map<LocalDate, BigDecimal> revenue = new LinkedHashMap<>();
        first.datesUntil(last.plusDays(1)).forEach(d -> revenue.put(d, BigDecimal.ZERO));
        int[][] heatmap = new int[7][OPEN_HOURS];
        BigDecimal total = BigDecimal.ZERO;
        int count = 0;
        for (Reservation r : rows) {
            if (!r.isConfirmed()) {
                continue;
            }
            count++;
            total = total.add(r.calculateFee());
            revenue.merge(r.getDate(), r.calculateFee(), BigDecimal::add);
            int day = r.getDate().getDayOfWeek().getValue() % 7;
            for (int h = r.getStartHour(); h < r.getEndHour(); h++) {
                if (h >= BookingService.OPENING_HOUR && h < BookingService.CLOSING_HOUR) {
                    heatmap[day][h - BookingService.OPENING_HOUR]++;
                }
            }
        }
        int available = revenue.size() * OPEN_HOURS;
        List<Occupancy> occupancy = store.catalog().pitches().stream()
                .map(p -> new Occupancy(p, rows.stream()
                        .filter(r -> r.isConfirmed() && r.getReservedPitch().getFacilityID() == p.getFacilityID())
                        .mapToInt(Reservation::getTime).sum(), available))
                .toList();
        return new Report(first, last, revenue, occupancy, heatmap, total, count, rows);
    }

    /** UTF-8 with a byte order mark so spreadsheet programs read Arabic correctly. */
    public String csv(Report report, Locale locale) {
        StringBuilder out = new StringBuilder("\uFEFF");
        row(out, java.util.stream.Stream.of("csv.id", "field.date", "csv.start", "csv.end", "field.pitch",
                "invoice.customer", "field.email", "field.equipment", "field.total", "field.status")
                .map(k -> labels.text(locale, k)).toArray(String[]::new));
        for (Reservation r : report.rows()) {
            row(out, Integer.toString(r.getReservationId()), r.getDate().toString(),
                    Labels.hour(r.getStartHour()), r.getEndHour() == 24 ? "24:00" : Labels.hour(r.getEndHour()),
                    labels.pitch(locale, r.getReservedPitch()), r.getReservationCustomer().getName(),
                    r.getReservationCustomer().getEmail(), labels.rentals(locale, r.getEquipment()),
                    r.calculateFee().toPlainString(), labels.text(locale, "status." + r.getStatus()));
        }
        return out.toString();
    }

    private static void row(StringBuilder out, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(cell(cells[i]));
        }
        out.append("\r\n");
    }

    /** Quotes the value and disarms text that a spreadsheet would treat as a formula. */
    static String cell(String value) {
        String safe = value;
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
