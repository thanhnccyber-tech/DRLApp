package com.example.drlapp.models;

// Model biểu diễn thông báo hệ thống gửi đến người dùng
public class AppNotification {
    // Khai báo thuộc tính
    private String id;
    private String userUid;
    private String title;
    private String body;
    private String type; // EVIDENCE, EVENT, COMPLAINT, SCORE, SYSTEM
    private boolean read;
    private long createdAt;

    // Khởi tạo mặc định
    public AppNotification() {}

    // Khởi tạo đầy đủ tham số
    public AppNotification(String id, String userUid, String title, String body, String type, long createdAt) {
        this.id = id;
        this.userUid = userUid;
        this.title = title;
        this.body = body;
        this.type = type;
        this.read = false;
        this.createdAt = createdAt;
    }

    // Getter và Setter
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUserUid() { return userUid; }
    public void setUserUid(String userUid) { this.userUid = userUid; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getBody() { return body; }
    public void setBody(String body) { this.body = body; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
