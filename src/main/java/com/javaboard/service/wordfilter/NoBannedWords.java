package com.javaboard.service.wordfilter;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Text members type (post titles and bodies, comments, messages) must not contain a word of the content list
 * ({@link WordFilter#findInContent}); the error names the word, and the form keeps what was typed. {@code null} passes.
 */
@Constraint(validatedBy = NoBannedWordsValidator.class)
@Documented
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoBannedWords {

    String message() default "금지어가 들어 있어 저장할 수 없습니다.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
