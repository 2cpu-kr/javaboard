package com.javaboard.repository.message;

import com.javaboard.domain.message.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long>, JpaSpecificationExecutor<Message> {

    @Query("select count(m) from Message m where m.receiver.id = :userId and m.receiverDeleted = false and m.readAt is null")
    long countUnread(Long userId);

    /** Messages a member sent since {@code since} (each receiver counts), for the daily limit. */
    @Query("select count(m) from Message m where m.sender.id = :userId and m.createdAt >= :since")
    long countSentSince(Long userId, Instant since);

    /** The member's messages among {@code ids}, sent or received (for removing several at once). */
    @Query("select m from Message m where m.id in :ids and (m.receiver.id = :userId or m.sender.id = :userId)")
    List<Message> findOwnedBy(Long userId, Collection<Long> ids);
}
