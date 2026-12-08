package com.javaboard.dto.popup;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "올린 팝업 배경 이미지: 팝업 저장 때 backgroundImage로 보낼 이름과 미리보기 주소")
public record PopupImageView(String imageFile, String url) {
}
