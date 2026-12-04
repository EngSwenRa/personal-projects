package com.sportsfacility.web;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Fields of the registration form with their validation rules. The password length is checked by the controller. */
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

    /**
     * Returns the name.
     *
     * @return the name
     */
    public String getName() {
        return name;
    }

    /**
     * Sets the name.
     *
     * @param name the name
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * Returns the e-mail address.
     *
     * @return the address
     */
    public String getEmail() {
        return email;
    }

    /**
     * Sets the e-mail address, trimmed; {@code null} becomes empty.
     *
     * @param email the address
     */
    public void setEmail(String email) {
        this.email = email == null ? "" : email.trim();
    }

    /**
     * Returns the password.
     *
     * @return the password
     */
    public String getPassword() {
        return password;
    }

    /**
     * Sets the password.
     *
     * @param password the password
     */
    public void setPassword(String password) {
        this.password = password;
    }
}
