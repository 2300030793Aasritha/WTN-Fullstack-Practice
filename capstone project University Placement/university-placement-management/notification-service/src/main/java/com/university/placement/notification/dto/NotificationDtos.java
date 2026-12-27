package com.university.placement.notification.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class NotificationDtos {

    public static class NotificationRequest {
        @NotNull(message = "userId is required")
        private Long userId;

        @NotBlank(message = "title is required")
        private String title;

        @NotBlank(message = "message is required")
        private String message;

        private String type = "GENERAL";
        private Long referenceId;

        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Long getReferenceId() { return referenceId; }
        public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }
    }

    public static class BroadcastRequest {
        private String targetRole; // STUDENT, RECRUITER, ALL
        private String branch;     // Optional branch filter for students
        private List<Long> userIds;

        @NotBlank(message = "title is required")
        private String title;

        @NotBlank(message = "message is required")
        private String message;

        private String type = "DRIVE";
        private Long referenceId;

        public String getTargetRole() { return targetRole; }
        public void setTargetRole(String targetRole) { this.targetRole = targetRole; }
        public String getBranch() { return branch; }
        public void setBranch(String branch) { this.branch = branch; }
        public List<Long> getUserIds() { return userIds; }
        public void setUserIds(List<Long> userIds) { this.userIds = userIds; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Long getReferenceId() { return referenceId; }
        public void setReferenceId(Long referenceId) { this.referenceId = referenceId; }
    }
}
