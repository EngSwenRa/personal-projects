package com.sportsfacility.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class RegisterForm {
    @NotBlank(message = "{error.name}")
    @Size(max = 60, message = "{error.name}")
    @Pattern(regexp = "[^\\p{Cntrl}]*", message = "{error.name}")
    private String name = "";

    @NotBlank(message = "{error.email}")
    @Size(max = 254, message = "{error.email}")
    @Email(regexp = "\\s*[^\\s@]+@[^\\s@]+\\.[^\\s@]+\\s*", message = "{error.email}")
    private String email = "";

    private String password = "";

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim();
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}
