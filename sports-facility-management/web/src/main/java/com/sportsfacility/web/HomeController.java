package com.sportsfacility.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** The site root. */
@Controller
public class HomeController {
    /**
     * {@code GET /}: redirects to the booking page.
     *
     * @return the redirect
     */
    @GetMapping("/")
    String home() {
        return "redirect:/book";
    }
}
