package com.sportsfacility.web;

import jakarta.validation.Valid;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.sportsfacility.domain.DuplicateCustomerException;
import com.sportsfacility.service.AccountService;
import com.sportsfacility.service.PasswordPolicy;

/** Sign-in and registration pages. Sign-in itself is handled by Spring Security. */
@Controller
public class AuthController {
    private final AccountService accounts;

    /**
     * Creates the controller.
     *
     * @param accounts the account service
     */
    public AuthController(AccountService accounts) {
        this.accounts = accounts;
    }

    /**
     * {@code GET /login}: shows the sign-in form.
     *
     * @param model the page model
     * @return the sign-in view
     */
    @GetMapping("/login")
    String login(Model model) {
        return "login";
    }

    /**
     * {@code GET /register}: shows the empty registration form.
     *
     * @param form the form object
     * @return the registration view
     */
    @GetMapping("/register")
    String registerPage(@ModelAttribute("form") RegisterForm form) {
        return "register";
    }

    /**
     * {@code POST /register}: validates the form and creates a customer account.
     *
     * @param form the submitted form
     * @param errors validation results
     * @param model the page model
     * @return a redirect to the sign-in page on success, otherwise the form with errors
     */
    @PostMapping("/register")
    String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult errors, Model model) {
        if (!PasswordPolicy.longEnough(form.getPassword())) {
            errors.rejectValue("password", "error.password.short");
        } else if (!PasswordPolicy.shortEnough(form.getPassword())) {
            errors.rejectValue("password", "error.password.long");
        }
        if (!errors.hasErrors()) {
            try {
                accounts.register(form.getName(), form.getEmail(), form.getPassword());
                return "redirect:/login?registered";
            } catch (DuplicateCustomerException e) {
                errors.rejectValue("email", "error.email.taken");
            }
        }
        model.addAttribute("back", "/register");
        return "register";
    }
}
