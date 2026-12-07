package com.javaboard.controller;

import com.javaboard.exception.BusinessException;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindingResult;

/** Shows a broken business rule on a server-rendered form: next to its field, or above the form. */
public final class FormErrors {

    private FormErrors() {
    }

    /**
     * Whether the refusal belongs on the form with what was typed (a conflict, or a writing limit the member waits
     * out), rather than an error page.
     */
    public static boolean shownOnForm(BusinessException error) {
        return error.getStatus() == HttpStatus.CONFLICT || error.getStatus() == HttpStatus.TOO_MANY_REQUESTS;
    }

    public static void reject(BindingResult result, BusinessException error) {
        if (error.getField() != null && result.getTarget() != null
                && BeanUtils.getPropertyDescriptor(result.getTarget().getClass(), error.getField()) != null) {
            result.rejectValue(error.getField(), "business", error.getMessage());
        } else {
            result.reject("business", error.getMessage());
        }
    }
}
