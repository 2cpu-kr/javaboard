package com.javaboard.domain.member;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class UserConsentId implements Serializable {

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "consent_type", length = 40)
    private String consentType;

    protected UserConsentId() {
    }

    public UserConsentId(Long userId, String consentType) {
        this.userId = userId;
        this.consentType = consentType;
    }

    public Long getUserId() { return userId; }
    public String getConsentType() { return consentType; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof UserConsentId that)) return false;
        return Objects.equals(userId, that.userId) && Objects.equals(consentType, that.consentType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(userId, consentType);
    }
}
