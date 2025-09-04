package com.jakdang.labs.api.chanwook.controller;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Collectors;
import com.jakdang.labs.api.chanwook.service.MemberManagementService;
import com.jakdang.labs.api.auth.dto.CustomUserDetails;
import java.util.ArrayList;

// 직원용 회원원 관리 컨트롤러

@RestController
@RequestMapping("/api/members")
@Slf4j
@RequiredArgsConstructor
public class MemberManagementController {

    private final MemberManagementService memberManagementService;

    // 현재 로그인한 사용자의 userId 가져오기
    private String getCurrentUserId() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof CustomUserDetails) {
                    CustomUserDetails userDetails = (CustomUserDetails) principal;
                    return userDetails.getUserId();
                }
            }
        } catch (Exception e) {
            log.error("현재 로그인한 사용자 정보 추출 실패: {}", e.getMessage());
        }
        return null;
    }

    // 현재 로그인한 사용자의 역할 가져오기
    private String getCurrentUserRole() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()) {
                Object principal = authentication.getPrincipal();
                if (principal instanceof CustomUserDetails) {
                    CustomUserDetails userDetails = (CustomUserDetails) principal;
                    return userDetails.getUserEntity().getRole().toString();
                }
            }
        } catch (Exception e) {
            log.error("현재 로그인한 사용자 역할 추출 실패: {}", e.getMessage());
        }
        return null;
    }

    // 직원 - 1 - 전체 회원 목록 조회
    @GetMapping
    public ResponseEntity<Map<String, Object>> getMemberList(@RequestParam Map<String, String> params) {
        try {
            List<Map<String, Object>> members = memberManagementService.getAllMembers(params);
            
            // 역할별 통계 계산
            Map<String, Long> roleStats = members.stream()
                .collect(Collectors.groupingBy(
                    member -> (String) member.get("memberRole"),
                    Collectors.counting()
                ));
            
            Map<String, Object> response = new HashMap<>();
            response.put("members", members);
            response.put("totalCount", members.size());
            response.put("roleStats", roleStats);
            
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // 직원 - 2 - 특정 회원 상세 정보 조회
    @GetMapping("/detail/{userId}")
    public ResponseEntity<Map<String, Object>> getMemberDetail(
            @PathVariable String userId,
            @RequestParam(required = false) String currentUserId) {
        
        // undefined 체크 추가
        if (userId == null || userId.isEmpty() || "undefined".equals(userId)) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "회원 ID가 제공되지 않았습니다. 올바른 회원 ID를 입력해주세요.");
            errorResponse.put("message", "userId parameter is required");
            errorResponse.put("userId", userId);
            errorResponse.put("currentUserId", currentUserId);
            errorResponse.put("status", "BAD_REQUEST");
            return ResponseEntity.badRequest().body(errorResponse);
        }
        
        try {
            Map<String, Object> memberDetail = memberManagementService.getMemberDetail(userId);
            
            return ResponseEntity.ok(memberDetail);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("error", "회원 정보 조회 중 오류가 발생했습니다: " + e.getMessage());
            errorResponse.put("userId", userId);
            errorResponse.put("currentUserId", currentUserId);
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    // 직원 - 3 - 회원 정보 수정
    @PutMapping("/update/{userId}")
    public ResponseEntity<Map<String, Object>> updateMember(
            @PathVariable String userId,
            @RequestBody Map<String, Object> memberData) {
        try {
            Map<String, Object> updatedMember = memberManagementService.updateMember(userId, memberData);
            
            return ResponseEntity.ok(updatedMember);
        } catch (Exception e) {
            return ResponseEntity.badRequest().build();
            }
        }

    // 직원 - 4 - 학생의 추가 수강 신청 가능 과정 목록 조회
    @GetMapping("/checkcourse")
    public ResponseEntity<Map<String, Object>> getAvailableCourses(@RequestParam String userId) {
        
        if (userId == null || userId.isEmpty() || "undefined".equals(userId)) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "사용자 ID가 제공되지 않았습니다.");
            errorResponse.put("userId", userId);
            return ResponseEntity.badRequest().body(errorResponse);
        }
        
        try {
            Map<String, Object> availableCourses = memberManagementService.getAvailableCourses(userId);
            
            return ResponseEntity.ok(availableCourses);
        } catch (Exception e) {
            
            // 에러가 발생해도 기본 응답 제공
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "수강 신청 가능 과정 목록 조회 중 오류가 발생했습니다: " + e.getMessage());
            errorResponse.put("userId", userId);
            errorResponse.put("availableCourses", new ArrayList<>());
            errorResponse.put("courseCount", 0);
            errorResponse.put("existingCourseCount", 0);
            errorResponse.put("educationId", null);
            errorResponse.put("error", e.getMessage());
            
            return ResponseEntity.ok(errorResponse); // 200 상태코드로 반환하여 프론트엔드에서 처리 가능하도록 함
        }
    }

    // 직원 - 5 - 학생의 추가 과정 신청
    @PostMapping("/addcourse")
    public ResponseEntity<Map<String, Object>> registerCourse(@RequestBody Object courseData) {

        try {
            Map<String, Object> courseDataMap;

            // 배열인 경우 첫 번째 요소 사용
            if (courseData instanceof List) {
                List<?> courseDataList = (List<?>) courseData;

                if (courseDataList.isEmpty()) {

                    Map<String, Object> errorResponse = new HashMap<>();
                    errorResponse.put("success", false);
                    errorResponse.put("message", "과정 데이터가 비어있습니다.");
                    return ResponseEntity.badRequest().body(errorResponse);
                }
                
                for (int i = 0; i < courseDataList.size(); i++) {
                    Object element = courseDataList.get(i);
                    if (element instanceof Map) {
                        Map<String, Object> elementMap = (Map<String, Object>) element;
                        for (Map.Entry<String, Object> entry : elementMap.entrySet()) {
                        }
                    }
                }
                
                courseDataMap = (Map<String, Object>) courseDataList.get(0);
            } else if (courseData instanceof Map) {
                courseDataMap = (Map<String, Object>) courseData;
            } else {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "지원하지 않는 데이터 형식입니다.");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // 필수 파라미터 검증
            String targetUserId = (String) courseDataMap.get("userId");
            String courseId = (String) courseDataMap.get("courseId");
            
            if (targetUserId == null || targetUserId.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "사용자 ID가 누락되었습니다.");
                return ResponseEntity.badRequest().body(errorResponse);
            }
            
            if (courseId == null || courseId.isEmpty()) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "과정 ID가 누락되었습니다.");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            // 현재 로그인한 사용자 정보 가져오기
            String currentUserId = getCurrentUserId();
            if (currentUserId == null) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("message", "인증 정보를 확인할 수 없습니다.");
                return ResponseEntity.badRequest().body(errorResponse);
            }

            if (!currentUserId.equals(targetUserId)) {
                // 현재 사용자의 역할 확인
                String currentUserRole = getCurrentUserRole();
                
                // 직원 역할인 경우에만 다른 사용자의 과정 신청 허용
                if (currentUserRole == null || 
                    (!currentUserRole.equals("ROLE_DIRECTOR") && 
                     !currentUserRole.equals("ROLE_STAFF") && 
                     !currentUserRole.equals("ROLE_INSTRUCTOR"))) {
                    Map<String, Object> errorResponse = new HashMap<>();
                    errorResponse.put("success", false);
                    errorResponse.put("message", "다른 사용자의 과정을 신청할 권한이 없습니다.");
                    return ResponseEntity.badRequest().body(errorResponse);
                }
                
            }
            
            Map<String, Object> result = memberManagementService.registerCourse(courseDataMap);
            
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("message", "과정 신청 중 오류가 발생했습니다: " + e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

}
