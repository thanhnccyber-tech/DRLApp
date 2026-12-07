package com.example.drlapp.utils;

import com.example.drlapp.models.Event;

public final class EventHelper {
    private EventHelper() {}

    public static String validateEventTimes(long regStart, long regEnd, long eventStart, long eventEnd) {
        if (regStart <= 0 || regEnd <= 0) {
            return "Vui lòng chọn thời gian bắt đầu và kết thúc đăng ký";
        }
        if (regEnd <= regStart) {
            return "Thời gian kết thúc đăng ký phải sau thời gian bắt đầu đăng ký";
        }
        if (eventStart <= 0 || eventEnd <= eventStart) {
            return "Thời gian kết thúc sự kiện phải sau thời gian bắt đầu sự kiện";
        }
        if (regEnd > eventStart) {
            return "Thời gian kết thúc đăng ký không được sau thời gian bắt đầu sự kiện";
        }
        return null;
    }

    public static boolean isRegistrationOpen(Event event, long now) {
        if (event == null || !Constants.EVENT_STATUS_OPEN.equals(event.getStatus())) {
            return false;
        }
        long regStart = event.getRegistrationStartTime();
        long regEnd = event.getRegistrationEndTime();
        return regStart > 0 && regEnd > 0 && now >= regStart && now <= regEnd;
    }

    public static String getRegistrationStatusLabel(Event event, long now) {
        if (event == null) return "--";
        if (Constants.EVENT_STATUS_CANCELLED.equals(event.getStatus())) return "Đã hủy";
        if (Constants.EVENT_STATUS_COMPLETED.equals(event.getStatus())) return "Đã hoàn thành";

        long regStart = event.getRegistrationStartTime();
        long regEnd = event.getRegistrationEndTime();
        if (regStart <= 0 || regEnd <= 0) return "Đang mở";
        if (now < regStart) return "Chưa mở đăng ký";
        if (now > regEnd) return "Hết hạn đăng ký";
        return "Đang mở đăng ký";
    }
}