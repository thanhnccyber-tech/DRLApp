package com.example.drlapp.models;

import com.example.drlapp.utils.Constants;

public class EventRegistration {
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

    public EventRegistration() {}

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
}