package com.sportsfacility.web;

import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.LocaleResolver;

/** Chooses the language from the language cookie, Arabic by default. */
class CookieLanguageResolver implements LocaleResolver {
    /**
     * Reads the language of a request.
     *
     * @param request the request
     * @return the locale from the cookie, or Arabic
     */
    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        return Locale.forLanguageTag(Preferences.read(request, Preferences.LANGUAGE, Preferences.LANGUAGES, "ar"));
    }

    /**
     * Stores a new language in the cookie.
     *
     * @param request the request
     * @param response the response that receives the cookie
     * @param locale the chosen locale
     */
    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        Preferences.store(request, response, Preferences.LANGUAGE, locale.getLanguage());
    }
}
