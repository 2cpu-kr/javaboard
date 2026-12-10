package com.javaboard.repository.errorlog;

import com.javaboard.domain.errorlog.ServerError;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface ServerErrorRepository extends JpaRepository<ServerError, Long> {

    /** One page of server errors, newest first, without their stack traces (often several KB each). */
    @Query(value = "select new com.javaboard.repository.errorlog.ServerErrorSummary(e.id, e.createdAt, e.status, "
            + "e.method, e.path, e.exceptionType, e.message, e.userId, e.ipAddress, e.userAgent, "
            + "case when e.stackTrace is null then false else true end) "
            + "from ServerError e order by e.createdAt desc, e.id desc",
            countQuery = "select count(e) from ServerError e")
    Page<ServerErrorSummary> findSummaries(Pageable page);

    /** The stack trace of one server error, read when an administrator opens it. */
    @Query("select e.stackTrace from ServerError e where e.id = :id")
    Optional<String> findStackTrace(Long id);
}
