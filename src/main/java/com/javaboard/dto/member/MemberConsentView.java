package com.javaboard.dto.member;

import com.javaboard.dto.policy.PolicyDocumentView;

/** An optional agreement on the member page: the document, whether the member agrees and since when (service time zone). */
public record MemberConsentView(PolicyDocumentView document, boolean agreed, String agreedAt) {
}
