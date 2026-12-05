package com.javaboard.repository.board;

import com.javaboard.domain.board.BoardGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BoardGroupRepository extends JpaRepository<BoardGroup, Long> {

    boolean existsByCode(String code);

    List<BoardGroup> findAllByOrderBySortOrderAscIdAsc();
}
