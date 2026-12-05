package com.javaboard.dto.member;

import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

/** The optional agreements a member keeps on their page: the ids of the documents checked (unchecked = withdrawn). */
public class OptionalConsentForm {

    @Size(max = 20)
    private List<String> agreed = new ArrayList<>();

    public List<String> getAgreed() { return agreed; }

    public void setAgreed(List<String> agreed) {
        this.agreed = agreed == null ? new ArrayList<>() : agreed;
    }
}
