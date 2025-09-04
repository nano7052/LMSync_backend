package com.jakdang.labs.entity;

public enum NotificationType {
    // 채팅 관련
    UNREAD_CHAT("읽지 않은 채팅"),
    CHAT_MESSAGE("채팅 메시지"),
    
    // 공지사항 (모든 사용자에게 알림)
    NOTICE_PUBLISHED("공지사항"),
    
    // 학생 알림
    EXAM_OPENED("시험 오픈"),
    EXAM_GRADED("시험 채점 완료"),
    SURVEY_OPENED("설문 오픈"),
    ASSIGNMENT_OPENED("과제 오픈"),
    ASSIGNMENT_GRADED("과제 채점 완료"),
    
    // 직원 알림
    COURSE_STARTING_SOON("과정 개강 예정"),
    COURSE_ENDING_SOON("과정 종료 예정"),
    EXAM_STARTED("시험 시작"),
    EXAM_ENDED("시험 종료"),
    SURVEY_STARTED("설문 시작"),
    SURVEY_ENDED("설문 종료"),
    PERMISSION_CHANGED("권한 변경"),
    
    // 강사 알림
    EXAM_GRADING_REQUIRED("시험 채점 필요"),
    SURVEY_STARTED_FOR_TEACHER("설문 시작"),
    SURVEY_ENDED_FOR_TEACHER("설문 종료"),
    ASSIGNMENT_GRADING_REQUIRED("과제 채점 필요"),
    SUBJECT_ENDING_SOON("과목 종료 예정");
    
    private final String description;
    
    NotificationType(String description) {
        this.description = description;
    }
    
    public String getDescription() {
        return description;
    }
}
