package com.example.drlapp.models;

import com.example.drlapp.utils.Constants;

// Model biểu diễn thông tin sự kiện
public class Event {
    // Khai báo thuộc tính
    private String id;
    private String semesterId;
    private String organizerUid;
    private String title;
    private String description;
    private String location;
    private long registrationStartTime;
    private long registrationEndTime;
    private long startTime;
    private long endTime;
    private int maxParticipants;
    private int registeredCount;
    private int attendedCount;
    private String pointType;     // DRL hoặc CTXH
    private String criterionId;   // Null nếu là CTXH
    private String criterionName; // Tên tiêu chí để hiển thị nhanh
    private int points;
    private String status = Constants.EVENT_STATUS_OPEN;
    private String qrSecret;      // Sinh mã QR động
    private long createdAt;

    // Khởi tạo mặc định
    public Event() {}

    // Getter và Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSemesterId() { return semesterId; }
    public void setSemesterId(String semesterId) { this.semesterId = semesterId; }

    public String getOrganizerUid() { return organizerUid; }
    public void setOrganizerUid(String organizerUid) { this.organizerUid = organizerUid; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public long getRegistrationStartTime() { return registrationStartTime; }
    public void setRegistrationStartTime(long registrationStartTime) { this.registrationStartTime = registrationStartTime; }

    public long getRegistrationEndTime() { return registrationEndTime; }
    public void setRegistrationEndTime(long registrationEndTime) { this.registrationEndTime = registrationEndTime; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }

    public int getMaxParticipants() { return maxParticipants; }
    public void setMaxParticipants(int maxParticipants) { this.maxParticipants = maxParticipants; }

    public int getRegisteredCount() { return registeredCount; }
    public void setRegisteredCount(int registeredCount) { this.registeredCount = registeredCount; }

    public int getAttendedCount() { return attendedCount; }
    public void setAttendedCount(int attendedCount) { this.attendedCount = attendedCount; }

    public String getPointType() { return pointType; }
    public void setPointType(String pointType) { this.pointType = pointType; }

    public String getCriterionId() { return criterionId; }
    public void setCriterionId(String criterionId) { this.criterionId = criterionId; }

    public String getCriterionName() { return criterionName; }
    public void setCriterionName(String criterionName) { this.criterionName = criterionName; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getQrSecret() { return qrSecret; }
    public void setQrSecret(String qrSecret) { this.qrSecret = qrSecret; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
