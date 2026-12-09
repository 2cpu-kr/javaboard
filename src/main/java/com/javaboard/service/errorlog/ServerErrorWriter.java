package com.javaboard.service.errorlog;

import com.javaboard.domain.errorlog.ServerError;
import com.javaboard.repository.errorlog.ServerErrorRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Saves a server error in its own transaction, apart from the request's, which is rolling back. */
@Component
class ServerErrorWriter {

    private final ServerErrorRepository errors;

    ServerErrorWriter(ServerErrorRepository errors) {
        this.errors = errors;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void save(ServerError error) {
        errors.save(error);
    }
}
