package com.javaboard.repository.common;

import com.javaboard.domain.common.OrderedGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

import java.util.List;
import java.util.Optional;

/** The repository of an {@link OrderedGroup} table: the groups in screen order and finding one by name. */
@NoRepositoryBean
public interface OrderedGroupRepository<G extends OrderedGroup> extends JpaRepository<G, Long> {

    List<G> findAllByOrderBySortOrderAscIdAsc();

    Optional<G> findByName(String name);
}
