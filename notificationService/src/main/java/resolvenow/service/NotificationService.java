package resolvenow.service;

import resolvenow.model.Notification;
import java.util.List;

public interface NotificationService {
    void create(Long userId, Long complaintId, String message);
    List<Notification> getByUser(Long userId);
    void markRead(Long notificationId, Long userId);
    void markAllRead(Long userId);
    /** Delete a single notification — only allowed for the owner */
    void deleteById(Long notificationId, Long userId);
    /** Delete all notifications for the calling user */
    void deleteAllByUser(Long userId);
}