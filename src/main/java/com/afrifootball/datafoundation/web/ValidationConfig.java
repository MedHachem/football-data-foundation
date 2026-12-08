package com.afrifootball.datafoundation.web;

import java.util.Locale;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import jakarta.validation.MessageInterpolator;
import jakarta.validation.Validation;

/**
 * Forces Bean Validation messages (e.g. "must be greater than 0") to English regardless of
 * the host JVM/OS default locale. Without this, {@code spring.mvc.locale-resolver: fixed}
 * alone is not enough: constraint messages for {@code @RequestParam}/{@code @PathVariable}
 * validation are interpolated using the JVM's {@link Locale#getDefault()}, which Spring
 * MVC's locale resolver does not control.
 */
@Configuration
public class ValidationConfig {

    @Bean
    public LocalValidatorFactoryBean defaultValidator() {
        MessageInterpolator platformDefault = Validation.byDefaultProvider().configure().getDefaultMessageInterpolator();
        LocalValidatorFactoryBean factoryBean = new LocalValidatorFactoryBean();
        factoryBean.setMessageInterpolator(new MessageInterpolator() {
            @Override
            public String interpolate(String messageTemplate, Context context) {
                return platformDefault.interpolate(messageTemplate, context, Locale.ENGLISH);
            }

            @Override
            public String interpolate(String messageTemplate, Context context, Locale locale) {
                return platformDefault.interpolate(messageTemplate, context, Locale.ENGLISH);
            }
        });
        return factoryBean;
    }
}
