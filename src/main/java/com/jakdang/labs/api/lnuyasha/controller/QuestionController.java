package com.jakdang.labs.api.lnuyasha.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.jakdang.labs.api.lnuyasha.dto.*;
import com.jakdang.labs.api.lnuyasha.service.*;
import com.jakdang.labs.api.lnuyasha.repository.QuestionRepository;
import com.jakdang.labs.api.youngjae.dto.ResponseDTO;
import com.jakdang.labs.security.jwt.utils.JwtUtil;
import com.jakdang.labs.entity.QuestionEntity;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class QuestionController {
    
    private final QuestionBankService questionBankService;
    private final SubjectDetailService subjectDetailService;
    private final MemberService memberService;
    private final JwtUtil jwtUtil;
    private final QuestionRepository questionRepository;

    // 세부과목 테이블에서 세부과목 이름이랑 세부과목 아이디 등 모든 값 조회 (과목명 포함) + 해당 세부과목의 문제 목록
    @GetMapping("/subdetail")
    public ResponseDTO<List<SubDetailWithQuestionsDTO>> getSubDetailListWithQuestions(
            @RequestParam(required = false) String userId,
            HttpServletRequest request) {
        try {
            String educationId;
            
            if (userId != null && !userId.trim().isEmpty()) {
                // userId로 직접 member 정보 조회
                MemberInfoDTO memberInfo = memberService.getMemberInfo(userId);
                if (memberInfo == null || memberInfo.getEducationId() == null) {
                    return ResponseDTO.createErrorResponse(400, "사용자 정보를 찾을 수 없습니다.");
                }
                educationId = memberInfo.getEducationId();
            } else {
                // JWT 토큰에서 이메일 추출
                String email = extractEmailFromToken(request);
                MemberInfoDTO memberInfo = memberService.getMemberInfoByEmail(email);
                if (memberInfo == null || memberInfo.getEducationId() == null) {
                    return ResponseDTO.createErrorResponse(400, "사용자 정보를 찾을 수 없습니다.");
                }
                educationId = memberInfo.getEducationId();
            }
            
            List<SubDetailWithQuestionsDTO> subDetailList = subjectDetailService.getSubDetailListWithQuestions(educationId);
            return ResponseDTO.createSuccessResponse("세부과목 및 문제 목록 조회가 완료되었습니다.", subDetailList);
        } catch (Exception e) {
            log.error("세부과목 및 문제 목록 조회 중 에러 발생", e);
            return ResponseDTO.createErrorResponse(500, "세부과목 및 문제 목록 조회 실패: " + e.getMessage());
        }
    }

    // 과목별 세부과목 목록 조회 (그룹화된 구조)
    @GetMapping("/subjectList")
    public ResponseDTO<Map<String, SubjectGroupDTO>> getSubjectList(
            @RequestParam(required = false) String userId,
            HttpServletRequest request) {
        try {
            String educationId;
            
            if (userId != null && !userId.trim().isEmpty()) {
                // userId로 직접 member 정보 조회
                MemberInfoDTO memberInfo = memberService.getMemberInfo(userId);
                if (memberInfo == null || memberInfo.getEducationId() == null) {
                    return ResponseDTO.createErrorResponse(400, "사용자 정보를 찾을 수 없습니다.");
                }
                educationId = memberInfo.getEducationId();
            } else {
                // JWT 토큰에서 이메일 추출
                String email = extractEmailFromToken(request);
                MemberInfoDTO memberInfo = memberService.getMemberInfoByEmail(email);
                if (memberInfo == null || memberInfo.getEducationId() == null) {
                    return ResponseDTO.createErrorResponse(400, "사용자 정보를 찾을 수 없습니다.");
                }
                educationId = memberInfo.getEducationId();
            }
            
            Map<String, SubjectGroupDTO> subjectList = subjectDetailService.getSubjectList(educationId);
            return ResponseDTO.createSuccessResponse("과목별 세부과목 목록 조회가 완료되었습니다.", subjectList);
        } catch (Exception e) {
            log.error("과목별 세부과목 목록 조회 중 에러 발생", e);
            return ResponseDTO.createErrorResponse(500, "과목별 세부과목 목록 조회 실패: " + e.getMessage());
        }
    }
    
    /**
     * 문제 생성
     * 프론트엔드의 createQuestion API에 대응
     */
    @PostMapping("/create")
    public ResponseEntity<ResponseDTO<QuestionDTO>> createQuestion(
            HttpServletRequest request,
            @RequestBody QuestionCreateRequestDTO questionRequest) {
        
        try {
            if (questionRequest.getOptions() != null) {
                for (int i = 0; i < questionRequest.getOptions().size(); i++) {
                    var option = questionRequest.getOptions().get(i);
                }
            }
            
            // JWT 토큰에서 email 추출
            String email = extractEmailFromToken(request);
            if (email == null) {
                return ResponseEntity.badRequest()
                        .body(ResponseDTO.createErrorResponse(400, "JWT 토큰에서 이메일을 추출할 수 없습니다."));
            }
            
            // email로 member 정보 조회
            MemberInfoDTO memberInfo = memberService.getMemberInfoByEmail(email);
            if (memberInfo == null) {
                return ResponseEntity.badRequest()
                        .body(ResponseDTO.createErrorResponse(400, "해당 이메일로 등록된 회원 정보를 찾을 수 없습니다: " + email));
            }
            
            log.info("조회된 member 정보: memberId = {}, educationId = {}, memberRole = {}", 
                    memberInfo.getId(), memberInfo.getEducationId() == null ? "1" : memberInfo.getEducationId(), memberInfo.getMemberRole());
            
            // id를 request에 설정
            questionRequest.setInstructorId(memberInfo.getId());
            
            
            QuestionDTO createdQuestion = questionBankService.createQuestion(memberInfo.getId(), questionRequest);
            
            return ResponseEntity.ok(ResponseDTO.createSuccessResponse("문제가 성공적으로 생성되었습니다.", createdQuestion));
            
        } catch (Exception e) {
            log.error("문제 생성 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ResponseDTO.createErrorResponse(400, "문제 생성 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 쿠키에서 직접 memberId 추출
     */
    private String extractMemberIdFromCookie(HttpServletRequest request) {
        try {
            if (request.getCookies() != null) {
                for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
                    if ("memberId".equals(cookie.getName())) {
                        String memberId = cookie.getValue();
                        if (memberId != null && !memberId.isEmpty() && !memberId.equals("undefined")) {
                            return memberId;
                        }
                    }
                }
            }
            return null;
        } catch (Exception e) {
            log.error("쿠키에서 memberId 추출 중 오류: {}", e.getMessage(), e);
            return null;
        }
    }
    
    /**
     * JWT 토큰에서 email 추출
     */
    private String extractEmailFromToken(HttpServletRequest request) {
        // 쿠키에서 refresh 토큰 추출
        jakarta.servlet.http.Cookie[] cookies = request.getCookies();
        if (cookies != null) {
            for (jakarta.servlet.http.Cookie cookie : cookies) {
                if ("refresh".equals(cookie.getName())) {
                    String refreshToken = cookie.getValue();
                    return jwtUtil.getUserEmail(refreshToken);
                }
            }
        }
        
        // Authorization 헤더에서 토큰 추출
        String authHeader = request.getHeader("Authorization");
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            return jwtUtil.getUserEmail(token);
        }
        
        return null;
    }
    
    /**
     * 문제 수정
     * 프론트엔드 요구사항에 맞춰 구현
     * @param questionId 문제 ID (Path Parameter)
     * @param request 수정 요청 데이터
     * @return 수정된 문제 정보
     */
    @PostMapping("/{questionId}/update")
    public ResponseEntity<ResponseDTO<QuestionDTO>> updateQuestion(
            @PathVariable String questionId,
            @RequestBody Map<String, Object> request) {
        
        try {
            
            // RequestBody에서 데이터 추출 (프론트엔드 요구사항에 맞춰)
            String instructorId = (String) request.get("instructorId");
            String userId = (String) request.get("userId");
            
            // 권한 확인 (선택사항)
            if (instructorId != null) {
            }
            if (userId != null) {
            }
            
            // options 처리 (QuestionOptionDTO 형태로 오는 경우)
            List<String> optionsList = null;
            List<QuestionOptionDTO> questionOptionsList = null;
            Object optionsObj = request.get("options");
            if (optionsObj instanceof List) {
                List<?> options = (List<?>) optionsObj;
                if (!options.isEmpty() && options.get(0) instanceof Map) {
                    // QuestionOptionDTO 형태로 온 경우
                    questionOptionsList = options.stream()
                            .map(option -> {
                                if (option instanceof Map) {
                                    Map<?, ?> optionMap = (Map<?, ?>) option;
                                    return QuestionOptionDTO.builder()
                                            .optText((String) optionMap.get("optText"))
                                            .optIsCorrect((Integer) optionMap.get("optIsCorrect"))
                                            .build();
                                }
                                return null;
                            })
                            .filter(option -> option != null)
                            .collect(java.util.stream.Collectors.toList());
                } else {
                    // 이미 String 리스트인 경우
                    optionsList = options.stream()
                            .map(Object::toString)
                            .collect(java.util.stream.Collectors.toList());
                }
            }
            
            // QuestionUpdateRequestDTO로 변환 (프론트엔드 필드명 지원)
            QuestionUpdateRequestDTO updateRequest = QuestionUpdateRequestDTO.builder()
                    .questionId((String) request.get("questionId"))
                    .type((String) request.get("type"))
                    .question((String) request.get("question"))
                    .correctAnswer((String) request.get("correctAnswer"))
                    .codeLanguage((String) request.get("codeLanguage"))
                    .subject((String) request.get("subject"))
                    .options(optionsList)
                    .questionOptions(questionOptionsList)
                    .instructorId(instructorId)
                    // 기존 필드들도 지원 (하위 호환성)
                    .questionType((String) request.get("questionType"))
                    .questionText((String) request.get("questionText"))
                    .questionAnswer((String) request.get("questionAnswer"))
                    .explanation((String) request.get("explanation"))
                    .subDetailId((String) request.get("subDetailId"))
                    .points((Integer) request.get("points"))
                    .build();
            
            QuestionDTO updatedQuestion = questionBankService.updateQuestion(questionId, updateRequest);
            
            return ResponseEntity.ok(ResponseDTO.createSuccessResponse("문제가 성공적으로 수정되었습니다.", updatedQuestion));
            
        } catch (Exception e) {
            log.error("문제 수정 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ResponseDTO.createErrorResponse(400, "문제 수정 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }
    
   
    /**
     * 문제 상태 변경 (활성화/비활성화)
     * PATCH /api/questions/{questionId}/status
     * @param questionId 문제 ID
     * @param request 상태 변경 요청 정보
     * @return 상태 변경 결과
     */
    @PatchMapping("/{questionId}/status")
    public ResponseEntity<ResponseDTO<String>> updateQuestionStatus(
            @PathVariable String questionId,
            @RequestBody Map<String, Object> request) {
        
        try {
            // RequestBody에서 데이터 추출
            Object questionActiveObj = request.get("questionActive");
            
            Integer questionActive = null;
            if (questionActiveObj != null) {
                if (questionActiveObj instanceof Integer) {
                    questionActive = (Integer) questionActiveObj;
                } else if (questionActiveObj instanceof String) {
                    try {
                        questionActive = Integer.parseInt((String) questionActiveObj);
                    } catch (NumberFormatException e) {
                        log.error("questionActive 문자열을 숫자로 변환 실패: {}", questionActiveObj);
                    }
                } else if (questionActiveObj instanceof Number) {
                    questionActive = ((Number) questionActiveObj).intValue();
                }
            }
            
            String userId = (String) request.get("userId");
            
            // questionActive 검증 (기본값 설정)
            if (questionActive == null) {
                log.warn("questionActive가 null이므로 기본값 1(비활성화)로 설정합니다.");
                questionActive = 1; // 기본값: 비활성화
            }
            
            if (questionActive != 0 && questionActive != 1) {
                return ResponseEntity.badRequest()
                        .body(ResponseDTO.createErrorResponse(400, "questionActive는 0(활성화) 또는 1(비활성화)만 가능합니다."));
            }
            
            if (userId != null) {
                log.info("요청한 사용자 ID: {}", userId);
            }
            
            // 문제 상태 업데이트
            questionBankService.updateQuestionStatus(questionId, questionActive);
            
            String message = questionActive == 1 ? "문제가 성공적으로 비활성화되었습니다." : "문제가 성공적으로 활성화되었습니다.";
            
            return ResponseEntity.ok(ResponseDTO.createSuccessResponse(message, questionId));
            
        } catch (Exception e) {
            log.error("문제 상태 변경 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ResponseDTO.createErrorResponse(400, "문제 상태 변경 실패: " + e.getMessage()));
        }
    }
    
    
    /**
     * 문제은행 통계 조회
     * 프론트엔드의 getQuestionBankStats API에 대응
     */
    @GetMapping("/stats")
    public ResponseEntity<ResponseDTO<Map<String, Object>>> getQuestionBankStats(
            @RequestParam(value = "userId", required = false) String userId,
            HttpServletRequest request) {
        
        try {
            
            String memberId = null;
            
            // 1. userId 파라미터가 있으면 우선 사용
            if (userId != null && !userId.trim().isEmpty()) {
                
                // userId가 id인지 memberId인지 확인하기 위해 member 정보 조회
                MemberInfoDTO memberInfo = memberService.getMemberInfo(userId);
                if (memberInfo != null) {
                    
                    // memberId로 먼저 시도
                    try {
                        QuestionListResponseDTO.QuestionBankStats stats = questionBankService.getQuestionBankStats(memberInfo.getMemberId());
                        if (stats.getTotalQuestions() > 0) {
                            memberId = memberInfo.getMemberId();
                        }
                    } catch (Exception e) {
                        log.warn("memberId로 통계 조회 실패: {}, 오류: {}", memberInfo.getMemberId(), e.getMessage());
                    }
                    
                    // memberId로 실패하면 id로 시도
                    if (memberId == null) {
                        try {
                            QuestionListResponseDTO.QuestionBankStats stats = questionBankService.getQuestionBankStats(memberInfo.getId());
                            memberId = memberInfo.getId();
                        } catch (Exception e) {
                            log.warn("id로 통계 조회 실패: {}, 오류: {}", memberInfo.getId(), e.getMessage());
                        }
                    }
                } else {
                    log.warn("userId {}에 해당하는 member 정보를 찾을 수 없습니다.", userId);
                    return ResponseEntity.badRequest()
                            .body(ResponseDTO.createErrorResponse(400, "유효하지 않은 userId입니다: " + userId));
                }
            }
            
            // 2. userId 파라미터가 없거나 실패한 경우 JWT 토큰에서 이메일 추출
            if (memberId == null) {
                String email = extractEmailFromToken(request);
                if (email == null) {
                    return ResponseEntity.badRequest()
                            .body(ResponseDTO.createErrorResponse(400, "JWT 토큰에서 이메일을 추출할 수 없습니다."));
                }
                
                
                // email로 member 정보 조회
                MemberInfoDTO memberInfo = memberService.getMemberInfoByEmail(email);
                if (memberInfo == null) {
                    return ResponseEntity.badRequest()
                            .body(ResponseDTO.createErrorResponse(400, "해당 이메일로 등록된 회원 정보를 찾을 수 없습니다: " + email));
                }
                
                memberId = memberInfo.getMemberId();
            }
            
            // 3. 최종적으로 memberId로 통계 조회
            if (memberId == null) {
                return ResponseEntity.badRequest()
                        .body(ResponseDTO.createErrorResponse(400, "유효한 memberId를 찾을 수 없습니다."));
            }
            
                            QuestionListResponseDTO.QuestionBankStats stats = questionBankService.getQuestionBankStats(memberId);
            
            // 프론트엔드 요구사항에 맞춰 응답 구성
            Map<String, Object> responseData = new HashMap<>();
            responseData.put("totalQuestions", stats.getTotalQuestions());
            responseData.put("activeQuestions", stats.getActiveQuestions());
            responseData.put("inactiveQuestions", stats.getInactiveQuestions());
            responseData.put("objectiveCount", stats.getObjectiveCount());
            responseData.put("descriptiveCount", stats.getDescriptiveCount());
            responseData.put("codeCount", stats.getCodeCount());
            
            return ResponseEntity.ok(ResponseDTO.createSuccessResponse("문제은행 통계 조회가 완료되었습니다.", responseData));
            
        } catch (Exception e) {
            log.error("문제은행 통계 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ResponseDTO.createErrorResponse(400, "문제은행 통계 조회 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 전체 문제 목록 조회 (모든 문제 + 강사 정보)
     */
    @GetMapping("/all")
    public ResponseEntity<ResponseDTO<Map<String, Object>>> getAllQuestions(
            @RequestParam(value = "userId", required = false) String userId,
            HttpServletRequest request) {
        try {
            String educationId = null;
            
            // 1. userId 파라미터가 있으면 우선 사용
            if (userId != null && !userId.trim().isEmpty()) {
                try {
                    // userId로 member 정보 조회
                    MemberInfoDTO memberInfo = memberService.getMemberInfo(userId);
                    
                    if (memberInfo != null && memberInfo.getEducationId() != null) {
                        educationId = memberInfo.getEducationId();
                    } else {
                        log.warn("userId {}에 해당하는 member 정보를 찾을 수 없거나 educationId가 없습니다. memberInfo: {}", userId, memberInfo);
                    }
                } catch (Exception e) {
                    log.error("userId로 member 정보 조회 중 오류: userId={}, error={}", userId, e.getMessage(), e);
                }
            }
            
            // 2. userId로 찾지 못했으면 JWT 토큰에서 email 추출
            if (educationId == null) {
                try {
                    String email = extractEmailFromToken(request);
                    if (email == null) {
                        return ResponseEntity.badRequest()
                                .body(ResponseDTO.createErrorResponse(400, "JWT 토큰에서 이메일을 추출할 수 없습니다."));
                    }
                    
                    // email로 member 정보 조회
                    MemberInfoDTO memberInfo = memberService.getMemberInfoByEmail(email);
                    
                    if (memberInfo == null) {
                        return ResponseEntity.badRequest()
                                .body(ResponseDTO.createErrorResponse(400, "해당 이메일로 등록된 회원 정보를 찾을 수 없습니다: " + email));
                    }
                    
                    educationId = memberInfo.getEducationId();
                } catch (Exception e) {
                    log.error("JWT 토큰에서 이메일 추출 중 오류: error={}", e.getMessage(), e);
                    return ResponseEntity.badRequest()
                            .body(ResponseDTO.createErrorResponse(400, "JWT 토큰 처리 중 오류가 발생했습니다: " + e.getMessage()));
                }
            }
            
            // 3. educationId가 없으면 오류 반환
            if (educationId == null) {
                return ResponseEntity.badRequest()
                        .body(ResponseDTO.createErrorResponse(400, "educationId를 찾을 수 없습니다."));
            }
            
            // 모든 문제와 강사 정보 조회
            try {
                Map<String, Object> response = questionBankService.getAllQuestionsWithInstructors(educationId);
                return ResponseEntity.ok(ResponseDTO.createSuccessResponse("전체 문제 목록과 강사 정보 조회가 완료되었습니다.", response));
            } catch (Exception e) {
                log.error("questionBankService.getAllQuestionsWithInstructors 중 오류: educationId={}, error={}", educationId, e.getMessage(), e);
                throw e;
            }
            
        } catch (Exception e) {
            log.error("전체 문제 목록 조회 중 오류 발생: userId={}, error={}", userId, e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ResponseDTO.createErrorResponse(400, "전체 문제 목록 조회 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 문제 상세 정보 조회
     * 프론트엔드의 getQuestionDetail API에 대응
     * @param questionId 문제 ID (Path Parameter)
     * @return 문제 상세 정보
     */
    @GetMapping("/{questionId}")
    public ResponseEntity<ResponseDTO<QuestionDTO>> getQuestionDetail(
            @PathVariable String questionId) {
        
        try {
            QuestionDTO questionDetail = questionBankService.getQuestionDetail(questionId);
            
            if (questionDetail == null) {
                return ResponseEntity.notFound().build();
            }
            
            return ResponseEntity.ok(ResponseDTO.createSuccessResponse("문제 상세 정보 조회가 완료되었습니다.", questionDetail));
            
        } catch (Exception e) {
            log.error("문제 상세 정보 조회 중 오류 발생: questionId={}, error={}", questionId, e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ResponseDTO.createErrorResponse(400, "문제 상세 정보 조회 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }
    
    /**
     * 현재 로그인한 사용자의 문제 목록 조회
     */
    @GetMapping("/my")
    public ResponseEntity<ResponseDTO<QuestionListResponseDTO>> getMyQuestions(
            @RequestParam(value = "userId", required = false) String userId,
            HttpServletRequest request) {
        try {
            // 1. userId 파라미터가 있으면 우선 사용
            if (userId != null && !userId.trim().isEmpty()) {
                
                // userId가 id인지 memberId인지 확인하기 위해 member 정보 조회
                MemberInfoDTO memberInfo = memberService.getMemberInfo(userId);
                if (memberInfo != null) {
                    log.info("userId {}로 조회된 member 정보: memberId={}, id={}", 
                            userId, memberInfo.getMemberId(), memberInfo.getId());
                    
                    // memberId로 먼저 시도
                    try {
                        QuestionListResponseDTO response = questionBankService.getQuestionsByTeacher(memberInfo.getMemberId());
                        if (response.getQuestions().size() > 0) {
                            return ResponseEntity.ok(ResponseDTO.createSuccessResponse("현재 사용자의 문제 목록 조회가 완료되었습니다.", response));
                        }
                    } catch (Exception e) {
                        log.warn("memberId로 조회 실패: {}, 오류: {}", memberInfo.getMemberId(), e.getMessage());
                    }
                    
                    // memberId로 실패하면 id로 시도
                    try {
                        QuestionListResponseDTO response = questionBankService.getQuestionsByTeacher(memberInfo.getId());
                        return ResponseEntity.ok(ResponseDTO.createSuccessResponse("현재 사용자의 문제 목록 조회가 완료되었습니다.", response));
                    } catch (Exception e) {
                        log.warn("id로도 조회 실패: {}, 오류: {}", memberInfo.getId(), e.getMessage());
                    }
                } else {
                    // member 정보를 찾을 수 없으면 userId를 그대로 사용
                    log.warn("userId {}에 해당하는 member 정보를 찾을 수 없어서 userId를 그대로 사용", userId);
                    QuestionListResponseDTO response = questionBankService.getQuestionsByTeacher(userId);
                    return ResponseEntity.ok(ResponseDTO.createSuccessResponse("현재 사용자의 문제 목록 조회가 완료되었습니다.", response));
                }
            }
            
            // 2. userId가 없으면 쿠키에서 직접 memberId 추출 시도
            String memberId = extractMemberIdFromCookie(request);
            
            if (memberId != null) {
                QuestionListResponseDTO response = questionBankService.getQuestionsByTeacher(memberId);
                return ResponseEntity.ok(ResponseDTO.createSuccessResponse("현재 사용자의 문제 목록 조회가 완료되었습니다.", response));
            }
            
            // 2. 쿠키에서 memberId를 찾을 수 없으면 JWT 토큰에서 email 추출 후 member 정보 조회
            String email = extractEmailFromToken(request);
            if (email == null) {
                return ResponseEntity.badRequest()
                        .body(ResponseDTO.createErrorResponse(400, "JWT 토큰에서 이메일을 추출할 수 없습니다."));
            }
            
            
            // email로 member 정보 조회
            MemberInfoDTO memberInfo = memberService.getMemberInfoByEmail(email);
            if (memberInfo == null) {
                return ResponseEntity.badRequest()
                        .body(ResponseDTO.createErrorResponse(400, "해당 이메일로 등록된 회원 정보를 찾을 수 없습니다: " + email));
            }
            
            log.info("조회된 member 정보: memberId = {}, id = {}, educationId = {}, memberRole = {}", 
                    memberInfo.getMemberId(), memberInfo.getId(), memberInfo.getEducationId(), memberInfo.getMemberRole());
            
            // 디버깅: 모든 문제의 memberId 확인
            log.info("=== 디버깅: 데이터베이스의 모든 문제 정보 확인 ===");
            try {
                List<QuestionEntity> allQuestions = questionRepository.findAll();
                for (QuestionEntity q : allQuestions) {
                    log.info("문제 ID: {}, memberId: {}, educationId: {}, questionActive: {}", 
                             q.getQuestionId(), q.getMemberId(), q.getEducationId(), q.getQuestionActive());
                }
            } catch (Exception e) {
                log.error("전체 문제 조회 중 오류: {}", e.getMessage());
            }
            
            QuestionListResponseDTO response = null;
            
            // 3. memberId로 시도
            try {
                response = questionBankService.getQuestionsByTeacher(memberInfo.getMemberId());
            } catch (Exception e) {
                log.warn("memberId로 조회 실패: memberId = {}, 오류 = {}", memberInfo.getMemberId(), e.getMessage());
                
                // 4. memberId로 실패하면 id로 시도
                try {
                    response = questionBankService.getQuestionsByTeacher(memberInfo.getId());
                } catch (Exception e2) {
                    log.error("id로도 조회 실패: id = {}, 오류 = {}", memberInfo.getId(), e2.getMessage());
                    
                    // 5. educationId로 시도 (전체 문제 조회)
                    try {
                        response = questionBankService.getAllQuestions(memberInfo.getEducationId());
                    } catch (Exception e3) {
                        log.error("educationId로도 조회 실패: educationId = {}, 오류 = {}", memberInfo.getEducationId(), e3.getMessage());
                        throw new RuntimeException("사용자의 문제 목록을 찾을 수 없습니다. memberId: " + memberInfo.getMemberId() + ", id: " + memberInfo.getId() + ", educationId: " + memberInfo.getEducationId());
                    }
                }
            }
            
            return ResponseEntity.ok(ResponseDTO.createSuccessResponse("현재 사용자의 문제 목록 조회가 완료되었습니다.", response));
            
        } catch (Exception e) {
            log.error("현재 사용자의 문제 목록 조회 중 오류 발생: {}", e.getMessage(), e);
            return ResponseEntity.badRequest()
                    .body(ResponseDTO.createErrorResponse(400, "현재 사용자의 문제 목록 조회 중 오류가 발생했습니다: " + e.getMessage()));
        }
    }
    
    
    
}