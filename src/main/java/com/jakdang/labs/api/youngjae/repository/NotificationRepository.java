package com.jakdang.labs.api.youngjae.repository;

import com.jakdang.labs.entity.NotificationEntity;
import com.jakdang.labs.entity.NotificationType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface NotificationRepository extends JpaRepository<NotificationEntity, String> {
    
    // 사용자의 알림 목록 조회 (최신순)
    Page<NotificationEntity> findByReceiverIdOrderByCreatedAtDesc(String receiverId, Pageable pageable);
    
    // 사용자의 읽지 않은 알림 개수
    long countByReceiverIdAndIsReadFalse(String receiverId);
    
    // 사용자의 모든 읽지 않은 알림 조회
    List<NotificationEntity> findByReceiverIdAndIsReadFalse(String receiverId);
    
    // 사용자의 특정 타입 알림 조회
    List<NotificationEntity> findByReceiverIdAndNotificationType(String receiverId, NotificationType notificationType);
    
    // 예약 발송할 알림 조회
    @Query("SELECT n FROM NotificationEntity n WHERE n.scheduledAt <= :now AND n.sentAt IS NULL")
    List<NotificationEntity> findScheduledNotifications(@Param("now") LocalDateTime now);
    
    // 관련 엔티티의 알림 조회
    List<NotificationEntity> findByRelatedIdAndRelatedType(String relatedId, String relatedType);
    
    // 특정 기간 내 알림 조회
    @Query("SELECT n FROM NotificationEntity n WHERE n.receiverId = :receiverId AND n.createdAt BETWEEN :startDate AND :endDate")
    List<NotificationEntity> findByReceiverIdAndDateRange(
        @Param("receiverId") String receiverId,
        @Param("startDate") LocalDateTime startDate,
        @Param("endDate") LocalDateTime endDate
    );
    
    // 사용자의 읽지 않은 특정 타입 알림 조회
    List<NotificationEntity> findByReceiverIdAndNotificationTypeAndIsReadFalse(String receiverId, NotificationType notificationType);
    
    // 채팅방의 읽지 않은 알림 조회
    List<NotificationEntity> findByChatRoomIdAndReceiverIdAndIsReadFalse(String chatRoomId, String receiverId);
}
