package com.javaboard.repository.notification;

import com.javaboard.domain.notification.NotificationChannelSetting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationChannelSettingRepository
        extends JpaRepository<NotificationChannelSetting, NotificationChannelSetting.Key> {

    @Query("select s from NotificationChannelSetting s where s.id.userId = :userId")
    List<NotificationChannelSetting> findOf(@Param("userId") Long userId);
}
