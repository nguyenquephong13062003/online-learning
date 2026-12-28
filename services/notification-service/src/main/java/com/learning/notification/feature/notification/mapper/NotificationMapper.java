package com.learning.notification.feature.notification.mapper;

import com.learning.notification.feature.notification.dto.NotificationResponse;
import com.learning.notification.feature.notification.entity.Notification;
import org.mapstruct.Mapper;

@Mapper
public interface NotificationMapper {

  NotificationResponse toResponse(Notification notification, String message);
}
