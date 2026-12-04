package com.javaboard.dto.common;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * A confirmation field must repeat another field (e.g. "password" and "passwordConfirm"). The error is reported on
 * the confirmation field so forms show it there. Skipped while the first field is empty (null).
 */
@Documented
@Constraint(validatedBy = FieldsMatchValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface FieldsMatch {

    String field();

    String confirmation();

    String message() default AccountRules.PASSWORD_CONFIRM_MESSAGE;

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
