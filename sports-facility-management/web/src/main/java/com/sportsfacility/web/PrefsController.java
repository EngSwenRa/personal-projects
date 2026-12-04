package com.sportsfacility.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Changes the language and theme preferences. */
@Controller
public class PrefsController {

    /**
     * {@code GET /prefs}: stores accepted values and returns to the previous page.
     *
     * @param lang new language, optional
     * @param theme new theme, optional
     * @param back local path to return to, optional
     * @param request the request
     * @param response the response
     * @return a redirect to the local path
     */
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

    /**
     * Accepts only a plain path on this site, so the switch cannot be used to send people elsewhere.
     *
     * @param back the requested path
     * @return the path if safe, otherwise {@code /}
     */
    static String localPath(String back) {
        // One leading slash only: a second slash would make the address point to another host.
        if (back == null || !back.matches("/(?!/)[A-Za-z0-9/_.?=&%+-]*")) {
            return "/";
        }
        return back;
    }
}
