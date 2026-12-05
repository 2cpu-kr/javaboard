package com.javaboard.repository.security;

import com.javaboard.domain.security.AccessBlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccessBlockRepository extends JpaRepository<AccessBlock, Long> {

    List<AccessBlock> findByBlockTypeOrderByIdDesc(String blockType);

    Optional<AccessBlock> findByBlockTypeAndBlockValue(String blockType, String blockValue);

    Optional<AccessBlock> findByIdAndBlockType(Long id, String blockType);
}
