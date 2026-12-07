package com.example.drlapp.utils;

import com.example.drlapp.models.Event;

public final class EventHelper {
    public static final long QR_OPEN_BEFORE_START_MS = 30 * 60 * 1000L;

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

    public static long getQrOpenTime(Event event) {
        return event != null ? event.getStartTime() - QR_OPEN_BEFORE_START_MS : 0L;
    }

    public static boolean isQrAttendanceOpen(Event event, long now) {
        if (event == null || !Constants.EVENT_STATUS_OPEN.equals(event.getStatus())) {
            return false;
        }
        long start = event.getStartTime();
        long end = event.getEndTime();
        return start > 0 && end > 0 && now >= (start - QR_OPEN_BEFORE_START_MS) && now <= end;
    }

    public static String getQrUnavailableReason(Event event, long now) {
        if (event == null) return "Không tìm thấy thông tin sự kiện";
        if (!Constants.EVENT_STATUS_OPEN.equals(event.getStatus())) {
            return "Sự kiện đã hủy hoặc đã kết thúc";
        }
        long qrOpenTime = getQrOpenTime(event);
        if (now < qrOpenTime) {
            return "Chức năng QR chỉ mở từ " + DateTimeUtils.formatDateTime(qrOpenTime) + " (trước giờ bắt đầu 30 phút)";
        }
        if (now > event.getEndTime()) {
            return "Sự kiện đã kết thúc, chức năng QR đã đóng";
        }
        return null;
    }
}