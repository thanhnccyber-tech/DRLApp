package com.example.drlapp.models;

public class Criterion {
    private String id;
    private String semesterId;
    private String code;        // VD: TC1, TC2
    private String name;        // Tên tiêu chí
    private int maxScore;       // Điểm trần tối đa (VD: 20, 25...)
    private String description; // Mô tả cách tính điểm

    public Criterion() {}

    public Criterion(String id, String semesterId, String code, String name, int maxScore, String description) {
        this.id = id;
        this.semesterId = semesterId;
        this.code = code;
        this.name = name;
        this.maxScore = maxScore;
        this.description = description;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getSemesterId() { return semesterId; }
    public void setSemesterId(String semesterId) { this.semesterId = semesterId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public int getMaxScore() { return maxScore; }
    public void setMaxScore(int maxScore) { this.maxScore = maxScore; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}