package com.sportsfacility.security;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import com.sportsfacility.service.AccountService;

/** Servlet filter that applies the {@link LoginThrottle} to sign-in requests before the password is checked. */
class LoginThrottleFilter extends OncePerRequestFilter {
    /** Matches the decoded path, like the login filter itself, so an encoded address cannot slip past. */
    private final RequestMatcher login = PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, "/login");
    private final LoginThrottle throttle;

    /**
     * Creates the filter.
     *
     * @param throttle the throttle that counts the attempts
     */
    LoginThrottleFilter(LoginThrottle throttle) {
        this.throttle = throttle;
    }

    /**
     * Limits the filter to {@code POST /login}.
     *
     * @param request the current request
     * @return {@code true} if the request is not a sign-in attempt
     */
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !login.matches(request);
    }

    /**
     * Counts the attempt and either continues the chain or redirects to {@code /login?locked}.
     *
     * @param request the sign-in request
     * @param response the response
     * @param chain the remaining filters
     * @throws ServletException if a later filter fails
     * @throws IOException if the redirect or a later filter fails with an I/O error
     */
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String email = AccountService.normalizeEmail(request.getParameter("email"));
        if (!throttle.tryAcquire(email, request.getRemoteAddr())) {
            response.sendRedirect(request.getContextPath() + "/login?locked");
            return;
        }
        chain.doFilter(request, response);
    }
}
