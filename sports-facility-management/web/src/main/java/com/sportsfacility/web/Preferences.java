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

/** Language and theme, remembered in cookies. Unknown values fall back to Arabic and the system theme. */
public final class Preferences {
    static final String LANGUAGE = "lang";
    static final String THEME = "theme";
    static final Set<String> LANGUAGES = Set.of("ar", "en");
    static final Set<String> THEMES = Set.of("light", "dark", "system");
    public static final Locale ARABIC = Locale.forLanguageTag("ar");

    private Preferences() {
    }

    static String read(HttpServletRequest request, String name, Set<String> allowed, String fallback) {
        Cookie cookie = WebUtils.getCookie(request, name);
        return cookie != null && allowed.contains(cookie.getValue()) ? cookie.getValue() : fallback;
    }

    static void store(HttpServletRequest request, HttpServletResponse response, String name, String value) {
        response.addHeader(HttpHeaders.SET_COOKIE, ResponseCookie.from(name, value).path("/")
                .maxAge(Duration.ofDays(365)).sameSite("Lax").httpOnly(true).secure(request.isSecure()).build()
                .toString());
    }
}
