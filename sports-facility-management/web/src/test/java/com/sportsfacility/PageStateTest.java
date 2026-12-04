package com.sportsfacility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Reservation;

/** The pages keep a usable return address and the booking selection. */
class PageStateTest extends WebTestBase {

    /**
     * Returns the body of a performed request.
     *
     * @param actions the performed request
     * @return the response text
     * @throws Exception if the body cannot be read
     */
    private static String html(ResultActions actions) throws Exception {
        return actions.andReturn().getResponse().getContentAsString();
    }

    /**
     * Returns the address the language switch of a page would return to.
     *
     * @param html the page
     * @return the decoded {@code back} parameter
     */
    private static String back(String html) {
        Matcher m = Pattern.compile("href=\"/prefs\\?lang=[a-z]+&amp;back=([^\"&]*)\"").matcher(html);
        assertThat(m.find()).as("language switch").isTrue();
        return URLDecoder.decode(m.group(1), StandardCharsets.UTF_8);
    }

    /**
     * Follows the language switch and fetches the page it returns to, which must exist.
     *
     * @param html the page
     * @param visitor who is browsing
     * @return the address returned to
     * @throws Exception if a request fails
     */
    private String switchAndReturn(String html, RequestPostProcessor visitor) throws Exception {
        String back = back(html);
        mvc.perform(get("/prefs").param("lang", "en").param("back", back)).andExpect(redirectedUrl(back));
        mvc.perform(get(URI.create(back)).with(visitor)).andExpect(status().isOk());
        return back;
    }

    /**
     * Returns the addresses of the day links of a booking page.
     *
     * @param html the page
     * @return the unescaped addresses
     */
    private static List<String> dateLinks(String html) {
        return Pattern.compile("<a href=\"(/book/\\d+\\?[^\"]*date=[^\"]*)\"").matcher(html).results()
                .map(m -> m.group(1).replace("&amp;", "&")).toList();
    }

    /**
     * A refused cancellation leaves the switches pointing at the ticket.
     *
     * @throws Exception if a request fails
     */
    @Test
    void switchingAfterARefusedCancellationReturnsToTheTicket() throws Exception {
        Customer c = newCustomer();
        Reservation r = bookings.book(c.getId(), Fixture.request(1, TOMORROW, 9, 1));
        CLOCK.set("2026-12-05T08:00:00");
        String page = html(mvc.perform(post("/tickets/" + r.getReservationId() + "/cancel").with(as(c)).with(csrf()))
                .andExpect(status().is4xxClientError()));
        assertThat(switchAndReturn(page, as(c))).isEqualTo("/tickets/" + r.getReservationId());
    }

    /**
     * A redrawn booking page is returned to with its selection.
     *
     * @throws Exception if a request fails
     */
    @Test
    void switchingAfterARefusedOrPreviewedBookingKeepsTheSelection() throws Exception {
        Customer c = newCustomer();
        bookings.book(newCustomer().getId(), Fixture.request(3, TOMORROW, 15, 1));
        String refused = html(mvc.perform(post("/book/3").with(as(c)).with(csrf()).param("date", TOMORROW.toString())
                .param("start", "15").param("hours", "2").param("eq_racket", "2").param("action", "confirm"))
                .andExpect(status().isConflict()));
        assertThat(switchAndReturn(refused, as(c))).startsWith("/book/3?date=" + TOMORROW)
                .contains("hours=2", "eq_racket=2");
        String preview = html(mvc.perform(post("/book/3").with(as(c)).with(csrf()).param("date", TOMORROW.toString())
                .param("start", "17").param("hours", "3").param("action", "preview")).andExpect(status().isOk()));
        assertThat(switchAndReturn(preview, as(c))).contains("date=" + TOMORROW, "start=17", "hours=3");
    }

    /**
     * A refused registration is returned to the registration form.
     *
     * @throws Exception if a request fails
     */
    @Test
    void switchingAfterARefusedRegistrationReturnsToTheForm() throws Exception {
        String page = html(mvc.perform(post("/register").with(csrf()).param("name", "").param("email", "x")
                .param("password", "short")).andExpect(status().isOk()));
        assertThat(switchAndReturn(page, request -> request)).isEqualTo("/register");
    }

    /**
     * Changing the day keeps start time, duration and equipment.
     *
     * @throws Exception if a request fails
     */
    @Test
    void dateLinksCarryTheSelection() throws Exception {
        Customer c = newCustomer();
        String page = html(mvc.perform(get("/book/3").with(as(c)).param("date", TOMORROW.toString())
                .param("start", "17").param("hours", "3").param("eq_racket", "2").param("eq_padel-balls", "1")));
        assertThat(dateLinks(page)).hasSize(31)
                .allSatisfy(link -> assertThat(link).contains("start=17", "hours=3", "eq_racket=2",
                        "eq_padel-balls=1"));
        String next = html(mvc.perform(get(URI.create(dateLinks(page).get(2))).with(as(c))).andExpect(status().isOk()));
        assertThat(next).containsPattern("value=\"17\"[^>]*checked").containsPattern("value=\"3\"[^>]*checked")
                .containsPattern("<option value=\"2\" selected");
    }

    /**
     * Unusable query values are corrected or dropped before they reach the links.
     *
     * @throws Exception if a request fails
     */
    @Test
    void dateLinksCarryOnlyValidatedValues() throws Exception {
        Customer c = newCustomer();
        String page = html(mvc.perform(get("/book/3").with(as(c)).param("date", "<x>").param("start", "99")
                .param("hours", "-7").param("eq_racket", "999").param("eq_padel-balls", "junk")
                .param("eq_ball", "2").param("eq_\"><script>", "1").param("extra", "1"))
                .andExpect(status().isOk()));
        assertThat(dateLinks(page)).hasSize(31).allSatisfy(link -> assertThat(link)
                .contains("hours=1", "eq_racket=4", "eq_padel-balls=0")
                .doesNotContain("start=99", "eq_ball=", "script", "extra"));
    }
}
