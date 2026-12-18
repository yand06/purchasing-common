package com.laawe.purchasing.common.i18n;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

@ResourceLock("translator-message-source")
class WeakPasswordKeyTest {

    @BeforeEach
    void setUp() {
        ResourceBundleMessageSource messageSource = new ResourceBundleMessageSource();
        messageSource.setBasename("messages-common");
        new Translator(messageSource);
        LocaleContextHolder.setLocale(Locale.ENGLISH);
    }

    @AfterEach
    void tearDown() {
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void weakPasswordKeyResolves() {
        LocaleContextHolder.setLocale(Locale.ENGLISH);
        assertEquals("Password does not meet the minimum requirements",
                Translator.toLocale("response.code.weak_password"));

        LocaleContextHolder.setLocale(Locale.ROOT);
        assertEquals("Password does not meet the minimum requirements",
                Translator.toLocale("response.code.weak_password"));

        LocaleContextHolder.setLocale(Locale.forLanguageTag("id"));
        assertEquals("Kata sandi tidak memenuhi persyaratan minimum",
                Translator.toLocale("response.code.weak_password"));
    }
}
