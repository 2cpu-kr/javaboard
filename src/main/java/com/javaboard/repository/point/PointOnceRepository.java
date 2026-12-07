package com.javaboard.repository.point;

import com.javaboard.domain.point.PointOnce;
import com.javaboard.domain.point.PointOnceId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PointOnceRepository extends JpaRepository<PointOnce, PointOnceId> {
}
