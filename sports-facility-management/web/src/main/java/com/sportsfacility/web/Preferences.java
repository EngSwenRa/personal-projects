package com.sportsfacility.web;

import java.time.Duration;
import java.util.Locale;
import java.util.Set;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.util.WebUtils;

/** Language and theme, remembered in cookies. Unknown values fall back to a default. */
public final class Preferences {
    static final String LANGUAGE = "lang";
    static final String THEME = "theme";
    static final Set<String> LANGUAGES = Set.of("ar", "en");
    static final Set<String> THEMES = Set.of("light", "dark", "system");
    public static final Locale ARABIC = Locale.forLanguageTag("ar");

    /** Prevents instantiation. */
    private Preferences() {
    }

    /**
     * Reads a preference cookie.
     *
     * @param request the request
     * @param name cookie name
     * @param allowed accepted values
     * @param fallback value used if the cookie is missing or not accepted
     * @return the preference
     */
    static String read(HttpServletRequest request, String name, Set<String> allowed, String fallback) {
        Cookie cookie = WebUtils.getCookie(request, name);
        return cookie != null && allowed.contains(cookie.getValue()) ? cookie.getValue() : fallback;
    }

    /**
     * Sets a preference cookie for one year (HTTP only, SameSite Lax, secure on secure requests).
     *
     * @param request the request
     * @param response the response
     * @param name cookie name
     * @param value cookie value
     */
    static void store(HttpServletRequest request, HttpServletResponse response, String name, String value) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value).path("/")
                .maxAge(Duration.ofDays(365)).sameSite("Lax").httpOnly(true).secure(request.isSecure()).build()
                .toString());
    }
}
