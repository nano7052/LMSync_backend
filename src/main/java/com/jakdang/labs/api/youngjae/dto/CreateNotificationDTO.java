package com.jakdang.labs.api.youngjae.dto;

import com.jakdang.labs.entity.NotificationType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreateNotificationDTO {
    private List<String> receiverIds; // 수신자 ID 목록
    private String senderId; // 발신자 ID
    private NotificationType notificationType;
    private String title;
    private String content;
    private String relatedId;
    private String relatedType;
    private String chatRoomId; // 채팅방 ID (채팅 알림용)
    private Integer unreadCount; // 읽지 않은 메시지 개수
    private LocalDateTime scheduledAt; // 예약 발송 시간 (null이면 즉시 발송)
}
