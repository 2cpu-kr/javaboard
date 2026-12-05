package com.javaboard.service.wordfilter;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import org.hibernate.validator.constraintvalidation.HibernateConstraintValidatorContext;

/** Checks {@link NoBannedWords}; made by Spring's validator factory, which injects the {@link WordFilter}. */
public class NoBannedWordsValidator implements ConstraintValidator<NoBannedWords, String> {

    private final WordFilter wordFilter;

    public NoBannedWordsValidator(WordFilter wordFilter) {
        this.wordFilter = wordFilter;
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        var word = wordFilter.findInContent(value);
        if (word.isEmpty()) {
            return true;
        }
        // The word goes in as a parameter, never into the template, so nothing in it is interpolated.
        context.disableDefaultConstraintViolation();
        context.unwrap(HibernateConstraintValidatorContext.class).addMessageParameter("word", word.get())
                .buildConstraintViolationWithTemplate("금지어가 들어 있어 저장할 수 없습니다: {word}")
                .addConstraintViolation();
        return false;
    }
}
