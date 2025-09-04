package com.jakdang.labs.api.youngjae.controller;

import com.jakdang.labs.api.youngjae.dto.CreateNotificationDTO;
import com.jakdang.labs.api.youngjae.dto.NotificationDTO;
import com.jakdang.labs.api.youngjae.service.NotificationService;
import com.jakdang.labs.api.auth.dto.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
@Slf4j
public class NotificationController {

    private final NotificationService notificationService;

    /**
     * 알림 생성
     */
    @PostMapping
    public ResponseEntity<String> createNotification(@RequestBody CreateNotificationDTO dto) {
        try {
            notificationService.createNotification(dto);
            return ResponseEntity.ok("알림이 성공적으로 생성되었습니다.");
        } catch (Exception e) {
            log.error("알림 생성 중 오류 발생", e);
            return ResponseEntity.badRequest().body("알림 생성에 실패했습니다: " + e.getMessage());
        }
    }

    /**
     * 사용자의 알림 목록 조회
     */
    @GetMapping
    public ResponseEntity<List<NotificationDTO>> getUserNotifications(
            @AuthenticationPrincipal CustomUserDetails userDetails,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        try {
            if (userDetails == null) {
                log.error("사용자 인증 정보가 없습니다.");
                return ResponseEntity.badRequest().build();
            }
            
            String userId = userDetails.getUserId();
            log.info("알림 목록 조회 요청 - userId: {}, page: {}, size: {}", userId, page, size);
            
            List<NotificationDTO> notifications = notificationService.getUserNotifications(userId, page, size);
            log.info("알림 목록 조회 완료 - 조회된 알림 수: {}", notifications.size());
            
            return ResponseEntity.ok(notifications);
        } catch (Exception e) {
            log.error("알림 목록 조회 중 오류 발생", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 알림 읽음 처리
     */
    @RequestMapping(value = "/{notificationId}/read", method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<String> markAsRead(
            @PathVariable String notificationId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            if (userDetails == null) {
                log.error("사용자 인증 정보가 없습니다.");
                return ResponseEntity.badRequest().body("인증 정보가 없습니다.");
            }
            
            String userId = userDetails.getUserId();
            log.info("알림 읽음 처리 요청 - notificationId: {}, userId: {}", notificationId, userId);
            
            notificationService.markAsRead(notificationId, userId);
            return ResponseEntity.ok("알림을 읽음 처리했습니다.");
        } catch (Exception e) {
            log.error("알림 읽음 처리 중 오류 발생", e);
            return ResponseEntity.badRequest().body("알림 읽음 처리에 실패했습니다: " + e.getMessage());
        }
    }

    /**
     * 모든 알림 읽음 처리
     */
    @RequestMapping(value = "/read-all", method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<String> markAllAsRead(@AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            if (userDetails == null) {
                log.error("사용자 인증 정보가 없습니다.");
                return ResponseEntity.badRequest().body("인증 정보가 없습니다.");
            }
            
            String userId = userDetails.getUserId();
            log.info("모든 알림 읽음 처리 요청 - userId: {}", userId);
            
            notificationService.markAllAsRead(userId);
            return ResponseEntity.ok("모든 알림을 읽음 처리했습니다.");
        } catch (Exception e) {
            log.error("모든 알림 읽음 처리 중 오류 발생", e);
            return ResponseEntity.badRequest().body("모든 알림 읽음 처리에 실패했습니다: " + e.getMessage());
        }
    }

    /**
     * 읽지 않은 알림 개수 조회
     */
    @GetMapping("/unread-count")
    public ResponseEntity<Long> getUnreadCount(@AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            if (userDetails == null) {
                log.error("사용자 인증 정보가 없습니다.");
                return ResponseEntity.badRequest().build();
            }
            
            String userId = userDetails.getUserId();
            log.info("읽지 않은 알림 개수 조회 요청 - userId: {}", userId);
            
            long count = notificationService.getUnreadCount(userId);
            log.info("읽지 않은 알림 개수: {}", count);
            
            return ResponseEntity.ok(count);
        } catch (Exception e) {
            log.error("읽지 않은 알림 개수 조회 중 오류 발생", e);
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * 채팅 알림 읽음 처리
     */
    @RequestMapping(value = "/chat/{chatRoomId}/read", method = {RequestMethod.PUT, RequestMethod.POST})
    public ResponseEntity<String> markChatAsRead(
            @PathVariable String chatRoomId,
            @AuthenticationPrincipal CustomUserDetails userDetails) {
        try {
            if (userDetails == null) {
                log.error("사용자 인증 정보가 없습니다.");
                return ResponseEntity.badRequest().body("인증 정보가 없습니다.");
            }
            
            String userId = userDetails.getUserId();
            log.info("채팅 알림 읽음 처리 요청 - chatRoomId: {}, userId: {}", chatRoomId, userId);
            
            notificationService.markChatAsRead(chatRoomId, userId);
            return ResponseEntity.ok("채팅 알림을 읽음 처리했습니다.");
        } catch (Exception e) {
            log.error("채팅 알림 읽음 처리 중 오류 발생", e);
            return ResponseEntity.badRequest().body("채팅 알림 읽음 처리에 실패했습니다: " + e.getMessage());
        }
    }
}
