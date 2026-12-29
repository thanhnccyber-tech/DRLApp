package com.example.drlapp.models;

import java.util.ArrayList;
import java.util.List;

// Model đại diện cho một câu hỏi trong khảo sát
public class Question {
    private String id;
    private String text;
    private String type; // "SINGLE_CHOICE", "MULTIPLE_CHOICE", "TEXT"
    private List<String> options = new ArrayList<>();
    private boolean required = true;

    public Question() {}

    public Question(String id, String text, String type, List<String> options, boolean required) {
        this.id = id;
        this.text = text;
        this.type = type;
        if (options != null) this.options = options;
        this.required = required;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public List<String> getOptions() { return options; }
    public void setOptions(List<String> options) { this.options = options; }

    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
}
