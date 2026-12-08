package com.example.drlapp.utils;

import com.example.drlapp.models.Event;

/** Quy tắc hiển thị nút thao tác của sinh viên cho một sự kiện (dùng chung cho danh sách + chi tiết). */
public final class StudentEventHelper {
    private StudentEventHelper() {}

    public static class Action {
        public String label;
        public int pillKind;
        public boolean canRegister;
        public boolean canCancel;
        public boolean canScan;
    }

    /** regStatus: null nếu chưa đăng ký, hoặc REGISTERED / ATTENDED. */
    public static Action resolve(Event e, String regStatus, long now) {
        Action a = new Action();
        if (Constants.EVENT_STATUS_CANCELLED.equals(e.getStatus())) {
            a.label = "Đã hủy";
            a.pillKind = UiHelper.PILL_RED;
            return a;
        }
        if (Constants.REG_STATUS_ATTENDED.equals(regStatus)) {
            a.label = "Đã tham gia";
            a.pillKind = UiHelper.PILL_GREEN;
            return a;
        }
        if (Constants.REG_STATUS_REGISTERED.equals(regStatus)) {
            a.label = "Đã đăng ký";
            a.pillKind = UiHelper.PILL_GREY;
            a.canCancel = Constants.EVENT_STATUS_OPEN.equals(e.getStatus()) && now < e.getStartTime();
            a.canScan = EventHelper.isQrAttendanceOpen(e, now);
            return a;
        }
        a.pillKind = UiHelper.PILL_GREY;
        if (!Constants.EVENT_STATUS_OPEN.equals(e.getStatus()) || (e.getEndTime() > 0 && now > e.getEndTime())) {
            a.label = "Đã kết thúc";
        } else if (now < e.getRegistrationStartTime()) {
            a.label = "Chưa mở ĐK";
        } else if (now > e.getRegistrationEndTime()) {
            a.label = "Hết hạn ĐK";
        } else if (isFull(e)) {
            a.label = "Hết chỗ";
        } else {
            a.label = "Đăng ký";
            a.pillKind = UiHelper.PILL_BLUE;
            a.canRegister = true;
        }
        return a;
    }

    public static boolean isFull(Event e) {
        return e.getMaxParticipants() > 0 && e.getRegisteredCount() >= e.getMaxParticipants();
    }

    public static String pointBadge(Event e) {
        String badge = "+" + e.getPoints() + " " + e.getPointType();
        if (Constants.POINT_TYPE_DRL.equals(e.getPointType()) && e.getCriterionName() != null) {
            badge += " (" + e.getCriterionName() + ")";
        }
        return badge;
    }
}
