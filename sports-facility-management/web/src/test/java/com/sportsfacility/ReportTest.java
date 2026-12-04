package com.sportsfacility;

import static com.sportsfacility.Fixture.TODAY;
import static com.sportsfacility.Fixture.tomorrow;
import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.context.support.ResourceBundleMessageSource;

import com.sportsfacility.domain.DuplicateCustomerException;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.service.BookingRequest;
import com.sportsfacility.service.ChartService;
import com.sportsfacility.service.Labels;
import com.sportsfacility.service.ReportService;

class ReportTest {
    @TempDir
    Path directory;

    private static Labels labels() {
        var source = new ResourceBundleMessageSource();
        source.setBasename("i18n/messages");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return new Labels(source);
    }

    @Test
    void revenueOccupancyHeatmapAndCsv() throws DuplicateCustomerException {
        Fixture f = new Fixture(directory);
        int id = f.accounts.register("=HYPERLINK(\"x\"), \"q\"", "one@example.com", Fixture.PASSWORD).getId();
        f.bookings.book(id, tomorrow(1, 10, 2));
        f.bookings.book(id, new BookingRequest(2, TODAY.plusDays(1), 10, 1, Map.of("racket", 2)));
        Reservation cancelled = f.bookings.book(id, tomorrow(3, 20, 4));
        f.bookings.cancel(cancelled.getReservationId(), id);
        ReportService reports = new ReportService(f.store, labels());
        var report = reports.report(TODAY, TODAY.plusDays(1));
        assertThat(report.totalRevenue()).isEqualByComparingTo("340");
        assertThat(report.bookings()).isEqualTo(2);
        assertThat(report.revenue().get(TODAY)).isEqualByComparingTo("0");
        assertThat(report.revenue().get(TODAY.plusDays(1))).isEqualByComparingTo("340");
        assertThat(report.occupancy()).extracting(ReportService.Occupancy::bookedHours).containsExactly(2, 1, 0);
        assertThat(report.occupancy().get(0).availableHours()).isEqualTo(32);
        assertThat(report.occupancy().get(0).percent()).isEqualTo(6);
        int saturday = 6;
        assertThat(report.heatmap()[saturday][2]).isEqualTo(2);
        assertThat(report.heatmap()[saturday][3]).isEqualTo(1);

        String csv = reports.csv(report, Locale.forLanguageTag("ar"));
        assertThat(csv).startsWith("\uFEFF").contains("رقم الحجز", "\"'=HYPERLINK(\"\"x\"\"), \"\"q\"\"\"", "ملغى");
        assertThat(csv.getBytes(java.nio.charset.StandardCharsets.UTF_8)).startsWith((byte) 0xEF, (byte) 0xBB, (byte) 0xBF);
        assertThat(csv.split("\r\n")).hasSize(4);

        ChartService charts = new ChartService(labels());
        for (String language : new String[] {"ar", "en"}) {
            Locale locale = Locale.forLanguageTag(language);
            assertThat(charts.revenue(report.revenue(), locale) + charts.occupancy(report.occupancy(), locale)
                    + charts.heatmap(report.heatmap(), locale)).contains("<svg", "<title>", "class=\"mark\"", "heat5")
                    .doesNotContain("style=", "NaN", "Infinity", "width=\"-");
        }
    }

    @Test
    void emptyAndReversedRangesAreSafe() {
        Fixture f = new Fixture(directory);
        ReportService reports = new ReportService(f.store, labels());
        var report = reports.report(TODAY, TODAY.minusDays(5));
        assertThat(report.revenue()).hasSize(1);
        assertThat(reports.report(TODAY.minusYears(3), TODAY).revenue()).hasSize(ReportService.MAX_DAYS);
        assertThat(new ChartService(labels()).heatmap(report.heatmap(), Locale.ENGLISH)).doesNotContain("NaN");
    }
}
