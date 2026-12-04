package com.sportsfacility.web;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.sportsfacility.config.AppProperties;
import com.sportsfacility.domain.Reservation;
import com.sportsfacility.service.TicketSigner;

/** Builds the address inside the QR code: the administrator's verification page with the signed token. */
@Component
public class VerificationLinks {
    private final TicketSigner signer;
    private final AppProperties properties;

    /**
     * Creates the component.
     *
     * @param signer the ticket signer
     * @param properties the application properties
     */
    public VerificationLinks(TicketSigner signer, AppProperties properties) {
        this.signer = signer;
        this.properties = properties;
    }

    /**
     * Returns the signed token of a reservation.
     *
     * @param reservation the reservation
     * @return the token
     */
    String token(Reservation reservation) {
        return signer.token(reservation);
    }

    /**
     * Returns the verification address. The configured base address is preferred; otherwise it is derived from the
     * current request.
     *
     * @param reservation the reservation
     * @return the address
     */
    String url(Reservation reservation) {
        String base = properties.baseUrl().isBlank()
                ? ServletUriComponentsBuilder.fromCurrentContextPath().toUriString()
                : properties.baseUrl().replaceAll("/+$", "");
        return base + "/admin/verify?token=" + token(reservation);
    }
}
