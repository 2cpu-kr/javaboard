package com.javaboard.controller.admin;

import com.javaboard.dto.common.PageNavigation;
import org.springframework.data.domain.Page;
import org.springframework.ui.Model;

import java.util.function.IntFunction;

/** Puts one page of a paged admin list and its page links ({@code nav}) into the model. */
public final class AdminListPage {

    private AdminListPage() {
    }

    /**
     * Loads 1-based {@code page} with {@code finder}. A page past the end (e.g. after rows were deleted or the page
     * size grew) shows the last page instead of an empty table.
     */
    public static <T> Page<T> show(Model model, String name, int page, IntFunction<Page<T>> finder) {
        var result = finder.apply(page);
        if (result.getTotalPages() > 0 && result.getNumber() >= result.getTotalPages()) {
            result = finder.apply(result.getTotalPages());
        }
        model.addAttribute(name, result);
        model.addAttribute("nav", PageNavigation.of(result.getNumber() + 1, result.getTotalPages()));
        return result;
    }
}
