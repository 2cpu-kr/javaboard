package com.javaboard.repository.board;

import com.javaboard.domain.board.Board;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface BoardRepository extends JpaRepository<Board, Long> {

    boolean existsByCode(String code);

    @Query("select b from Board b join fetch b.group where b.code = :code")
    Optional<Board> findByCode(String code);

    /** The boards using this skin. */
    List<Board> findBySkin(String skin);

    boolean existsByGroup_Id(Long groupId);

    /** Boards in display order: by group (its order), then the board's own order. */
    @Query("select b from Board b join fetch b.group g order by g.sortOrder, g.id, b.sortOrder, b.id")
    List<Board> findAllInOrder();

    /** Board id and its group's id, for the ACL's parent lookup. */
    @Query("select b.id, b.group.id from Board b where b.id in :ids")
    List<Object[]> findGroupIds(Collection<Long> ids);

    /** Number of boards per group id. */
    @Query("select b.group.id, count(b) from Board b group by b.group.id")
    List<Object[]> countByGroup();
}
