package com.sportsfacility;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.ByteArrayInputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.client.j2se.BufferedImageLuminanceSource;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.sportsfacility.domain.Customer;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.service.TicketSigner;
import com.sportsfacility.store.DataStore;
import com.sportsfacility.web.AdminController.Verdict;

class TicketTest extends WebTestBase {
    @Autowired
    DataStore store;

    @Test
    void tokensAreSignedAndTamperingFails() {
        Customer c = newCustomer();
        Reservation a = bookings.book(c.getId(), Fixture.request(1, TOMORROW, 8, 1));
        Reservation b = bookings.book(c.getId(), Fixture.request(1, TOMORROW, 9, 1));
        String token = signer.token(a);
        assertThat(signer.verify(token)).map(Reservation::getReservationId).contains(a.getReservationId());
        String swapped = token.replace("T1." + a.getReservationId() + ".", "T1." + b.getReservationId() + ".");
        char last = token.charAt(token.length() - 5);
        String changed = token.substring(0, token.length() - 5) + (last == 'A' ? 'B' : 'A')
                + token.substring(token.length() - 4);
        for (String bad : new String[] {swapped, changed, "T1.1.x", "", null, "garbage"}) {
            assertThat(signer.verify(bad)).isEmpty();
        }
        assertThat(new TicketSigner("another-secret-another-secret-another", store).verify(token)).isEmpty();
    }

    @Test
    void verificationPageReportsTheState() throws Exception {
        Customer c = newCustomer();
        Reservation r = bookings.book(c.getId(), Fixture.request(2, TOMORROW, 8, 1));
        String token = signer.token(r);
        verdict(token, Verdict.VALID);
        verdict("http://localhost/admin/verify?token=" + token, Verdict.VALID);
        verdict(token + "x", Verdict.INVALID);
        CLOCK.set("2026-12-05T09:00:00");
        verdict(token, Verdict.EXPIRED);
        CLOCK.set("2026-12-04T12:00:00");
        bookings.cancel(r.getReservationId(), c.getId());
        verdict(token, Verdict.CANCELLED);
    }

    private void verdict(String token, Verdict expected) throws Exception {
        mvc.perform(get("/admin/verify").param("token", token).with(as(admin()))).andExpect(status().isOk())
                .andExpect(model().attribute("verdict", expected));
    }

    @Test
    void qrCodeHoldsTheVerificationAddress() throws Exception {
        Customer c = newCustomer();
        Reservation r = bookings.book(c.getId(), Fixture.request(3, TOMORROW, 8, 1));
        byte[] png = mvc.perform(get("/tickets/" + r.getReservationId() + "/qr.png").with(as(c))).andReturn()
                .getResponse().getContentAsByteArray();
        var image = ImageIO.read(new ByteArrayInputStream(png));
        String text = new QRCodeReader()
                .decode(new BinaryBitmap(new HybridBinarizer(new BufferedImageLuminanceSource(image)))).getText();
        assertThat(text).isEqualTo("http://localhost/admin/verify?token=" + signer.token(r));
    }

    @Test
    void calendarFileUsesUtcTimes() throws Exception {
        Customer c = newCustomer();
        Reservation r = bookings.book(c.getId(), Fixture.request(2, TOMORROW, 22, 2));
        String ics = mvc.perform(get("/tickets/" + r.getReservationId() + "/calendar.ics").with(as(c))).andReturn()
                .getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(ics).startsWith("BEGIN:VCALENDAR\r\n").contains("DTSTART:20261205T190000Z\r\n",
                "DTEND:20261205T210000Z\r\n", "STATUS:CONFIRMED").endsWith("END:VCALENDAR\r\n");
        assertThat(ics.split("\r\n")).allMatch(line -> line.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 75);
    }
}
