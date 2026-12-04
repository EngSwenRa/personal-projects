package com.sportsfacility.security;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.access.AccessDeniedHandlerImpl;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;

import com.sportsfacility.config.AppProperties;
import com.sportsfacility.service.AccountService;
import com.sportsfacility.store.DataStore;

/**
 * Spring Security configuration: password encoding, account lookup, access rules, sign-in and sign-out, security
 * headers and login throttling.
 */
@Configuration
public class SecurityConfig {
    public static final String CONTENT_SECURITY_POLICY = "default-src 'self'; script-src 'self'; style-src 'self'; "
            + "img-src 'self' data:; font-src 'self'; connect-src 'self'; object-src 'none'; base-uri 'self'; "
            + "form-action 'self'; frame-ancestors 'none'";

    /**
     * Provides the password encoder.
     *
     * @return a BCrypt encoder with a length limit
     */
    @Bean
    PasswordEncoder passwordEncoder() {
        return new LimitedPasswordEncoder();
    }

    /**
     * Looks accounts up by normalized e-mail address. Demo accounts are disabled outside demo mode.
     *
     * @param store the data store
     * @param properties the application properties
     * @return a service that throws {@code UsernameNotFoundException} for unknown addresses
     */
    @Bean
    UserDetailsService userDetailsService(DataStore store, AppProperties properties) {
        return email -> store.read(v -> v.customerByEmail(AccountService.normalizeEmail(email)))
                // Demo accounts have public passwords, so they only work in demo mode.
                .map(c -> new AppUser(c, properties.demoMode() || !c.isDemo()))
                .orElseThrow(() -> new UsernameNotFoundException("Unknown account"));
    }

    /**
     * Builds the security filter chain. Static files, health checks, sign-in, registration and preferences are
     * public; {@code /admin} pages need the administrator role; everything else needs a signed-in user. CSRF
     * protection keeps its default (enabled).
     *
     * @param http the security builder
     * @param throttle the login throttle
     * @return the filter chain
     * @throws Exception if the chain cannot be built
     */
    @Bean
    SecurityFilterChain filterChain(HttpSecurity http, LoginThrottle throttle) throws Exception {
        var success = new SavedRequestAwareAuthenticationSuccessHandler();
        success.setDefaultTargetUrl("/book");
        // Rules are evaluated in order. Error dispatches are open so that error pages can render for anyone.
        http.authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers("/css/**", "/js/**", "/fonts/**", "/icons/**", "/manifest.webmanifest",
                                "/sw.js", "/offline.html", "/favicon.ico", "/actuator/health",
                                "/actuator/health/**", "/login", "/register", "/prefs").permitAll()
                        .requestMatchers("/admin/**").hasRole("ADMIN")
                        .anyRequest().authenticated())
                .formLogin(form -> form.loginPage("/login").usernameParameter("email").permitAll()
                        // A successful sign-in gives back its throttle attempt, then returns to the originally
                        // requested page.
                        .successHandler((request, response, authentication) -> {
                            throttle.succeeded(
                                    AccountService.normalizeEmail(request.getParameter("email")),
                                    request.getRemoteAddr());
                            success.onAuthenticationSuccess(request, response, authentication);
                        })
                        .failureUrl("/login?error"))
                .logout(logout -> logout.logoutSuccessUrl("/login?logout").deleteCookies("JSESSIONID"))
                .exceptionHandling(errors -> errors.accessDeniedHandler((request, response, denied) -> {
                    // A sign-in form left open too long (or across a server restart) has a stale token:
                    // send the visitor to a fresh form. Everything else stays a plain 403.
                    String path = request.getServletPath();
                    if (denied instanceof CsrfException && (path.equals("/login") || path.equals("/register"))) {
                        response.sendRedirect(request.getContextPath() + path + "?expired");
                    } else {
                        new AccessDeniedHandlerImpl().handle(request, response, denied);
                    }
                }))
                // The content security policy allows only same-origin resources (plus data: images) and forbids
                // framing.
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
                        .referrerPolicy(r -> r.policy(ReferrerPolicy.SAME_ORIGIN))
                        .addHeaderWriter(new StaticHeadersWriter("Permissions-Policy",
                                "camera=(), geolocation=(), microphone=()")))
                // The throttle runs ahead of the form login filter, so a blocked attempt never reaches password
                // checking.
                .addFilterBefore(new LoginThrottleFilter(throttle), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
