package com.javaboard.initializer.member;

import com.javaboard.domain.member.MemberPublicId;
import com.javaboard.repository.member.UserRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Gives every account made before public ids (V52) its random public id ({@link MemberPublicId}), a batch per
 * transaction; new accounts get one when they are saved. Nothing to do once all have one.
 */
@Component
public class MemberPublicIdInitializer implements ApplicationRunner {

    static final int BATCH = 500;

    private final UserRepository users;
    private final TransactionTemplate transaction;

    public MemberPublicIdInitializer(UserRepository users, TransactionTemplate transaction) {
        this.users = users;
        this.transaction = transaction;
    }

    @Override
    public void run(ApplicationArguments args) {
        while (Boolean.TRUE.equals(transaction.execute(status -> assignBatch()))) {
            // next batch
        }
    }

    /** Assigns one batch; whether there may be more. */
    private boolean assignBatch() {
        var ids = users.findIdsWithoutPublicId(PageRequest.of(0, BATCH));
        ids.forEach(id -> users.assignPublicId(id, MemberPublicId.generate()));
        return ids.size() == BATCH;
    }
}
