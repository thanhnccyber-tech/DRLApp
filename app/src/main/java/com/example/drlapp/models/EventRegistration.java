package com.example.drlapp.models;

import com.example.drlapp.utils.Constants;

// Model biểu diễn lượt đăng ký và điểm danh sự kiện của sinh viên
public class EventRegistration {
    // Khai báo thuộc tính
    private String id;          // Định dạng: eventId_studentUid
    private String eventId;
    private String studentUid;
    private String studentId;   // MSSV
    private String fullName;
    private String className;
    private String faculty;
    private String cohort;
    private String status = Constants.REG_STATUS_REGISTERED;
    private long registeredAt;
    private long attendedAt;

    // Dữ liệu sự kiện lưu kèm để truy vấn nhanh
    private String eventTitle;
    private String semesterId;
    private String pointType;
    private String criterionId;
    private String criterionName;
    private int points;
    private boolean pointsApproved;

    // Khởi tạo mặc định
    public EventRegistration() {}

    // Getter và Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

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

    public String getCohort() { return cohort; }
    public void setCohort(String cohort) { this.cohort = cohort; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public long getRegisteredAt() { return registeredAt; }
    public void setRegisteredAt(long registeredAt) { this.registeredAt = registeredAt; }

    public long getAttendedAt() { return attendedAt; }
    public void setAttendedAt(long attendedAt) { this.attendedAt = attendedAt; }

    public String getEventTitle() { return eventTitle; }
    public void setEventTitle(String eventTitle) { this.eventTitle = eventTitle; }

    public String getSemesterId() { return semesterId; }
    public void setSemesterId(String semesterId) { this.semesterId = semesterId; }

    public String getPointType() { return pointType; }
    public void setPointType(String pointType) { this.pointType = pointType; }

    public String getCriterionId() { return criterionId; }
    public void setCriterionId(String criterionId) { this.criterionId = criterionId; }

    public String getCriterionName() { return criterionName; }
    public void setCriterionName(String criterionName) { this.criterionName = criterionName; }

    public int getPoints() { return points; }
    public void setPoints(int points) { this.points = points; }

    public boolean isPointsApproved() { return pointsApproved; }
    public void setPointsApproved(boolean pointsApproved) { this.pointsApproved = pointsApproved; }
}
