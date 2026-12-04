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

/** Issues and checks tickets: T1.reservationId.HMAC-SHA256. */
public class TicketSigner {
    private static final Pattern TOKEN = Pattern.compile("T1\\.(\\d{1,9})\\.([A-Za-z0-9_-]{43})");

    private final SecretKeySpec key;
    private final DataStore store;

    public TicketSigner(String secret, DataStore store) {
        this.key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.store = store;
    }

    public String token(Reservation reservation) {
        return "T1." + reservation.getReservationId() + "." + signature(reservation);
    }

    /** The reservation named by a token whose signature is correct. The caller still checks its status. */
    public Optional<Reservation> verify(String token) {
        if (token == null) {
            return Optional.empty();
        }
        Matcher matcher = TOKEN.matcher(token.trim());
        if (!matcher.matches()) {
            return Optional.empty();
        }
        int id = Integer.parseInt(matcher.group(1));
        return store.read(v -> v.reservation(id)).filter(r -> MessageDigest.isEqual(
                signature(r).getBytes(StandardCharsets.US_ASCII),
                matcher.group(2).getBytes(StandardCharsets.US_ASCII)));
    }

    private String signature(Reservation r) {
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
