package com.sportsfacility.web;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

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
import org.springframework.web.server.ResponseStatusException;

import com.sportsfacility.domain.Reservation;
import com.sportsfacility.security.AppUser;
import com.sportsfacility.service.BookingException;
import com.sportsfacility.service.BookingService;
import com.sportsfacility.service.CalendarService;
import com.sportsfacility.service.InvoiceService;
import com.sportsfacility.service.QrCodes;

/** A reservation that the signed-in customer may not see is reported as not found. */
@Controller
public class TicketController {
    private static final String ID = "/tickets/{id:\\d{1,9}}";

    private final BookingService bookings;
    private final InvoiceService invoices;
    private final CalendarService calendar;
    private final VerificationLinks links;

    public TicketController(BookingService bookings, InvoiceService invoices, CalendarService calendar,
            VerificationLinks links) {
        this.bookings = bookings;
        this.invoices = invoices;
        this.calendar = calendar;
        this.links = links;
    }

    @GetMapping("/tickets")
    String list(@AuthenticationPrincipal AppUser user, Model model) {
        List<Reservation> mine = bookings.forCustomer(user.getId());
        var now = bookings.now();
        model.addAttribute("upcoming",
                mine.stream().filter(r -> r.isConfirmed() && r.getEnd().isAfter(now)).toList());
        model.addAttribute("history",
                mine.stream().filter(r -> !r.isConfirmed() || !r.getEnd().isAfter(now)).toList().reversed());
        return "tickets";
    }

    @GetMapping(ID)
    String show(@PathVariable int id, @AuthenticationPrincipal AppUser user, Model model) {
        Reservation reservation = find(id, user);
        model.addAttribute("r", reservation);
        model.addAttribute("token", links.token(reservation));
        model.addAttribute("canCancel", bookings.canCancel(reservation, user.isAdmin()));
        model.addAttribute("own", reservation.getReservationCustomer().getId() == user.getId());
        return "ticket";
    }

    @GetMapping(value = ID + "/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    ResponseEntity<byte[]> qr(@PathVariable int id, @AuthenticationPrincipal AppUser user) {
        return ResponseEntity.ok(QrCodes.png(links.url(find(id, user)), 480));
    }

    @GetMapping(ID + "/invoice.pdf")
    ResponseEntity<byte[]> invoice(@PathVariable int id, @AuthenticationPrincipal AppUser user, Locale locale) {
        Reservation reservation = find(id, user);
        return download("invoice-" + id + ".pdf", MediaType.APPLICATION_PDF,
                invoices.pdf(reservation, locale, links.url(reservation)));
    }

    @GetMapping(ID + "/calendar.ics")
    ResponseEntity<byte[]> calendar(@PathVariable int id, @AuthenticationPrincipal AppUser user, Locale locale) {
        Reservation reservation = find(id, user);
        return download("booking-" + id + ".ics", MediaType.parseMediaType("text/calendar;charset=UTF-8"),
                calendar.ics(reservation, locale).getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping(ID + "/cancel")
    String cancel(@PathVariable int id, @AuthenticationPrincipal AppUser user, Model model,
            HttpServletResponse response) {
        try {
            bookings.cancel(id, user.getId());
            return "redirect:/tickets/" + id + "?cancelled";
        } catch (BookingException e) {
            if (e.error().status() == 404) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND);
            }
            response.setStatus(e.error().status());
            model.addAttribute("error", e.error());
            return show(id, user, model);
        }
    }

    private Reservation find(int id, AppUser user) {
        return bookings.visibleTo(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private static ResponseEntity<byte[]> download(String name, MediaType type, byte[] body) {
        return ResponseEntity.ok().contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(body);
    }
}
