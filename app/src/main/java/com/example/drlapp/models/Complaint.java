package com.example.drlapp.models;

import com.example.drlapp.utils.Constants;

// Model biểu diễn khiếu nại điểm số của sinh viên
public class Complaint {
    // Khai báo thuộc tính
    private String id;
    private String studentUid;
    private String studentId;
    private String fullName;
    private String className;
    private String faculty;
    private String semesterId;
    private String semesterName;
    private String targetType;    // DRL hoặc CTXH
    private String criterionId;   // Null nếu là CTXH
    private String targetLabel;   // VD: "ĐRL · TC2 - Chấp hành nội quy"
    private String reason;
    private String imageUrl;      // Ảnh minh chứng đính kèm
    private String status = Constants.COMPLAINT_STATUS_PENDING;
    private String response;      // Phản hồi của người xử lý
    private long createdAt;
    private long resolvedAt;

    // Khởi tạo mặc định
    public Complaint() {}

    // Getter và Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getStudentUid() { return studentUid; }
    public void setStudentUid(String studentUid) { this.studentUid = studentUid; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getFaculty() { return faculty; }
    public void setFaculty(String faculty) { this.faculty = faculty; }

    public String getSemesterId() { return semesterId; }
    public void setSemesterId(String semesterId) { this.semesterId = semesterId; }

    public String getSemesterName() { return semesterName; }
    public void setSemesterName(String semesterName) { this.semesterName = semesterName; }

    public String getTargetType() { return targetType; }
    public void setTargetType(String targetType) { this.targetType = targetType; }

    public String getCriterionId() { return criterionId; }
    public void setCriterionId(String criterionId) { this.criterionId = criterionId; }

    public String getTargetLabel() { return targetLabel; }
    public void setTargetLabel(String targetLabel) { this.targetLabel = targetLabel; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(long resolvedAt) { this.resolvedAt = resolvedAt; }
}
