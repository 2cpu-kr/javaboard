package com.javaboard.controller.admin;

import com.javaboard.dto.common.PageNavigation;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.ui.ExtendedModelMap;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

class AdminListPageTest {

    /** 25 rows, 10 per page (3 pages); records each 1-based page asked for. */
    private final List<Integer> asked = new ArrayList<>();

    private Page<Integer> find(int page) {
        asked.add(page);
        int index = Math.max(page, 1) - 1;
        var rows = IntStream.range(index * 10, Math.min(index * 10 + 10, 25)).boxed().toList();
        return new PageImpl<>(rows, PageRequest.of(index, 10), 25);
    }

    @Test
    void putsThePageAndItsLinksIntoTheModel() {
        var model = new ExtendedModelMap();
        var page = AdminListPage.show(model, "rows", 2, this::find);

        assertThat(page.getNumber()).isEqualTo(1);
        assertThat(model.get("rows")).isSameAs(page);
        assertThat(model.get("nav")).isInstanceOf(PageNavigation.class);
        assertThat(asked).containsExactly(2);
    }

    @Test
    void aPagePastTheEndShowsTheLastPage() {
        var model = new ExtendedModelMap();
        var page = AdminListPage.show(model, "rows", 9, this::find);

        assertThat(page.getNumber()).isEqualTo(2);
        assertThat(page.getContent()).hasSize(5);
        assertThat(asked).containsExactly(9, 3);
    }

    @Test
    void anEmptyListStaysOnTheFirstPage() {
        var model = new ExtendedModelMap();
        var page = AdminListPage.show(model, "rows", 4, requested -> Page.<Integer>empty(PageRequest.of(0, 10)));

        assertThat(page.getTotalPages()).isZero();
        assertThat(model.get("rows")).isSameAs(page);
    }
}
