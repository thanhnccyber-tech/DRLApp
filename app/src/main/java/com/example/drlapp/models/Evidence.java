package com.example.drlapp.models;

import com.example.drlapp.utils.Constants;

/** Phiếu minh chứng hoạt động ngoài trường do sinh viên nộp (FR06). Thành viên 3 duyệt/từ chối. */
public class Evidence {
    private String id;
    private String studentUid;
    private String studentId;
    private String fullName;
    private String className;
    private String faculty;
    private String semesterId;
    private String title;
    private String description;
    private long activityTime;
    private String pointType;      // DRL hoặc CTXH
    private String criterionId;    // Null nếu là CTXH
    private String criterionName;  // Mã tiêu chí (TC1...) để hiển thị nhanh
    private String imageUrl;
    private String status = Constants.EVIDENCE_STATUS_PENDING;
    private int points;            // Điểm được duyệt (người duyệt điền, mặc định 0 khi chưa duyệt)
    private String reviewerNote;
    private long createdAt;
    private long reviewedAt;

    public Evidence() {}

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

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getActivityTime() { return activityTime; }
    public void setActivityTime(long activityTime) { this.activityTime = activityTime; }

    public String getPointType() { return pointType; }
    public void setPointType(String pointType) { this.pointType = pointType; }

    public String getCriterionId() { return criterionId; }
    public void setCriterionId(String criterionId) { this.criterionId = criterionId; }

    public String getCriterionName() { return criterionName; }
    public void setCriterionName(String criterionName) { this.criterionName = criterionName; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public String getReviewerNote() { return reviewerNote; }
    public void setReviewerNote(String reviewerNote) { this.reviewerNote = reviewerNote; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }

    public long getReviewedAt() { return reviewedAt; }
    public void setReviewedAt(long reviewedAt) { this.reviewedAt = reviewedAt; }
}
