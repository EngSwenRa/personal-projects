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

/**
 * Figures over the reservations whose playing date falls in a range. Totals count confirmed reservations only; the
 * row list also includes cancelled ones.
 */
@Service
public class ReportService {
    public static final int MAX_DAYS = 92;
    public static final int OPEN_HOURS = BookingService.CLOSING_HOUR - BookingService.OPENING_HOUR;

    private final DataStore store;
    private final Labels labels;

    /**
     * Creates the service.
     *
     * @param store the data store
     * @param labels translated texts
     */
    public ReportService(DataStore store, Labels labels) {
        this.store = store;
        this.labels = labels;
    }

    /**
     * Usage of one pitch in a period.
     *
     * @param pitch the pitch
     * @param bookedHours confirmed booked hours
     * @param availableHours open hours in the period
     */
    public record Occupancy(Pitch pitch, int bookedHours, int availableHours) {
        /**
         * Returns the share of open hours that were booked.
         *
         * @return the rounded percentage, 0 if no hours were available
         */
        public int percent() {
            return availableHours == 0 ? 0 : Math.round(100f * bookedHours / availableHours);
        }
    }

    /**
     * Result of a report. In the heat map, heatmap[day of week, Sunday first][hour - opening hour] counts booked
     * pitch hours.
     *
     * @param from first day, after adjustment
     * @param to last day, after adjustment
     * @param revenue confirmed revenue for every day of the period
     * @param occupancy usage per pitch
     * @param heatmap booked hours by weekday and hour
     * @param totalRevenue confirmed revenue of the period
     * @param bookings number of confirmed reservations
     * @param rows all reservations of the period, earliest first
     */
    public record Report(LocalDate from, LocalDate to, Map<LocalDate, BigDecimal> revenue,
            List<Occupancy> occupancy, int[][] heatmap, BigDecimal totalRevenue, int bookings,
            List<Reservation> rows) {
    }

    /**
     * Computes the report of a period. A last day before the first is replaced by the first day, and a period longer
     * than {@value #MAX_DAYS} days is shortened by moving its first day forward.
     *
     * @param from first day
     * @param to last day
     * @return the report
     */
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
            // ISO numbering is Monday=1 to Sunday=7; the remainder makes Sunday index 0.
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

    /**
     * Exports the report rows as CSV. The text starts with a byte order mark so that spreadsheet programs read
     * Arabic correctly in UTF-8.
     *
     * @param report the report
     * @param locale language of headings and values
     * @return the CSV text
     */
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

    /**
     * Appends one CSV record ending in CRLF.
     *
     * @param out the target
     * @param cells the values
     */
    private static void row(StringBuilder out, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(cell(cells[i]));
        }
        out.append("\r\n");
    }

    /**
     * Quotes a value and disarms text that a spreadsheet would treat as a formula.
     *
     * @param value the value
     * @return the quoted cell
     */
    static String cell(String value) {
        String safe = value;
        // A leading apostrophe stops formula injection through names or other stored text.
        if (!safe.isEmpty() && "=+-@\t\r".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe;
        }
        return '"' + safe.replace("\"", "\"\"") + '"';
    }
}
