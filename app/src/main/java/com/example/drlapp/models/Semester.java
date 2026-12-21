package com.example.drlapp.models;

// Model biểu diễn thông tin học kỳ
public class Semester {
    // Khai báo thuộc tính
    private String id;
    private String name;       // VD: Học kỳ 1 (2025 - 2026)
    private String schoolYear; // VD: 2025-2026
    private boolean active;    // Học kỳ đang mở hiện tại
    private String status = com.example.drlapp.utils.Constants.SEMESTER_STATUS_OPEN;

    // Khởi tạo mặc định
    public Semester() {}

    // Khởi tạo đầy đủ tham số
    public Semester(String id, String name, String schoolYear, boolean active) {
        this.id = id;
        this.name = name;
        this.schoolYear = schoolYear;
        this.active = active;
    }

    // Getter và Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSchoolYear() { return schoolYear; }
    public void setSchoolYear(String schoolYear) { this.schoolYear = schoolYear; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getStatus() {
        return status != null ? status : com.example.drlapp.utils.Constants.SEMESTER_STATUS_OPEN;
    }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return name + (active ? " (Đang mở)" : "");
    }
}
