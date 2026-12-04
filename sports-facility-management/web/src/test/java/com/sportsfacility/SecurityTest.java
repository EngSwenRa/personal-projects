package com.sportsfacility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import jakarta.servlet.http.Cookie;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.DuplicateCustomerException;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.domain.Role;

class SecurityTest extends WebTestBase {

    private ResultActions login(String email, String password) throws Exception {
        return mvc.perform(post("/login").with(csrf()).param("email", email).param("password", password));
    }

    @Test
    void anonymousVisitorsAreSentToLogin() throws Exception {
        for (String url : List.of("/book", "/tickets", "/tickets/1001", "/admin", "/admin/reports.csv")) {
            mvc.perform(get(url)).andExpect(status().isFound()).andExpect(redirectedUrlPattern("**/login"));
        }
        for (String url : List.of("/login", "/register", "/actuator/health", "/offline.html", "/sw.js",
                "/manifest.webmanifest", "/css/app.css", "/icons/apple-touch-icon.png")) {
            mvc.perform(get(url)).andExpect(status().isOk());
        }
        mvc.perform(get("/actuator/env")).andExpect(status().isFound());
    }

    @Test
    void otherPeoplesTicketsDoNotExist() throws Exception {
        Customer owner = newCustomer();
        Customer other = newCustomer();
        Reservation r = bookings.book(owner.getId(), Fixture.request(1, TOMORROW, 9, 1));
        String base = "/tickets/" + r.getReservationId();
        for (String url : List.of(base, base + "/qr.png", base + "/invoice.pdf", base + "/calendar.ics")) {
            mvc.perform(get(url).with(as(other))).andExpect(status().isNotFound());
            mvc.perform(get(url).with(as(owner))).andExpect(status().isOk());
            mvc.perform(get(url).with(as(admin()))).andExpect(status().isOk());
        }
        mvc.perform(post(base + "/cancel").with(as(other)).with(csrf())).andExpect(status().isNotFound());
        assertThat(bookings.visibleTo(r.getReservationId(), owner.getId()).orElseThrow().isConfirmed()).isTrue();
        mvc.perform(get("/tickets/999999").with(as(owner))).andExpect(status().isNotFound());
        mvc.perform(post(base + "/cancel").with(as(owner)).with(csrf()))
                .andExpect(redirectedUrl(base + "?cancelled"));
    }

    @Test
    void adminRoutesAreForbiddenForCustomers() throws Exception {
        Customer customer = newCustomer();
        for (String url : List.of("/admin", "/admin/reservations", "/admin/reports", "/admin/reports.csv",
                "/admin/verify", "/admin/customers")) {
            mvc.perform(get(url).with(as(customer))).andExpect(status().isForbidden());
            mvc.perform(get(url).with(as(admin()))).andExpect(status().isOk());
        }
        mvc.perform(post("/admin/reservations/1001/cancel").with(as(customer)).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void postsNeedACsrfToken() throws Exception {
        Customer customer = newCustomer();
        mvc.perform(post("/book/1").with(as(customer)).param("date", TOMORROW.toString()).param("start", "10")
                .param("hours", "1")).andExpect(status().isForbidden());
        mvc.perform(post("/book/1").with(as(customer)).with(csrf().useInvalidToken())).andExpect(status().isForbidden());
        mvc.perform(post("/tickets/1001/cancel").with(as(customer))).andExpect(status().isForbidden());
        mvc.perform(post("/logout").with(as(customer))).andExpect(status().isForbidden());
        mvc.perform(post("/login").servletPath("/login").param("email", "a@b.co").param("password", "x"))
                .andExpect(status().is3xxRedirection())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl("/login?expired"));
        mvc.perform(post("/register").servletPath("/register").param("name", "x")).andExpect(status().is3xxRedirection());
        assertThat(bookings.forCustomer(customer.getId())).isEmpty();
    }

    @Test
    void bookingThroughTheWebAndConflictIs409() throws Exception {
        Customer first = newCustomer();
        Customer second = newCustomer();
        mvc.perform(post("/book/3").with(as(first)).with(csrf()).param("date", TOMORROW.toString())
                .param("start", "15").param("hours", "2").param("eq_racket", "2").param("total", "1"))
                .andExpect(status().isFound()).andExpect(redirectedUrlPattern("/tickets/*?booked"));
        assertThat(bookings.forCustomer(first.getId()).get(0).calculateFee()).isEqualByComparingTo("280");
        mvc.perform(post("/book/3").with(as(second)).with(csrf()).param("date", TOMORROW.toString())
                .param("start", "16").param("hours", "1")).andExpect(status().isConflict());
        mvc.perform(post("/book/3").with(as(second)).with(csrf()).param("date", "junk").param("start", "x"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/book/99").with(as(second))).andExpect(status().isNotFound());
    }

    @Test
    void passwordsFollowThePolicy() throws Exception {
        for (String bad : List.of("short", "123456789", "x".repeat(73), "م".repeat(37))) {
            mvc.perform(post("/register").with(csrf()).param("name", "Sample").param("email", "policy@example.com")
                    .param("password", bad)).andExpect(status().isOk());
            assertThat(accounts.findByEmail("policy@example.com")).isEmpty();
        }
        mvc.perform(post("/register").with(csrf()).param("name", "Sample").param("email", " Policy@Example.com ")
                .param("password", "م".repeat(36))).andExpect(redirectedUrl("/login?registered"));
        Customer stored = accounts.findByEmail("policy@example.com").orElseThrow();
        assertThat(stored.getPasswordHash()).startsWith("$2a$12$");
        assertThat(stored.getRole()).isEqualTo(Role.CUSTOMER);
        login("policy@example.com", "م".repeat(36)).andExpect(authenticated());
        login("policy@example.com", "م".repeat(36) + "tail").andExpect(unauthenticated());
        mvc.perform(post("/register").with(csrf()).param("name", "Other").param("email", "policy@example.com")
                .param("password", "another-long-password").param("role", "ADMIN")).andExpect(status().isOk());
    }

    @Test
    void repeatedFailuresAreThrottled() throws Exception {
        Customer c = newCustomer();
        for (int i = 0; i < 5; i++) {
            login(c.getEmail(), "wrong-password").andExpect(redirectedUrl("/login?error"));
        }
        login(c.getEmail(), Fixture.PASSWORD).andExpect(redirectedUrl("/login?locked")).andExpect(unauthenticated());
        login(c.getEmail().toUpperCase(), Fixture.PASSWORD).andExpect(redirectedUrl("/login?locked"));
        mvc.perform(post(java.net.URI.create("/%6Cogin")).with(csrf()).param("email", c.getEmail())
                .param("password", Fixture.PASSWORD)).andExpect(redirectedUrl("/login?locked"))
                .andExpect(unauthenticated());
        CLOCK.set("2026-12-04T12:16:00");
        login(c.getEmail(), Fixture.PASSWORD).andExpect(authenticated());
    }

    /**
     * Every spelling that finds an account counts against the same sign-in limit.
     *
     * @throws Exception if a request or the registration fails
     */
    @Test
    void otherSpellingsOfAnAddressShareItsLimit() throws Exception {
        accounts.register("Sample", "kim.sully@example.com", Fixture.PASSWORD);
        for (int i = 0; i < 5; i++) {
            login("kim.sully@example.com", "wrong-password").andExpect(redirectedUrl("/login?error"));
        }
        // U+0131 (dotless i) and U+017F (long s) name the same account.
        for (String spelling : List.of("k\u0131m.sully@example.com", "kim.\u017Fully@example.com",
                " K\u0131M.\u017FULLY@EXAMPLE.COM ")) {
            assertThat(accounts.findByEmail(spelling)).as(spelling).isPresent();
            login(spelling, Fixture.PASSWORD).andExpect(redirectedUrl("/login?locked")).andExpect(unauthenticated());
        }
        assertThatThrownBy(() -> accounts.register("Other", "k\u0131m.sully@example.com", Fixture.PASSWORD))
                .isInstanceOf(DuplicateCustomerException.class);
        CLOCK.set("2026-12-04T12:16:00");
        login("k\u0131m.sully@example.com", Fixture.PASSWORD).andExpect(authenticated());
    }

    @Test
    void configuredAdministratorCanSignIn() throws Exception {
        login("boss@example.com", "a-long-admin-password").andExpect(authenticated().withRoles("ADMIN"));
    }

    @Test
    void noDemoAccountsOrBannerOutsideDemoMode() throws Exception {
        assertThat(accounts.findByEmail("admin@demo.example")).isEmpty();
        assertThat(accounts.all()).filteredOn(c -> c.getRole() == Role.ADMIN).extracting(Customer::getEmail)
                .containsExactly("boss@example.com");
        mvc.perform(get("/login")).andExpect(content().string(org.hamcrest.Matchers.not(
                org.hamcrest.Matchers.containsString("demo.example"))));
    }

    @Test
    void securityHeadersAndNoInlineCode() throws Exception {
        Customer c = newCustomer();
        Reservation r = bookings.book(c.getId(), Fixture.request(2, TOMORROW, 20, 1));
        for (String url : List.of("/book", "/book/2", "/tickets", "/tickets/" + r.getReservationId(), "/admin",
                "/admin/reservations?show=all", "/admin/reports", "/admin/customers",
                "/admin/verify?token=" + signer.token(r))) {
            String html = mvc.perform(get(url).with(as(admin())))
                    .andExpect(header().string("Content-Security-Policy",
                            org.hamcrest.Matchers.containsString("script-src 'self'; style-src 'self'")))
                    .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.containsString("no-store")))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertThat(html).as(url).doesNotContain("style=").doesNotContain("<style").doesNotContain("??")
                    .doesNotContainPattern("<script(?![^>]*\\ssrc=)").doesNotContainPattern("\\son[a-z]+=\"");
        }
    }

    @Test
    void customerNamesAreEscaped() throws Exception {
        mvc.perform(post("/register").with(csrf()).param("name", "<script>alert(1)</script>")
                .param("email", "xss@example.com").param("password", "another-long-password"))
                .andExpect(status().isFound());
        String html = mvc.perform(get("/admin/customers").with(as(admin()))).andReturn().getResponse()
                .getContentAsString();
        assertThat(html).contains("&lt;script&gt;").doesNotContain("<script>alert");
    }

    @Test
    void preferencesAreStoredAndRedirectsStayLocal() throws Exception {
        var response = mvc.perform(get("/prefs?lang=en&theme=dark&back=/login"))
                .andExpect(redirectedUrl("/login")).andReturn().getResponse();
        assertThat(response.getHeaders("Set-Cookie")).anyMatch(s -> s.startsWith("lang=en"))
                .anyMatch(s -> s.startsWith("theme=dark"));
        for (String evil : List.of("//evil.example", "https://evil.example", "/\\evil.example", "javascript:alert(1)")) {
            mvc.perform(get("/prefs").param("back", evil)).andExpect(redirectedUrl("/"));
        }
        mvc.perform(get("/login")).andExpect(content().string(org.hamcrest.Matchers.containsString("dir=\"rtl\"")));
        String english = mvc.perform(get("/login").cookie(new Cookie("lang", "en"), new Cookie("theme", "dark")))
                .andReturn().getResponse().getContentAsString();
        assertThat(english).contains("lang=\"en\"", "dir=\"ltr\"", "data-theme=\"dark\"", "Sign in");
    }
}
