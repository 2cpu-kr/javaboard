package com.javaboard.service.board.skin;

import com.javaboard.domain.board.BoardSettings;
import org.springframework.stereotype.Component;

import java.util.List;

/** Every {@link LatestSkin} bean (home page widgets, {@code boards.latest_skin}). */
@Component
public class LatestSkins extends SkinRegistry<LatestSkin> {

    public LatestSkins(List<LatestSkin> skins) {
        super(skins, BoardSettings.DEFAULT_SKIN, "latestSkin", "최신글 스킨을 다시 고르세요.");
    }
}
