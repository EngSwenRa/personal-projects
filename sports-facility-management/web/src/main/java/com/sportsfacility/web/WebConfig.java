package com.sportsfacility.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.sportsfacility.config.AppProperties;
import com.sportsfacility.service.Labels;

/** Web layer configuration: language resolution and the common page model. */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final Labels labels;
    private final AppProperties properties;

    /**
     * Creates the configuration.
     *
     * @param labels translated texts and formats
     * @param properties the application properties
     */
    public WebConfig(Labels labels, AppProperties properties) {
        this.labels = labels;
        this.properties = properties;
    }

    /**
     * Provides the cookie-based locale resolver.
     *
     * @return the resolver
     */
    @Bean
    LocaleResolver localeResolver() {
        return new CookieLanguageResolver();
    }

    /**
     * Registers the interceptor that fills the common page model.
     *
     * @param registry the interceptor registry
     */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new PageModel(labels, properties));
    }
}
