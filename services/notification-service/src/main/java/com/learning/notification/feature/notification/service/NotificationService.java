package com.learning.notification.feature.notification.service;

import com.learning.notification.common.exception.BusinessException;
import com.learning.notification.common.persistence.PageQuery;
import com.learning.notification.common.persistence.ProcessedMessages;
import com.learning.notification.common.security.CurrentUser;
import com.learning.notification.common.security.StudentOnly;
import com.learning.notification.feature.notification.dto.NotificationResponse;
import com.learning.notification.feature.notification.entity.Notification;
import com.learning.notification.feature.notification.exception.NotificationErrorCode;
import com.learning.notification.feature.notification.mapper.NotificationMapper;
import com.learning.notification.feature.notification.repository.NotificationRepository;
import java.time.Clock;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Students see only the notifications addressed to them. */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class NotificationService {

  private static final Set<String> SORTABLE = Set.of("createdAt");

  private final NotificationRepository notificationRepository;
  private final NotificationMapper notificationMapper;
  private final ProcessedMessages processedMessages;
  private final MessageSource messageSource;
  private final CurrentUser currentUser;
  private final Clock clock;

  @StudentOnly
  public Page<NotificationResponse> listMine(Boolean unread, PageQuery page) {
    UUID userId = currentUser.id();
    Pageable pageable = page.toPageable(SORTABLE, Sort.by("createdAt").descending());
    Page<Notification> notifications;
    if (unread == null) {
      notifications = notificationRepository.findByUserId(userId, pageable);
    } else if (unread) {
      notifications = notificationRepository.findByUserIdAndReadAtIsNull(userId, pageable);
    } else {
      notifications = notificationRepository.findByUserIdAndReadAtIsNotNull(userId, pageable);
    }
    return notifications.map(this::toResponse);
  }

  @StudentOnly
  @Transactional
  public NotificationResponse markRead(UUID id) {
    Notification notification =
        notificationRepository
            .findByIdAndUserId(id, currentUser.id())
            .orElseThrow(() -> new BusinessException(NotificationErrorCode.NOTIFICATION_NOT_FOUND));
    notification.markRead(clock.instant());
    return toResponse(notification);
  }

  /** Called only by the message consumer, so there is no user whose role could be checked. */
  @Transactional
  public void deliver(UUID messageId, Notification notification) {
    if (!processedMessages.markIfNew(messageId)) {
      log.info("Message {} was already handled", messageId);
      return;
    }
    notificationRepository.save(notification);
    log.info("Notified a student: {} in {}", notification.getType(), notification.getCourseId());
  }

  private NotificationResponse toResponse(Notification notification) {
    String key = "notification." + notification.getType();
    if (notification.getPassed() != null) {
      key += notification.getPassed() ? ".passed" : ".failed";
    }
    String message =
        messageSource.getMessage(
            key,
            new Object[] {notification.getCourseTitle(), notification.getScore()},
            LocaleContextHolder.getLocale());
    return notificationMapper.toResponse(notification, message);
  }
}
