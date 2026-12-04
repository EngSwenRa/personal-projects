package com.sportsfacility.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.util.UriComponentsBuilder;

import com.sportsfacility.domain.Pitch;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.security.AppUser;
import com.sportsfacility.service.BookingError;
import com.sportsfacility.service.BookingException;
import com.sportsfacility.service.BookingRequest;
import com.sportsfacility.service.BookingService;
import com.sportsfacility.service.Labels;
import com.sportsfacility.service.Quote;
import com.sportsfacility.service.Slot;
import com.sportsfacility.store.DataStore;

/** The booking pages: choosing a pitch, a time and equipment, quoting and confirming. */
@Controller
public class BookController {
    private static final String EQUIPMENT_PREFIX = "eq_";

    private final BookingService bookings;
    private final DataStore store;
    private final Labels labels;

    /**
     * Creates the controller.
     *
     * @param bookings the booking service
     * @param store the data store
     * @param labels translated texts
     */
    public BookController(BookingService bookings, DataStore store, Labels labels) {
        this.bookings = bookings;
        this.store = store;
        this.labels = labels;
    }

    /**
     * {@code GET /book}: lists the pitches.
     *
     * @param model the page model
     * @return the pitch list view
     */
    @GetMapping("/book")
    String pitches(Model model) {
        model.addAttribute("pitches", store.catalog().pitches());
        return "pitches";
    }

    /**
     * {@code GET /book/{pitchId}}: shows the time and equipment form for a pitch.
     *
     * @param pitchId facility ID
     * @param params query parameters holding the current selection
     * @param model the page model
     * @return the booking view
     * @throws ResponseStatusException with 404 for an unknown pitch
     */
    @GetMapping("/book/{pitchId:\\d{1,6}}")
    String choose(@PathVariable int pitchId, @RequestParam Map<String, String> params, Model model) {
        page(pitch(pitchId), params, model, null);
        return "book";
    }

    /**
     * {@code POST /book/{pitchId}}: confirms a booking, or only redraws the page when {@code action} is {@code
     * preview}. A redrawn page returns to the same selection after a language or theme switch.
     *
     * @param pitchId facility ID
     * @param params the form fields
     * @param user the signed-in user
     * @param model the page model
     * @param response used to set the status when booking is refused
     * @return a redirect to the new ticket, or the booking view
     * @throws ResponseStatusException with 404 for an unknown pitch
     */
    @PostMapping("/book/{pitchId:\\d{1,6}}")
    String book(@PathVariable int pitchId, @RequestParam Map<String, String> params,
            @AuthenticationPrincipal AppUser user, Model model, HttpServletResponse response) {
        Pitch pitch = pitch(pitchId);
        if ("preview".equals(params.get("action"))) {
            model.addAttribute("back", page(pitch, params, model, null));
            return "book";
        }
        try {
            Reservation reservation = bookings.book(user.getId(), request(pitchId, params));
            return "redirect:/tickets/" + reservation.getReservationId() + "?booked";
        } catch (BookingException e) {
            response.setStatus(e.error().status());
            model.addAttribute("back", page(pitch, params, model, e.error()));
            return "book";
        }
    }

    /**
     * JSON answer of the quote request.
     *
     * @param total formatted total, {@code null} if the selection cannot be priced
     * @param error translated warning or error, {@code null} if none
     */
    public record QuoteAnswer(String total, String error) {
    }

    /**
     * {@code GET /book/{pitchId}/quote}: prices the current selection and warns if it could not be booked.
     *
     * @param pitchId facility ID
     * @param params the selection
     * @param locale language of the answer
     * @return the total and an optional warning
     * @throws ResponseStatusException with 404 for an unknown pitch
     */
    @GetMapping("/book/{pitchId:\\d{1,6}}/quote")
    @ResponseBody
    QuoteAnswer quote(@PathVariable int pitchId, @RequestParam Map<String, String> params, Locale locale) {
        Pitch pitch = pitch(pitchId);
        BookingRequest request = request(pitchId, params);
        try {
            Quote quote = bookings.price(pitch, clampHours(request.hours()), request.equipment());
            String warning = null;
            // A total is returned even when the chosen time is not bookable; the problem is reported next to it.
            if (request.startHour() > 0) {
                try {
                    bookings.quote(request);
                    // Overlap preview: any chosen hour that is not free. The binding check happens when booking.
                    boolean busy = bookings.slots(pitchId, request.date()).stream()
                            .anyMatch(s -> s.hour() >= request.startHour()
                                    && s.hour() < request.startHour() + request.hours() && !s.free());
                    if (busy) {
                        warning = labels.text(locale, BookingError.SLOT_TAKEN.messageKey());
                    }
                } catch (BookingException e) {
                    warning = labels.text(locale, e.error().messageKey());
                }
            }
            return new QuoteAnswer(labels.money(locale, quote.total()), warning);
        } catch (BookingException e) {
            return new QuoteAnswer(null, labels.text(locale, e.error().messageKey()));
        }
    }

    /**
     * Finds a pitch or answers not found.
     *
     * @param id facility ID
     * @return the pitch
     * @throws ResponseStatusException with 404 for an unknown pitch
     */
    private Pitch pitch(int id) {
        return store.catalog().pitch(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    /**
     * Limits a duration to the allowed range.
     *
     * @param hours the requested hours
     * @return a value from 1 to the maximum duration
     */
    private static int clampHours(int hours) {
        return Math.max(1, Math.min(BookingService.MAX_HOURS, hours));
    }

    /**
     * Reads the form leniently; anything unreadable becomes a value that the booking rules reject. Equipment fields
     * are the parameters prefixed {@code eq_}.
     *
     * @param pitchId facility ID
     * @param params the parameters
     * @return the request
     */
    private BookingRequest request(int pitchId, Map<String, String> params) {
        Map<String, Integer> equipment = new LinkedHashMap<>();
        params.forEach((name, value) -> {
            if (name.startsWith(EQUIPMENT_PREFIX)) {
                equipment.put(name.substring(EQUIPMENT_PREFIX.length()), number(value, value.isBlank() ? 0 : -1));
            }
        });
        return new BookingRequest(pitchId, date(params.get("date")), number(params.get("start"), -1),
                number(params.get("hours"), -1), equipment);
    }

    /**
     * Parses an integer.
     *
     * @param text the text, may be {@code null}
     * @param fallback value used if the text is missing or not a number
     * @return the number
     */
    private static int number(String text, int fallback) {
        try {
            return text == null ? fallback : Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * Parses an ISO date.
     *
     * @param text the text, may be {@code null}
     * @return the date, or {@code null} if missing or invalid
     */
    private static LocalDate date(String text) {
        try {
            return text == null ? null : LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /**
     * An equipment choice on the booking page.
     *
     * @param code equipment code
     * @param rate hourly rate
     * @param quantity selected quantity
     */
    public record Option(String code, java.math.BigDecimal rate, int quantity) {
    }

    /**
     * A day of the date strip on the booking page.
     *
     * @param date the day
     * @param url address of the booking page for that day with the current selection
     */
    public record Day(LocalDate date, String url) {
    }

    /**
     * Builds the address of the booking page for a selection. Only values that were already validated are passed in.
     *
     * @param pitchId facility ID
     * @param date the day
     * @param start start hour, left out if negative
     * @param hours duration
     * @param options equipment choices
     * @return the encoded path and query, without the context path
     */
    private static String address(int pitchId, LocalDate date, int start, int hours, List<Option> options) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromPath("/book/{pitchId}").queryParam("date", date);
        if (start >= 0) {
            builder.queryParam("start", start);
        }
        builder.queryParam("hours", hours);
        options.forEach(o -> builder.queryParam(EQUIPMENT_PREFIX + o.code(), o.quantity()));
        return builder.buildAndExpand(pitchId).encode().toUriString();
    }

    /**
     * Fills the model of the booking page, replacing invalid selections with usable ones.
     *
     * @param pitch the pitch
     * @param params the current selection
     * @param model the page model
     * @param error error to show, or {@code null}
     * @return the address that shows the page with the same selection
     */
    private String page(Pitch pitch, Map<String, String> params, Model model, BookingError error) {
        LocalDate today = bookings.today();
        BookingRequest request = request(pitch.getFacilityID(), params);
        LocalDate date = request.date();
        // An invalid date falls back to today, or to tomorrow when no date was asked for and today has no free
        // hour.
        if (date == null || date.isBefore(today) || date.isAfter(today.plusDays(BookingService.DAYS_AHEAD))) {
            date = today;
            if (bookings.slots(pitch.getFacilityID(), today).stream().noneMatch(Slot::free)
                    && params.get("date") == null) {
                date = today.plusDays(1);
            }
        }
        List<Slot> slots = bookings.slots(pitch.getFacilityID(), date);
        int wanted = request.startHour();
        // Keep the requested hour if still free, else take the first free hour, else -1.
        int start = slots.stream().filter(s -> s.free() && s.hour() == wanted).map(Slot::hour).findFirst()
                .orElseGet(() -> slots.stream().filter(Slot::free).map(Slot::hour).findFirst().orElse(-1));
        int hours = params.containsKey("hours") ? clampHours(request.hours()) : 1;
        List<Option> options = store.catalog().equipmentFor(pitch.getSport()).stream()
                .map(o -> new Option(o.code(), o.hourlyRate(), Math.max(0,
                        Math.min(BookingService.MAX_QUANTITY, request.equipment().getOrDefault(o.code(), 0)))))
                .toList();
        Map<String, Integer> selected = new LinkedHashMap<>();
        options.forEach(o -> selected.put(o.code(), o.quantity()));
        model.addAttribute("pitch", pitch);
        model.addAttribute("today", today);
        model.addAttribute("days", today.datesUntil(today.plusDays(BookingService.DAYS_AHEAD + 1))
                .map(d -> new Day(d, address(pitch.getFacilityID(), d, start, hours, options)))
                .toList());
        model.addAttribute("date", date);
        model.addAttribute("slots", slots);
        model.addAttribute("start", start);
        model.addAttribute("hours", hours);
        model.addAttribute("options", options);
        model.addAttribute("total", bookings.price(pitch, hours, selected).total());
        model.addAttribute("error", error);
        return address(pitch.getFacilityID(), date, start, hours, options);
    }
}
