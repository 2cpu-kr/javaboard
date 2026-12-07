package com.javaboard.dto.board;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** A board manager copying or moving a post: the target board's code and whether the original goes. */
public class ArticleCopyForm {

    @NotBlank(message = "게시판을 고르세요.")
    @Size(max = 30, message = "게시판을 다시 고르세요.")
    private String target;

    private boolean move;

    public String getTarget() { return target; }
    public void setTarget(String target) { this.target = target == null ? null : target.strip(); }
    public boolean isMove() { return move; }
    public void setMove(boolean move) { this.move = move; }
}
