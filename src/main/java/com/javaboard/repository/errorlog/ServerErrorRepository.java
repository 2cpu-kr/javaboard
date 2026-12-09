package com.javaboard.repository.errorlog;

import com.javaboard.domain.errorlog.ServerError;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServerErrorRepository extends JpaRepository<ServerError, Long> {

    Page<ServerError> findAllByOrderByCreatedAtDescIdDesc(Pageable page);
}
