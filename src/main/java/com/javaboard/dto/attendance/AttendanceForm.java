package com.javaboard.dto.attendance;

import com.javaboard.dto.common.PlainText;
import com.javaboard.service.wordfilter.NoBannedWords;

/** Today's attendance ({@code POST /attendance}); its length limit is a setting, checked by {@code AttendanceRules}. */
public class AttendanceForm {

    @PlainText(message = "덕담에 줄바꿈이나 제어 문자는 넣을 수 없습니다.")
    @NoBannedWords
    private String greeting;

    public String getGreeting() { return greeting; }

    public void setGreeting(String greeting) { this.greeting = greeting; }
}
