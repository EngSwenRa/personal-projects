package com.sportsfacility.web;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.sportsfacility.config.AppProperties;
import com.sportsfacility.service.Labels;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final Labels labels;
    private final AppProperties properties;

    public WebConfig(Labels labels, AppProperties properties) {
        this.labels = labels;
        this.properties = properties;
    }

    @Bean
    LocaleResolver localeResolver() {
        return new CookieLanguageResolver();
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(new PageModel(labels, properties));
    }
}
