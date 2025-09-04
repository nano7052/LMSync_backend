package com.jakdang.labs.api.jaegyeom.notice.service;

import com.jakdang.labs.api.jaegyeom.notice.dto.CreateNoticeDto;
import com.jakdang.labs.api.jaegyeom.notice.dto.NoticeDto;
import com.jakdang.labs.api.jaegyeom.notice.dto.UpdateNoticeDto;
import com.jakdang.labs.api.jaegyeom.notice.entity.NoticeEntity;
import com.jakdang.labs.api.jaegyeom.notice.repository.NoticeRepository;
import com.jakdang.labs.api.youngjae.dto.CreateNotificationDTO;
import com.jakdang.labs.api.youngjae.service.NotificationService;
import com.jakdang.labs.entity.NotificationType;
import com.jakdang.labs.entity.MemberEntity;
import com.jakdang.labs.api.jaegyeom.registration.repository.PeopleRegisterRepository;
import com.jakdang.labs.api.lnuyasha.repository.KyMemberRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class NoticeService {

    private final NoticeRepository noticeRepository;
    private final NotificationService notificationService;
    private final PeopleRegisterRepository peopleRegisterRepository;
    private final KyMemberRepository kyMemberRepository;

    // 공지사항 목록 조회
    @Transactional(readOnly = true)
    public List<NoticeDto> getAllNotices(String educationId) {
        List<NoticeEntity> notices = noticeRepository.findByEducationIdOrderByCreatedAtDesc(educationId);
        return notices.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    // 공지사항 생성
    @Transactional
    public NoticeDto createNotice(CreateNoticeDto createNoticeDto, String createdBy) {
        NoticeEntity notice = NoticeEntity.builder()
                .title(createNoticeDto.getTitle())
                .content(createNoticeDto.getContent())
                .imageUrl(createNoticeDto.getImageUrl())
                .isActive(createNoticeDto.isActive()) // boolean -> TINYINT(1)로 자동 변환
                .createdBy(createdBy)
                .educationId(createNoticeDto.getEducationId())
                .build();

        NoticeEntity savedNotice = noticeRepository.save(notice);
        
        // 공지사항이 활성화된 상태로 생성되면 알림 생성
        if (Boolean.TRUE.equals(savedNotice.getIsActive())) {
            createNoticeNotification(savedNotice, createdBy);
        }
        
        return convertToDto(savedNotice);
    }

    // 공지사항 수정
    @Transactional
    public NoticeDto updateNotice(String id, UpdateNoticeDto updateNoticeDto, String updatedBy) {
        NoticeEntity notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("공지사항을 찾을 수 없습니다. ID: " + id));

        // 이전 상태 저장
        Boolean previousIsActive = notice.getIsActive();
        log.info("공지사항 수정 시작 - ID: {}, 이전 상태: {}, 새로운 상태: {}", id, previousIsActive, updateNoticeDto.isActive());

        notice.setTitle(updateNoticeDto.getTitle());
        notice.setContent(updateNoticeDto.getContent());
        notice.setImageUrl(updateNoticeDto.getImageUrl());
        notice.setIsActive(updateNoticeDto.isActive()); // boolean -> TINYINT(1)로 자동 변환
        notice.setUpdatedBy(updatedBy);
        notice.setEducationId(updateNoticeDto.getEducationId()); // educationId 설정

        NoticeEntity updatedNotice = noticeRepository.save(notice);
        
        // 비공개에서 공개로 변경되었을 때만 알림 생성
        boolean shouldCreateNotification = !Boolean.TRUE.equals(previousIsActive) && Boolean.TRUE.equals(updatedNotice.getIsActive());
        log.info("알림 생성 조건 확인 - 이전: {}, 현재: {}, 알림생성여부: {}", previousIsActive, updatedNotice.getIsActive(), shouldCreateNotification);
        
        if (shouldCreateNotification) {
            log.info("공지사항 비공개→공개 변경 감지, 알림 생성 시작");
            createNoticeNotification(updatedNotice, updatedBy);
        } else {
            log.info("알림 생성 조건 불만족으로 알림 생성하지 않음");
        }
        
        return convertToDto(updatedNotice);
    }

    // 공지사항 삭제
    @Transactional
    public void deleteNotice(String id) {
        if (!noticeRepository.existsById(id)) {
            throw new RuntimeException("공지사항을 찾을 수 없습니다. ID: " + id);
        }
        noticeRepository.deleteById(id);
    }

    // 공지사항 활성화/비활성화 토글
    @Transactional
    public NoticeDto toggleNoticeActive(String id, Boolean desiredState, String updatedBy) {
        NoticeEntity notice = noticeRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("공지사항을 찾을 수 없습니다. ID: " + id));

        // 이전 상태 저장
        Boolean previousIsActive = notice.getIsActive();
        log.info("공지사항 토글 시작 - ID: {}, 이전 상태: {}, 새로운 상태: {}, 수정자: {}", id, previousIsActive, desiredState, updatedBy);

        if (desiredState != null) {
            notice.setIsActive(desiredState);
        } else {
            notice.setIsActive(!Boolean.TRUE.equals(notice.getIsActive()));
        }

        // 수정자 정보 설정
        if (updatedBy != null) {
            notice.setUpdatedBy(updatedBy);
        }

        NoticeEntity updatedNotice = noticeRepository.save(notice);
        
        // 비공개에서 공개로 변경되었을 때만 알림 생성
        if (!Boolean.TRUE.equals(previousIsActive) && Boolean.TRUE.equals(updatedNotice.getIsActive())) {
            log.info("공지사항 비공개→공개 변경 감지, 알림 생성 시작");
            createNoticeNotification(updatedNotice, updatedBy != null ? updatedBy : updatedNotice.getCreatedBy());
        } else {
            log.info("알림 생성 조건 불만족으로 알림 생성하지 않음");
        }
        
        return convertToDto(updatedNotice);
    }

    // 기존 메서드 오버로드 (하위 호환성 유지)
    @Transactional
    public NoticeDto toggleNoticeActive(String id, Boolean desiredState) {
        return toggleNoticeActive(id, desiredState, null);
    }

    /**
     * 공지사항 알림 생성 (같은 학원 사용자에게만)
     */
    private void createNoticeNotification(NoticeEntity notice, String createdBy) {
        try {
            log.info("공지사항 알림 생성 시작 - noticeId: {}, title: {}, createdBy: {}", notice.getNoticeId(), notice.getTitle(), createdBy);
            
            String educationId = notice.getEducationId();
            log.info("공지사항 educationId: {}", educationId);
            
            if (educationId == null || educationId.trim().isEmpty()) {
                log.warn("공지사항의 educationId가 없어 알림을 생성할 수 없습니다. noticeId: {}", notice.getNoticeId());
                return;
            }

            // 같은 학원의 사용자 ID 목록 가져오기
            List<String> sameEducationUserIds = getSameEducationUserIds(educationId);
            log.info("학원 {}에서 조회된 사용자 수: {}", educationId, sameEducationUserIds.size());
            
            if (sameEducationUserIds.isEmpty()) {
                log.warn("학원 {}에 속한 사용자가 없어 알림을 생성할 수 없습니다.", educationId);
                return;
            }

            CreateNotificationDTO notificationDTO = CreateNotificationDTO.builder()
                .receiverIds(sameEducationUserIds)
                .senderId(createdBy)
                .notificationType(NotificationType.NOTICE_PUBLISHED)
                .title("새로운 공지사항이 등록되었습니다")
                .content("[" + notice.getTitle() + "] 공지사항이 등록되었습니다.")
                .relatedId(notice.getNoticeId())
                .relatedType("NOTICE")
                .build();

            log.info("알림 DTO 생성 완료 - 수신자: {}명, 타입: {}", sameEducationUserIds.size(), NotificationType.NOTICE_PUBLISHED);
            
            notificationService.createNotification(notificationDTO);
            log.info("공지사항 '{}'에 대한 알림을 학원 {}의 {}명 사용자에게 생성했습니다.", notice.getTitle(), educationId, sameEducationUserIds.size());
            
        } catch (Exception e) {
            log.error("공지사항 알림 생성 중 오류 발생: {}", e.getMessage(), e);
        }
    }

    /**
     * 같은 학원의 사용자 ID 목록 조회
     */
    private List<String> getSameEducationUserIds(String educationId) {
        try {
            log.info("학원 {}의 사용자 목록 조회 시작", educationId);
            
            List<MemberEntity> members = peopleRegisterRepository.findByEducationId(educationId);
            log.info("학원 {}에서 조회된 MemberEntity 수: {}", educationId, members.size());
            
            List<String> userIds = members.stream()
                .map(MemberEntity::getId)  // MemberEntity의 id 필드 (users 테이블의 id와 매칭)
                .filter(id -> id != null && !id.trim().isEmpty())
                .collect(Collectors.toList());
            
            log.info("학원 {}에서 추출된 사용자 ID 수: {}", educationId, userIds.size());
            
            // 처음 몇 개의 사용자 ID 로그 출력 (디버깅용)
            if (!userIds.isEmpty()) {
                log.info("사용자 ID 샘플: {}", userIds.subList(0, Math.min(3, userIds.size())));
            }
            
            return userIds;
        } catch (Exception e) {
            log.error("학원 {}의 사용자 목록 조회 중 오류 발생: {}", educationId, e.getMessage(), e);
            return List.of();
        }
    }

    // Entity를 DTO로 변환
    private NoticeDto convertToDto(NoticeEntity entity) {
        NoticeDto dto = NoticeDto.builder()
                .id(entity.getNoticeId())
                .title(entity.getTitle())
                .content(entity.getContent())
                .imageUrl(entity.getImageUrl())
                .isActive(Boolean.TRUE.equals(entity.getIsActive()) ? 1 : 0) // TINYINT(1) -> boolean으로 안전하게 변환
                .createdAt(entity.getCreatedAt())
                .createdBy(convertUserIdToName(entity.getCreatedBy()))
                .updatedAt(entity.getUpdatedAt())
                .updatedBy(convertUserIdToName(entity.getUpdatedBy()))
                .educationId(entity.getEducationId())
                .build();
        
        return dto;
    }

    /**
     * 사용자 ID를 이름으로 변환
     */
    private String convertUserIdToName(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return null;
        }
        
        try {
            // MemberEntity에서 사용자 이름 조회 (id 필드로)
            List<MemberEntity> members = kyMemberRepository.findByIdColumn(userId);
            if (!members.isEmpty()) {
                return members.get(0).getMemberName();
            }
            
            // memberId로도 조회 시도
            List<MemberEntity> membersByMemberId = kyMemberRepository.findByMemberId(userId);
            if (!membersByMemberId.isEmpty()) {
                return membersByMemberId.get(0).getMemberName();
            }
            
            // 찾지 못하면 원본 ID 반환
            return userId;
        } catch (Exception e) {
            log.warn("사용자 ID {}를 이름으로 변환하는 중 오류 발생: {}", userId, e.getMessage());
            return userId;
        }
    }
}