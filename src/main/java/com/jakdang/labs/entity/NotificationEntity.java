package com.jakdang.labs.entity;

import com.jakdang.labs.global.BaseEntity;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class NotificationEntity extends BaseEntity {

    @Id
    @Column(name = "notification_id", length = 100)
    private String notificationId;

    @Column(name = "receiver_id", length = 100, nullable = false)
    private String receiverId; // 수신자 ID

    @Column(name = "sender_id", length = 100)
    private String senderId; // 발신자 ID (선택사항)

    @Enumerated(EnumType.STRING)
    @Column(name = "notification_type", nullable = false)
    private NotificationType notificationType;

    @Column(name = "title", length = 200, nullable = false)
    private String title;

    @Column(name = "content", columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "related_id", length = 100)
    private String relatedId; // 관련 엔티티 ID (과제, 시험, 설문 등)

    @Column(name = "related_type", length = 50)
    private String relatedType; // 관련 엔티티 타입

    @Column(name = "is_read", columnDefinition = "boolean default false")
    private Boolean isRead = false;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @Column(name = "chat_room_id", length = 100)
    private String chatRoomId; // 채팅방 ID (채팅 알림용)

    @Column(name = "unread_count", columnDefinition = "int default 0")
    private Integer unreadCount = 0; // 읽지 않은 메시지 개수

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt; // 예약 발송 시간

    @Column(name = "sent_at")
    private LocalDateTime sentAt; // 실제 발송 시간

    @PrePersist
    public void generateId() {
        if (this.notificationId == null) {
            this.notificationId = java.util.UUID.randomUUID().toString();
        }
    }
}
