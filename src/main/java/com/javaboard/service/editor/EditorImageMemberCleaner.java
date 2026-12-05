package com.javaboard.service.editor;

import com.javaboard.domain.editor.EditorImage;
import com.javaboard.service.member.MemberDataCleaner;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * A purged member's editor images stay in their posts without the member. Images not in a post are then nobody's: no
 * one can open them, and {@link EditorImageCleaner} deletes them with their files once they are a day old.
 */
@Component
public class EditorImageMemberCleaner implements MemberDataCleaner {

    private final EntityManager entityManager;

    public EditorImageMemberCleaner(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    @Override
    public List<Class<?>> entities() {
        return List.of(EditorImage.class);
    }

    @Override
    public void clean(Long userId) {
        MemberDataCleaner.execute(entityManager, userId, "update EditorImage i set i.uploaderId = null where i.uploaderId = :id");
    }
}
