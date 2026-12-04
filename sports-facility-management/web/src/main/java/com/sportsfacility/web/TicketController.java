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

/**
 * Pages and downloads of reservations. A reservation that the signed-in customer may not see is reported as not
 * found.
 */
@Controller
public class TicketController {
    private static final String ID = "/tickets/{id:\\d{1,9}}";

    private final BookingService bookings;
    private final InvoiceService invoices;
    private final CalendarService calendar;
    private final VerificationLinks links;

    /**
     * Creates the controller.
     *
     * @param bookings the booking service
     * @param invoices the invoice service
     * @param calendar the calendar service
     * @param links the verification link builder
     */
    public TicketController(BookingService bookings, InvoiceService invoices, CalendarService calendar,
            VerificationLinks links) {
        this.bookings = bookings;
        this.invoices = invoices;
        this.calendar = calendar;
        this.links = links;
    }

    /**
     * {@code GET /tickets}: lists the user's upcoming reservations and history.
     *
     * @param user the signed-in user
     * @param model the page model
     * @return the list view
     */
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

    /**
     * {@code GET /tickets/{id}}: shows one ticket.
     *
     * @param id reservation ID
     * @param user the signed-in user
     * @param model the page model
     * @return the ticket view
     * @throws ResponseStatusException with 404 if the reservation is not visible to the user
     */
    @GetMapping(ID)
    String show(@PathVariable int id, @AuthenticationPrincipal AppUser user, Model model) {
        Reservation reservation = find(id, user);
        model.addAttribute("r", reservation);
        model.addAttribute("token", links.token(reservation));
        model.addAttribute("canCancel", bookings.canCancel(reservation, user.isAdmin()));
        model.addAttribute("own", reservation.getReservationCustomer().getId() == user.getId());
        return "ticket";
    }

    /**
     * {@code GET /tickets/{id}/qr.png}: returns the verification QR code.
     *
     * @param id reservation ID
     * @param user the signed-in user
     * @return the PNG picture
     * @throws ResponseStatusException with 404 if the reservation is not visible to the user
     */
    @GetMapping(value = ID + "/qr.png", produces = MediaType.IMAGE_PNG_VALUE)
    ResponseEntity<byte[]> qr(@PathVariable int id, @AuthenticationPrincipal AppUser user) {
        return ResponseEntity.ok(QrCodes.png(links.url(find(id, user)), 480));
    }

    /**
     * {@code GET /tickets/{id}/invoice.pdf}: downloads the invoice.
     *
     * @param id reservation ID
     * @param user the signed-in user
     * @param locale language of the invoice
     * @return the PDF attachment
     * @throws ResponseStatusException with 404 if the reservation is not visible to the user
     */
    @GetMapping(ID + "/invoice.pdf")
    ResponseEntity<byte[]> invoice(@PathVariable int id, @AuthenticationPrincipal AppUser user, Locale locale) {
        Reservation reservation = find(id, user);
        return download("invoice-" + id + ".pdf", MediaType.APPLICATION_PDF,
                invoices.pdf(reservation, locale, links.url(reservation)));
    }

    /**
     * {@code GET /tickets/{id}/calendar.ics}: downloads the calendar file.
     *
     * @param id reservation ID
     * @param user the signed-in user
     * @param locale language of the event
     * @return the calendar attachment
     * @throws ResponseStatusException with 404 if the reservation is not visible to the user
     */
    @GetMapping(ID + "/calendar.ics")
    ResponseEntity<byte[]> calendar(@PathVariable int id, @AuthenticationPrincipal AppUser user, Locale locale) {
        Reservation reservation = find(id, user);
        return download("booking-" + id + ".ics", MediaType.parseMediaType("text/calendar;charset=UTF-8"),
                calendar.ics(reservation, locale).getBytes(StandardCharsets.UTF_8));
    }

    /**
     * {@code POST /tickets/{id}/cancel}: cancels a reservation.
     *
     * @param id reservation ID
     * @param user the signed-in user
     * @param model the page model
     * @param response used to set the status when cancelling is refused
     * @return a redirect to the ticket, or the ticket view with an error
     * @throws ResponseStatusException with 404 if the reservation is not visible to the user
     */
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
            // The address of this request accepts POST only, so the page switches return to the ticket.
            model.addAttribute("back", "/tickets/" + id);
            return show(id, user, model);
        }
    }

    /**
     * Returns a reservation the user may see.
     *
     * @param id reservation ID
     * @param user the signed-in user
     * @return the reservation
     * @throws ResponseStatusException with 404 otherwise
     */
    private Reservation find(int id, AppUser user) {
        return bookings.visibleTo(id, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * Builds an attachment response.
     *
     * @param name file name
     * @param type content type
     * @param body content
     * @return the response
     */
    private static ResponseEntity<byte[]> download(String name, MediaType type, byte[] body) {
        return ResponseEntity.ok().contentType(type)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name).build().toString())
                .body(body);
    }
}
