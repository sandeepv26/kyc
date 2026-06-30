package com.kyc.platform.service;

import com.kyc.platform.model.Notification;
import com.kyc.platform.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    public void sendNotification(String recipientUserId, String title, String message, String type) {
        Notification notification = Notification.builder()
                .recipientUserId(recipientUserId)
                .title(title)
                .message(message)
                .type(type) // EMAIL, SMS, IN_APP
                .status("UNREAD")
                .createdAt(LocalDateTime.now())
                .build();

        notificationRepository.save(notification);

        // Simulate delivery via logs
        log.info("[SIMULATED NOTIFICATION - {}] To: {}, Title: '{}', Msg: '{}'", 
                type, recipientUserId, title, message);
    }

    public void sendEmail(String recipientUserId, String title, String message) {
        sendNotification(recipientUserId, title, message, "EMAIL");
    }

    public void sendSms(String recipientUserId, String title, String message) {
        sendNotification(recipientUserId, title, message, "SMS");
    }

    public void sendInApp(String recipientUserId, String title, String message) {
        sendNotification(recipientUserId, title, message, "IN_APP");
    }

    public List<Notification> getUserNotifications(String recipientUserId) {
        return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(recipientUserId);
    }

    public List<Notification> getUnreadUserNotifications(String recipientUserId) {
        return notificationRepository.findByRecipientUserIdAndStatusOrderByCreatedAtDesc(recipientUserId, "UNREAD");
    }

    public void markAsRead(String id) {
        notificationRepository.findById(id).ifPresent(notification -> {
            notification.setStatus("READ");
            notificationRepository.save(notification);
        });
    }

    public void markAllAsRead(String recipientUserId) {
        List<Notification> unread = notificationRepository.findByRecipientUserIdAndStatusOrderByCreatedAtDesc(recipientUserId, "UNREAD");
        unread.forEach(n -> n.setStatus("READ"));
        notificationRepository.saveAll(unread);
    }
}
