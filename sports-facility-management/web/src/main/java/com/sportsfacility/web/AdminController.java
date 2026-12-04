package com.sportsfacility.web;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import com.sportsfacility.domain.Reservation;
import com.sportsfacility.security.AppUser;
import com.sportsfacility.service.AccountService;
import com.sportsfacility.service.BookingException;
import com.sportsfacility.service.BookingService;
import com.sportsfacility.service.ChartService;
import com.sportsfacility.service.ReportService;
import com.sportsfacility.service.TicketSigner;

@Controller
@RequestMapping("/admin")
public class AdminController {
    private final BookingService bookings;
    private final AccountService accounts;
    private final ReportService reports;
    private final ChartService charts;
    private final TicketSigner signer;

    public AdminController(BookingService bookings, AccountService accounts, ReportService reports,
            ChartService charts, TicketSigner signer) {
        this.bookings = bookings;
        this.accounts = accounts;
        this.reports = reports;
        this.charts = charts;
        this.signer = signer;
    }

    @GetMapping
    String dashboard(Model model) {
        LocalDate today = bookings.today();
        var now = bookings.now();
        List<Reservation> confirmed = bookings.all().stream().filter(Reservation::isConfirmed).toList();
        List<Reservation> todays = confirmed.stream().filter(r -> r.getDate().equals(today)).toList().reversed();
        model.addAttribute("todays", todays);
        model.addAttribute("upcomingCount", confirmed.stream().filter(r -> r.getStart().isAfter(now)).count());
        model.addAttribute("revenue", reports.report(today.minusDays(29), today).totalRevenue());
        model.addAttribute("customerCount", accounts.all().stream().filter(c -> c.getRole().name()
                .equals("CUSTOMER")).count());
        return "admin/dashboard";
    }

    @GetMapping("/reservations")
    String reservations(@RequestParam(defaultValue = "upcoming") String show, Model model) {
        var now = bookings.now();
        List<Reservation> all = bookings.all();
        List<Reservation> rows = switch (show) {
            case "all" -> all;
            case "cancelled" -> all.stream().filter(r -> !r.isConfirmed()).toList();
            default -> all.stream().filter(r -> r.isConfirmed() && r.getEnd().isAfter(now)).toList().reversed();
        };
        model.addAttribute("show", show.equals("all") || show.equals("cancelled") ? show : "upcoming");
        model.addAttribute("rows", rows);
        return "admin/reservations";
    }

    @PostMapping("/reservations/{id:\\d{1,9}}/cancel")
    String cancel(@PathVariable int id, @AuthenticationPrincipal AppUser user) {
        try {
            bookings.cancel(id, user.getId());
        } catch (BookingException e) {
            if (e.error().status() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            return "redirect:/admin/reservations?failed";
        }
        return "redirect:/admin/reservations?cancelled";
    }

    @GetMapping("/reports")
    String report(@RequestParam(required = false) String from, @RequestParam(required = false) String to,
            Locale locale, Model model) {
        ReportService.Report report = range(from, to);
        model.addAttribute("report", report);
        model.addAttribute("revenueChart", charts.revenue(report.revenue(), locale));
        model.addAttribute("occupancyChart", charts.occupancy(report.occupancy(), locale));
        model.addAttribute("heatmapChart", charts.heatmap(report.heatmap(), locale));
        model.addAttribute("earningDays", report.revenue().entrySet().stream()
                .filter(e -> e.getValue().compareTo(BigDecimal.ZERO) > 0).toList());
        return "admin/reports";
    }

    @GetMapping("/reports.csv")
    ResponseEntity<byte[]> csv(@RequestParam(required = false) String from, @RequestParam(required = false) String to,
            Locale locale) {
        ReportService.Report report = range(from, to);
        String name = "reservations-" + report.from() + "-" + report.to() + ".csv";
        return ResponseEntity.ok().contentType(MediaType.parseMediaType("text/csv;charset=UTF-8"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(reports.csv(report, locale).getBytes(StandardCharsets.UTF_8));
    }

    private ReportService.Report range(String from, String to) {
        LocalDate today = bookings.today();
        LocalDate end = parse(to, today);
        return reports.report(parse(from, end.minusDays(29)), end);
    }

    private static LocalDate parse(String text, LocalDate fallback) {
        try {
            LocalDate date = text == null ? fallback : LocalDate.parse(text);
            return date.getYear() < 2000 || date.getYear() > 2100 ? fallback : date;
        } catch (DateTimeParseException e) {
            return fallback;
        }
    }

    public enum Verdict {
        VALID, CANCELLED, EXPIRED, INVALID
    }

    @GetMapping("/verify")
    String verify(@RequestParam(required = false) String token, Model model, HttpServletResponse response) {
        if (token != null && !token.isBlank()) {
            // A pasted verification address is accepted as well as the bare token.
            int marker = token.lastIndexOf("token=");
            String value = marker < 0 ? token : token.substring(marker + 6);
            Reservation reservation = signer.verify(value).orElse(null);
            Verdict verdict = reservation == null ? Verdict.INVALID
                    : !reservation.isConfirmed() ? Verdict.CANCELLED
                    : !reservation.getEnd().isAfter(bookings.now()) ? Verdict.EXPIRED : Verdict.VALID;
            model.addAttribute("verdict", verdict);
            model.addAttribute("r", reservation);
            model.addAttribute("today", reservation != null && reservation.getDate().equals(bookings.today()));
        }
        return "admin/verify";
    }

    @GetMapping("/customers")
    String customers(Model model) {
        Map<Integer, Long> counts = bookings.all().stream().filter(Reservation::isConfirmed)
                .collect(Collectors.groupingBy(r -> r.getReservationCustomer().getId(), Collectors.counting()));
        model.addAttribute("customers", accounts.all());
        model.addAttribute("counts",
                accounts.all().stream().collect(Collectors.toMap(c -> c.getId(),
                        (Function<com.sportsfacility.domain.Customer, Long>) c -> counts.getOrDefault(c.getId(), 0L))));
        return "admin/customers";
    }
}
