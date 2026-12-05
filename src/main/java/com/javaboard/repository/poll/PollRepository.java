package com.javaboard.repository.poll;

import com.javaboard.domain.poll.Poll;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PollRepository extends JpaRepository<Poll, Long> {

    Optional<Poll> findByArticleId(Long articleId);

    boolean existsByArticleId(Long articleId);
}
