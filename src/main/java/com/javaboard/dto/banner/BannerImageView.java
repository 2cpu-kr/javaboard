package com.javaboard.dto.banner;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "올린 배너 이미지: 배너 저장 때 imageFile로 보낼 이름과 미리보기 주소")
public record BannerImageView(String imageFile, String url) {
}
