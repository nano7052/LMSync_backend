package com.jakdang.labs.api.youngjae.service;

import com.jakdang.labs.api.youngjae.dto.CreateNotificationDTO;
import com.jakdang.labs.api.youngjae.dto.NotificationDTO;
import com.jakdang.labs.api.youngjae.repository.NotificationRepository;
import com.jakdang.labs.entity.NotificationEntity;
import com.jakdang.labs.entity.NotificationType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class NotificationService {

    private final NotificationRepository notificationRepository;

    /**
     * 알림 생성 (배치 처리용)
     */
    public void createNotification(CreateNotificationDTO dto) {
        try {
            List<NotificationEntity> notifications = dto.getReceiverIds().stream()
                .map(receiverId -> NotificationEntity.builder()
                    .receiverId(receiverId)
                    .senderId(dto.getSenderId())
                    .notificationType(dto.getNotificationType())
                    .title(dto.getTitle())
                    .content(dto.getContent())
                    .relatedId(dto.getRelatedId())
                    .relatedType(dto.getRelatedType())
                    .chatRoomId(dto.getChatRoomId())
                    .unreadCount(dto.getUnreadCount() != null ? dto.getUnreadCount() : 0)
                    .scheduledAt(dto.getScheduledAt())
                    .build())
                .collect(Collectors.toList());

            notificationRepository.saveAll(notifications);
            log.info("{}개의 알림이 생성되었습니다.", notifications.size());
        } catch (Exception e) {
            log.error("알림 생성 중 오류 발생", e);
            throw new RuntimeException("알림 생성에 실패했습니다.", e);
        }
    }

    /**
     * 30초마다 대기 중인 알림을 배치로 처리
     */
    @Scheduled(fixedDelay = 30000) // 30초마다 실행
    public void processBatchNotifications() {
        log.info("배치 알림 처리 시작");
        
        try {
            // 예약 발송할 알림 조회
            List<NotificationEntity> scheduledNotifications = 
                notificationRepository.findScheduledNotifications(LocalDateTime.now());
            
            if (scheduledNotifications.isEmpty()) {
                log.debug("처리할 알림이 없습니다.");
                return;
            }
            
            log.info("{}개의 예약된 알림을 처리합니다.", scheduledNotifications.size());
            
            // 사용자별로 알림 그룹화
            Map<String, List<NotificationEntity>> groupedNotifications = 
                scheduledNotifications.stream()
                    .collect(Collectors.groupingBy(NotificationEntity::getReceiverId));
            
            // 각 사용자에게 통합된 알림 전송
            groupedNotifications.forEach(this::sendBatchedNotificationToUser);
            
            // 전송 완료된 알림 업데이트
            scheduledNotifications.forEach(notification -> 
                notification.setSentAt(LocalDateTime.now()));
            notificationRepository.saveAll(scheduledNotifications);
            
            log.info("배치 알림 처리 완료: {}개 전송", scheduledNotifications.size());
            
        } catch (Exception e) {
            log.error("배치 알림 처리 중 오류 발생", e);
        }
    }

    /**
     * 사용자별로 통합된 알림 전송
     */
    private void sendBatchedNotificationToUser(String userId, List<NotificationEntity> notifications) {
        try {
            if (notifications.size() == 1) {
                // 단일 알림인 경우
                log.info("사용자 {}에게 단일 알림 전송: {}", userId, notifications.get(0).getTitle());
            } else {
                // 여러 알림인 경우 통합하여 전송
                sendUnifiedNotification(userId, notifications);
            }
        } catch (Exception e) {
            log.error("사용자 {}에게 알림 전송 실패", userId, e);
        }
    }

    /**
     * 여러 알림을 통합하여 전송
     */
    private void sendUnifiedNotification(String userId, List<NotificationEntity> notifications) {
        // 알림 타입별로 그룹화
        Map<NotificationType, List<NotificationEntity>> typeGroups = notifications.stream()
            .collect(Collectors.groupingBy(NotificationEntity::getNotificationType));
        
        typeGroups.forEach((type, typeNotifications) -> {
            if (typeNotifications.size() == 1) {
                // 같은 타입이 하나인 경우
                log.info("사용자 {}에게 {} 알림 전송: {}", userId, type, typeNotifications.get(0).getTitle());
            } else {
                // 같은 타입이 여러 개인 경우 통합
                log.info("사용자 {}에게 {} 알림 {}개 통합 전송", userId, type, typeNotifications.size());
            }
        });
    }

    /**
     * 사용자의 알림 목록 조회
     */
    @Transactional(readOnly = true)
    public List<NotificationDTO> getUserNotifications(String userId, int page, int size) {
        try {
            Pageable pageable = PageRequest.of(page, size);
            Page<NotificationEntity> notificationPage = notificationRepository.findByReceiverIdOrderByCreatedAtDesc(userId, pageable);
            
            return notificationPage.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        } catch (Exception e) {
            log.error("알림 목록 조회 중 오류 발생", e);
            throw new RuntimeException("알림 목록 조회에 실패했습니다.", e);
        }
    }

    /**
     * 알림 읽음 처리
     */
    public void markAsRead(String notificationId, String userId) {
        try {
            NotificationEntity notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("알림을 찾을 수 없습니다."));

            if (!notification.getReceiverId().equals(userId)) {
                throw new RuntimeException("해당 알림에 대한 권한이 없습니다.");
            }

            notification.setIsRead(true);
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
            
            log.info("알림 읽음 처리 완료: {}", notificationId);
        } catch (Exception e) {
            log.error("알림 읽음 처리 중 오류 발생", e);
            throw new RuntimeException("알림 읽음 처리에 실패했습니다.", e);
        }
    }

    /**
     * 모든 알림 읽음 처리
     */
    public void markAllAsRead(String userId) {
        try {
            // 사용자의 모든 읽지 않은 알림 조회
            List<NotificationEntity> unreadNotifications = notificationRepository.findByReceiverIdAndIsReadFalse(userId);
            
            if (unreadNotifications.isEmpty()) {
                log.info("사용자 {}의 읽지 않은 알림이 없습니다.", userId);
                return;
            }

            // 모든 알림을 읽음 처리
            unreadNotifications.forEach(notification -> {
                notification.setIsRead(true);
                notification.setReadAt(LocalDateTime.now());
            });

            notificationRepository.saveAll(unreadNotifications);
            log.info("사용자 {}의 {}개 알림을 읽음 처리했습니다.", userId, unreadNotifications.size());
        } catch (Exception e) {
            log.error("모든 알림 읽음 처리 중 오류 발생", e);
            throw new RuntimeException("모든 알림 읽음 처리에 실패했습니다.", e);
        }
    }

    /**
     * 읽지 않은 알림 개수 조회
     */
    @Transactional(readOnly = true)
    public long getUnreadCount(String userId) {
        try {
            return notificationRepository.countByReceiverIdAndIsReadFalse(userId);
        } catch (Exception e) {
            log.error("읽지 않은 알림 개수 조회 중 오류 발생", e);
            throw new RuntimeException("읽지 않은 알림 개수 조회에 실패했습니다.", e);
        }
    }

    /**
     * 채팅 알림 읽음 처리
     */
    public void markChatAsRead(String chatRoomId, String userId) {
        try {
            List<NotificationEntity> chatNotifications = 
                notificationRepository.findByChatRoomIdAndReceiverIdAndIsReadFalse(chatRoomId, userId);
            
            chatNotifications.forEach(notification -> {
                notification.setIsRead(true);
                notification.setReadAt(LocalDateTime.now());
                notification.setUnreadCount(0);
            });
            
            notificationRepository.saveAll(chatNotifications);
            log.info("채팅방 {}의 알림을 읽음 처리했습니다.", chatRoomId);
        } catch (Exception e) {
            log.error("채팅 알림 읽음 처리 중 오류 발생", e);
            throw new RuntimeException("채팅 알림 읽음 처리에 실패했습니다.", e);
        }
    }

    /**
     * Entity를 DTO로 변환
     */
    private NotificationDTO convertToDTO(NotificationEntity entity) {
        return NotificationDTO.builder()
            .notificationId(entity.getNotificationId())
            .receiverId(entity.getReceiverId())
            .senderId(entity.getSenderId())
            .notificationType(entity.getNotificationType())
            .title(entity.getTitle())
            .content(entity.getContent())
            .relatedId(entity.getRelatedId())
            .relatedType(entity.getRelatedType())
            .isRead(entity.getIsRead())
            .readAt(entity.getReadAt())
            .chatRoomId(entity.getChatRoomId())
            .unreadCount(entity.getUnreadCount())
            .scheduledAt(entity.getScheduledAt())
            .sentAt(entity.getSentAt())
            .createdAt(entity.getCreatedAt() != null ? entity.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toLocalDateTime() : null)
            .build();
    }
}
