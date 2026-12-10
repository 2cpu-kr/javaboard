package com.javaboard.controller.app;

import com.javaboard.exception.BusinessException;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.util.Comparator;

/**
 * Checks a web form object built from an app request with the form's own rules (required, lengths, control
 * characters, banned words), so the app and the pages refuse the same things. A refusal is 400 with the message the
 * page would show.
 */
@Component
class AppForms {

    private final Validator validator;

    AppForms(Validator validator) {
        this.validator = validator;
    }

    <T> T checked(T form) {
        validator.validate(form).stream()
                .min(Comparator.comparing(violation -> violation.getPropertyPath().toString()))
                .ifPresent(violation -> {
                    throw new BusinessException(HttpStatus.BAD_REQUEST, violation.getMessage());
                });
        return form;
    }
}
