package com.javaboard.repository.attachment;

import com.javaboard.domain.attachment.AttachmentDownload;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface AttachmentDownloadRepository extends JpaRepository<AttachmentDownload, Long> {

    Page<AttachmentDownload> findAllByOrderByCreatedAtDescIdDesc(Pageable page);

    Page<AttachmentDownload> findByBoardIdOrderByCreatedAtDescIdDesc(Long boardId, Pageable page);

    @Modifying
    @Query("delete from AttachmentDownload d where d.createdAt < :before")
    int deleteBefore(@Param("before") Instant before);
}
