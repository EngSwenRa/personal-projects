package com.sportsfacility.web;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.sportsfacility.config.AppProperties;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.service.TicketSigner;

/** The address inside the QR code: the administrator's verification page with the signed token. */
@Component
public class VerificationLinks {
    private final TicketSigner signer;
    private final AppProperties properties;

    public VerificationLinks(TicketSigner signer, AppProperties properties) {
        this.signer = signer;
        this.properties = properties;
    }

    String token(Reservation reservation) {
        return signer.token(reservation);
    }

    String url(Reservation reservation) {
        String base = properties.baseUrl().isBlank()
                ? ServletUriComponentsBuilder.fromCurrentContextPath().toUriString()
                : properties.baseUrl().replaceAll("/+$", "");
        return base + "/admin/verify?token=" + token(reservation);
    }
}
