package com.javaboard.controller.site;

import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.stereotype.Controller;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a controller that renders a public or member page in the site layouts ({@code layouts/default.html},
 * {@code layouts/narrow.html}). It is a {@link Controller} left out of the API docs, and {@link SiteLayoutAdvice}
 * gives its pages what the header, sidebar and footer need. A new site page needs only this annotation.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Controller
@Hidden
public @interface SitePage {
}
