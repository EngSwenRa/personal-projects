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

@Controller
public class AuthController {
    private final AccountService accounts;

    public AuthController(AccountService accounts) {
        this.accounts = accounts;
    }

    @GetMapping("/login")
    String login(Model model) {
        return "login";
    }

    @GetMapping("/register")
    String registerPage(@ModelAttribute("form") RegisterForm form) {
        return "register";
    }

    @PostMapping("/register")
    String register(@Valid @ModelAttribute("form") RegisterForm form, BindingResult errors) {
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
        return "register";
    }
}
