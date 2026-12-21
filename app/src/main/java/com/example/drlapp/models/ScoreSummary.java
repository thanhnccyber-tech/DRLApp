package com.example.drlapp.models;

// Model biểu diễn tổng điểm rèn luyện & CTXH của sinh viên trong một học kỳ
public class ScoreSummary {
    // Khai báo thuộc tính
    private String id;
    private String semesterId;
    private String studentUid;
    private String studentId;
    private String fullName;
    private String className;
    private String faculty;
    private int drlTotal;
    private int ctxhTotal;
    private long updatedAt;

    // Khởi tạo mặc định
    public ScoreSummary() {}

    // Getter và Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSemesterId() { return semesterId; }
    public void setSemesterId(String semesterId) { this.semesterId = semesterId; }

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

    public int getDrlTotal() { return drlTotal; }
    public void setDrlTotal(int drlTotal) { this.drlTotal = drlTotal; }

    public int getCtxhTotal() { return ctxhTotal; }
    public void setCtxhTotal(int ctxhTotal) { this.ctxhTotal = ctxhTotal; }

    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
}
