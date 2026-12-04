package com.sportsfacility.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class PrefsController {

    @GetMapping("/prefs")
    String change(@RequestParam(required = false) String lang, @RequestParam(required = false) String theme,
            @RequestParam(required = false) String back, HttpServletRequest request, HttpServletResponse response) {
        if (lang != null && Preferences.LANGUAGES.contains(lang)) {
            Preferences.store(request, response, Preferences.LANGUAGE, lang);
        }
        if (theme != null && Preferences.THEMES.contains(theme)) {
            Preferences.store(request, response, Preferences.THEME, theme);
        }
        return "redirect:" + localPath(back);
    }

    /** Only a plain path on this site is accepted, so the switch cannot be used to send people elsewhere. */
    static String localPath(String back) {
        if (back == null || !back.matches("/(?!/)[A-Za-z0-9/_.?=&%+-]*")) {
            return "/";
        }
        return back;
    }
}
