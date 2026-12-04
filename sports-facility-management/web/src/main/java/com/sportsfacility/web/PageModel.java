package com.sportsfacility.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

import com.sportsfacility.config.AppProperties;
import com.sportsfacility.config.StartupSeeder;
import com.sportsfacility.security.AppUser;
import com.sportsfacility.service.Labels;

/** Adds what every page needs, error pages included. */
class PageModel implements HandlerInterceptor {
    private final Labels labels;
    private final AppProperties properties;

    /**
     * Creates the interceptor.
     *
     * @param labels translated texts and formats
     * @param properties the application properties
     */
    PageModel(Labels labels, AppProperties properties) {
        this.labels = labels;
        this.properties = properties;
    }

    /**
     * Adds language, direction, theme, formatting helper, demo information, signed-in user and return address to the
     * model of every rendered view. Redirects and responses without a view are left alone. The return address of a
     * {@code GET} page is its own address. Other requests may not be fetched again, so a controller that renders a
     * view for one names the page to return to in the {@code back} attribute; without it the address is {@code /}.
     *
     * @param request the request
     * @param response the response
     * @param handler the handler that ran
     * @param view the view and model, may be {@code null}
     */
    @Override
    public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler,
            ModelAndView view) {
        if (view == null || view.getViewName() == null || view.getViewName().startsWith("redirect:")) {
            return;
        }
        var locale = RequestContextUtils.getLocale(request);
        view.addObject("lang", locale.getLanguage());
        view.addObject("dir", locale.getLanguage().equals("ar") ? "rtl" : "ltr");
        view.addObject("theme", Preferences.read(request, Preferences.THEME, Preferences.THEMES, "system"));
        view.addObject("fmt", new Fmt(labels, locale));
        view.addObject("demo", properties.demoMode());
        view.addObject("demoAdminEmail", StartupSeeder.DEMO_ADMIN_EMAIL);
        view.addObject("demoAdminPassword", StartupSeeder.DEMO_ADMIN_PASSWORD);
        view.addObject("demoCustomerEmail", StartupSeeder.DEMO_CUSTOMER_EMAIL);
        view.addObject("demoCustomerPassword", StartupSeeder.DEMO_CUSTOMER_PASSWORD);
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        view.addObject("me", authentication != null && authentication.getPrincipal() instanceof AppUser user
                ? user : null);
        // Where the language and theme switches return to: always a page that answers to GET.
        if (request.getDispatcherType() != jakarta.servlet.DispatcherType.REQUEST) {
            view.addObject("back", "/");
        } else if ("GET".equals(request.getMethod())) {
            String query = request.getQueryString();
            view.addObject("back", request.getRequestURI() + (query == null ? "" : "?" + query));
        } else if (!view.getModel().containsKey("back")) {
            view.addObject("back", "/");
        }
    }
}
