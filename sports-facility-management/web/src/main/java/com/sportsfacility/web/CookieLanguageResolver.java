package com.sportsfacility.web;

import java.util.Locale;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.servlet.LocaleResolver;

class CookieLanguageResolver implements LocaleResolver {
    @Override
    public Locale resolveLocale(HttpServletRequest request) {
        return Locale.forLanguageTag(Preferences.read(request, Preferences.LANGUAGE, Preferences.LANGUAGES, "ar"));
    }

    @Override
    public void setLocale(HttpServletRequest request, HttpServletResponse response, Locale locale) {
        Preferences.store(request, response, Preferences.LANGUAGE, locale.getLanguage());
    }
}
