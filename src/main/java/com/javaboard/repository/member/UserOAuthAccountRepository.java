package com.javaboard.repository.member;

import com.javaboard.domain.member.UserOAuthAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** SNS accounts linked to members ({@code user_oauth_accounts}); {@code provider} is the registration id, e.g. naver. */
public interface UserOAuthAccountRepository extends JpaRepository<UserOAuthAccount, Long> {

    Optional<UserOAuthAccount> findByProviderAndProviderUserId(String provider, String providerUserId);

    List<UserOAuthAccount> findAllByUser_IdOrderByConnectedAtAsc(Long userId);

    Optional<UserOAuthAccount> findByUser_IdAndProvider(Long userId, String provider);

    long countByUser_Id(Long userId);
}
