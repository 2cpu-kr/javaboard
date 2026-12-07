package com.javaboard.service.board.skin;

import com.javaboard.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * The skins of one kind in {@link org.springframework.core.annotation.Order} order (the admin choice order), with the
 * basic one as the fallback for a stored id whose skin is gone.
 */
public abstract class SkinRegistry<T extends Skin> {

    private final List<T> skins;
    private final T basic;
    private final String field;
    private final String message;

    protected SkinRegistry(List<T> skins, String basicId, String field, String message) {
        this.skins = List.copyOf(skins);
        this.basic = skins.stream().filter(skin -> skin.id().equals(basicId)).findFirst()
                .orElseThrow(() -> new IllegalStateException("No basic skin for " + field));
        this.field = field;
        this.message = message;
    }

    public List<T> all() {
        return skins;
    }

    /** The skin with this id; the basic skin for an unknown one (e.g. a skin removed from the code). */
    public T of(String id) {
        return skins.stream().filter(skin -> skin.id().equals(id)).findFirst().orElse(basic);
    }

    /** 400 on the registry's field when no skin has this id. */
    public void require(String id) {
        if (skins.stream().noneMatch(skin -> skin.id().equals(id))) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, field, message);
        }
    }
}
