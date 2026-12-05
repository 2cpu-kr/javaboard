package com.javaboard.service.attachment;

import com.javaboard.domain.attachment.AttachmentDownload;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/** The download history stays after a member is purged, without the member. */
@Component
public class AttachmentDownloadMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public AttachmentDownloadMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(AttachmentDownload.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "update AttachmentDownload d set d.userId = null where d.userId = :id");
    }
}
