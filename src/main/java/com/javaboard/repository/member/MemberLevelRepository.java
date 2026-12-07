package com.javaboard.repository.member;

import com.javaboard.domain.member.MemberLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MemberLevelRepository extends JpaRepository<MemberLevel, Integer> {

    List<MemberLevel> findAllByOrderByLevelNoAsc();

    List<MemberLevel> findByLevelNoGreaterThan(int levelNo);
}
