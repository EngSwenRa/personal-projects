package com.sportsfacility.service;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import com.sportsfacility.domain.Reservation;
import com.sportsfacility.store.DataStore;

/** Issues and checks tickets of the form {@code T1.reservationId.signature}, where the signature is an HMAC-SHA256. */
public class TicketSigner {
    private static final Pattern TOKEN = Pattern.compile("T1\\.(\\d{1,9})\\.([A-Za-z0-9_-]{43})");

    private final SecretKeySpec key;
    private final DataStore store;

    /**
     * Creates a signer.
     *
     * @param secret the signing secret, used as UTF-8 bytes
     * @param store the data store used to look reservations up
     */
    public TicketSigner(String secret, DataStore store) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.store = store;
    }

    /**
     * Issues the ticket token of a reservation. The same reservation always gets the same token.
     *
     * @param reservation the reservation
     * @return the token
     */
    public String token(Reservation reservation) {
        return "T1." + reservation.getReservationId() + "." + signature(reservation);
    }

    /**
     * Returns the reservation named by a token whose signature is correct. The caller still checks its status and
     * time.
     *
     * @param token the token, may be {@code null}; surrounding white space is ignored
     * @return the reservation, or empty if the token is malformed, unknown or wrongly signed
     */
    public Optional<Reservation> verify(String token) {
        if (token == null) {
            return Optional.empty();
        }
        Matcher matcher = TOKEN.matcher(token.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        int id = Integer.parseInt(matcher.group(1));
        // MessageDigest.isEqual compares in constant time, so the timing does not reveal how much of a forgery
        // matched.
        return store.read(v -> v.reservation(id)).filter(r -> MessageDigest.isEqual(
                signature(r).getBytes(StandardCharsets.US_ASCII),
                matcher.group(2).getBytes(StandardCharsets.US_ASCII)));
    }

    /**
     * Computes the URL-safe Base64 HMAC, without padding, of a reservation.
     *
     * @param r the reservation
     * @return the 43-character signature
     * @throws IllegalStateException if HMAC-SHA256 is unavailable
     */
    private String signature(Reservation r) {
        // Signed fields: version, reservation ID, customer ID and creation time in milliseconds. The status is not
        // signed.
        String payload = String.join("|", "T1", Integer.toString(r.getReservationId()),
                Integer.toString(r.getReservationCustomer().getId()),
                Long.toString(r.getCreatedAt().toEpochMilli()));
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(key);
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }
}
