package com.example.drlapp.models;

// Model biểu diễn thông tin người dùng trong hệ thống
public class User {
    // Khai báo thuộc tính
    private String uid;
    private String studentId; // MSSV hoặc Mã cán bộ
    private String fullName;
    private String email;
    private String role;
    private String className; // Lớp
    private String faculty;   // Khoa
    private String cohort;    // Khóa học
    private String avatarUrl;
    private boolean active = true;
    private String fcmToken;

    // Khởi tạo mặc định
    public User() {}

    // Getter và Setter
    public String getFcmToken() { return fcmToken; }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }

    public String getUid() { return uid; }
    public void setUid(String uid) { this.uid = uid; }

    public String getStudentId() { return studentId; }
    public void setStudentId(String studentId) { this.studentId = studentId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getClassName() { return className; }
    public void setClassName(String className) { this.className = className; }

    public String getFaculty() { return faculty; }
    public void setFaculty(String faculty) { this.faculty = faculty; }

    public String getCohort() { return cohort; }
    public void setCohort(String cohort) { this.cohort = cohort; }

    public String getAvatarUrl() { return avatarUrl; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
}
