package com.javaboard.dto.app;

import io.swagger.v3.oas.annotations.media.Schema;

/** An action done in the app: the message the web page would show, and the state after it (votes, poll). */
@Schema(description = "처리 결과: 안내 문구와 바뀐 상태")
public record AppDone<T>(@Schema(description = "웹 화면과 같은 안내 문구") String message, T state) {
}
