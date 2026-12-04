package com.javaboard.controller.admin;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.stereotype.Controller;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller that renders an admin page in {@code admin/layout.html}. It is a {@link Controller} left out of
 * the API docs, and {@link AdminLayoutAdvice} gives its pages what the layout needs (signed-in name, time zone, CSRF
 * cookie). A new admin page needs only this annotation.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Controller
@Hidden
public @interface AdminPage {
}
