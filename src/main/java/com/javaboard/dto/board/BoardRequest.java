package com.javaboard.dto.board;

import com.javaboard.dto.common.Codes;
import com.javaboard.domain.board.BoardSettings;
import com.javaboard.domain.board.BoardVoting;
import com.javaboard.domain.board.DeletedCommentDisplay;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "게시판 등록·수정 요청. 코드는 등록할 때만 쓰고 이후 바꿀 수 없습니다(수정 때는 무시).")
public record BoardRequest(
        @NotNull(message = "게시판 그룹을 선택하세요.")
        @Schema(description = "소속 게시판 그룹 id", example = "1")
        Long groupId,
        @Pattern(regexp = Codes.PATTERN, message = Codes.MESSAGE)
        @Schema(description = "게시판 코드(등록 때 필수, 주소 /boards/<코드>). 앞뒤 공백을 지우고 소문자로 바꿉니다.", example = "free")
        String code,
        @NotBlank(message = "게시판 이름을 입력하세요.") @Size(max = 100, message = "게시판 이름은 100자 이하여야 합니다.")
        @Schema(example = "자유게시판")
        String name,
        @Size(max = 255, message = "설명은 255자 이하여야 합니다.")
        @Schema(example = "자유롭게 이야기를 나눕니다.")
        String description,
        @NotNull(message = "목록 글 수를 입력하세요.") @Min(value = 5, message = "목록 글 수는 5~100이어야 합니다.")
        @Max(value = 100, message = "목록 글 수는 5~100이어야 합니다.")
        @Schema(description = "한 페이지에 보이는 글 수", example = "20")
        Integer pageRows,
        @NotNull(message = "삭제된 댓글 표시 방법을 선택하세요.")
        @Schema(description = "답글이 달린 댓글을 지웠을 때: SHOW_TEXT(\"삭제된 댓글입니다.\" 표시) 또는 HIDE(흔적 없이 숨기고 답글은 표시)",
                example = "SHOW_TEXT")
        DeletedCommentDisplay deletedCommentDisplay,
        @NotNull(message = "정렬 순서를 입력하세요.") @Min(value = 0, message = "정렬 순서는 0~9999여야 합니다.")
        @Max(value = 9999, message = "정렬 순서는 0~9999여야 합니다.")
        @Schema(description = "그룹 안에서 작을수록 먼저", example = "0")
        Integer sortOrder,
        @Schema(description = "false면 화면에 보이지 않습니다. 없으면 true.", example = "true")
        Boolean active,
        @Schema(description = "글 추천 사용. 없으면 false.", example = "true")
        Boolean useRecommend,
        @Schema(description = "글 비추천 사용. 없으면 false.", example = "false")
        Boolean useDisrecommend,
        @Schema(description = "목록에 추천·비추천 수 표시(쓰는 것만). 없으면 false.", example = "true")
        Boolean showVotesInList,
        @Schema(description = "글·댓글 신고 사용. 없으면 false.", example = "true")
        Boolean useReport,
        @Schema(description = "글에 투표 만들기 허용. 없으면 false.", example = "false")
        Boolean usePoll
) {
    public BoardRequest {
        code = Codes.normalize(code);
        name = name == null ? null : name.strip();
        description = Codes.optional(description);
        active = active == null || active;
        useRecommend = Boolean.TRUE.equals(useRecommend);
        useDisrecommend = Boolean.TRUE.equals(useDisrecommend);
        showVotesInList = Boolean.TRUE.equals(showVotesInList);
        useReport = Boolean.TRUE.equals(useReport);
        usePoll = Boolean.TRUE.equals(usePoll);
    }

    public BoardSettings settings() {
        return new BoardSettings(name, description, pageRows, deletedCommentDisplay, sortOrder, active,
                new BoardVoting(useRecommend, useDisrecommend, showVotesInList), useReport, usePoll);
    }
}
