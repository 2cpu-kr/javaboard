package com.javaboard.repository.message;

import com.javaboard.domain.message.MessageBlock;
import com.javaboard.domain.message.MessageBlockId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;

public interface MessageBlockRepository extends JpaRepository<MessageBlock, MessageBlockId> {

    /** The members a member blocked, newest first. */
    @Query("select b from MessageBlock b join fetch b.blocked where b.id.blockerId = :blockerId order by b.createdAt desc")
    List<MessageBlock> findByBlocker(Long blockerId);

    /** Among {@code others}, those who blocked {@code userId} or whom {@code userId} blocked. */
    @Query("select case when b.id.blockerId = :userId then b.id.blockedId else b.id.blockerId end from MessageBlock b "
            + "where (b.id.blockerId = :userId and b.id.blockedId in :others) "
            + "or (b.id.blockedId = :userId and b.id.blockerId in :others)")
    List<Long> blockedEitherWay(Long userId, Collection<Long> others);
}
