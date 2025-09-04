package com.jakdang.labs.api.youngjae.dto;

import com.jakdang.labs.entity.NotificationType;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationDTO {
    private String notificationId;
    private String receiverId;
    private String senderId;
    private NotificationType notificationType;
    private String title;
    private String content;
    private String relatedId;
    private String relatedType;
    private Boolean isRead;
    private LocalDateTime readAt;
    private String chatRoomId;
    private Integer unreadCount;
    private LocalDateTime scheduledAt;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
}
