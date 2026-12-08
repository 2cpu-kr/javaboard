package com.javaboard.domain.popup;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/** The key of {@link PopupDailyStat}: popup and day. */
@Embeddable
public class PopupDailyStatId implements Serializable {

    @Column(name = "popup_id", nullable = false)
    private Long popupId;

    @Column(name = "stat_date", nullable = false)
    private LocalDate statDate;

    protected PopupDailyStatId() {
    }

    public PopupDailyStatId(Long popupId, LocalDate statDate) {
        this.popupId = popupId;
        this.statDate = statDate;
    }

    public Long getPopupId() { return popupId; }
    public LocalDate getStatDate() { return statDate; }

    @Override
    public boolean equals(Object other) {
        return other instanceof PopupDailyStatId that && Objects.equals(popupId, that.popupId)
                && Objects.equals(statDate, that.statDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(popupId, statDate);
    }
}
