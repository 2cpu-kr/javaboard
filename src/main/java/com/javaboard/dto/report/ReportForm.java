package com.javaboard.dto.report;

import com.javaboard.dto.common.PlainText;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The report form: one of the reasons (or "기타") and what is wrong, which "기타" requires. */
public class ReportForm {

    public static final int MAX_DETAIL = 500;

    @NotBlank(message = "신고 항목을 선택하세요.")
    @Size(max = 50, message = "신고 항목을 다시 선택하세요.")
    private String reason;

    @Size(max = MAX_DETAIL, message = "신고 사유는 500자 이하로 입력하세요.")
    @PlainText(multiline = true, message = "신고 사유에 입력할 수 없는 문자(제어 문자)가 들어 있습니다.")
    private String detail;

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason == null ? null : reason.strip(); }
    public String getDetail() { return detail; }
    public void setDetail(String detail) { this.detail = detail == null || detail.isBlank() ? null : detail.strip(); }
}
