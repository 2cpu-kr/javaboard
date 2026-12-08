package com.javaboard.dto.block;

import java.util.List;

/** Domains a registration blocked now and the ones that were already blocked (left as they were). */
public record EmailDomainBlockResult(List<String> added, List<String> skipped) {
}
