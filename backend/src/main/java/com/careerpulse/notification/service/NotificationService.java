package com.careerpulse.notification.service;

import com.careerpulse.auth.entity.User;
import com.careerpulse.auth.repository.UserRepository;
import com.careerpulse.common.dto.PagedResponse;
import com.careerpulse.common.exception.ResourceNotFoundException;
import com.careerpulse.notification.entity.Notification;
import com.careerpulse.notification.repository.NotificationRepository;
import com.careerpulse.user.entity.UserPreference;
import com.careerpulse.user.repository.UserPreferenceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class NotificationService {

    public record NotificationDto(Long id, String type, String title, String message, String actionUrl, boolean read, LocalDateTime createdAt) {}

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final UserPreferenceRepository preferenceRepository;
    private final EmailService emailService;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository,
                               UserPreferenceRepository preferenceRepository,
                               EmailService emailService) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
        this.preferenceRepository = preferenceRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void notify(Long userId, String type, String title, String message, String actionUrl) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return;

        Notification notification = new Notification();
        notification.setUser(user);
        notification.setType(type);
        notification.setTitle(title);
        notification.setMessage(message);
        notification.setActionUrl(actionUrl);

        boolean sendEmail = preferenceRepository.findByUserId(userId)
                .map(UserPreference::isEmailNotificationsEnabled)
                .orElse(false);

        if (sendEmail) {
            emailService.sendEmail(user.getEmail(), "[CareerPulse AI] " + title, message);
            notification.setEmailSent(true);
        }
        notificationRepository.save(notification);
    }

    @Transactional(readOnly = true)
    public PagedResponse<NotificationDto> getUserNotifications(Long userId, int page, int size) {
        Page<NotificationDto> mapped = notificationRepository
                .findByUserIdOrderByCreatedAtDesc(userId, PageRequest.of(page, size))
                .map(this::toDto);
        return PagedResponse.from(mapped);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Long userId, Long id) {
        Notification notification = notificationRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllReadByUserId(userId);
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getActionUrl(), n.isRead(), n.getCreatedAt());
    }
}
