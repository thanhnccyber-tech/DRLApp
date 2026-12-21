package com.example.drlapp.utils;

import com.example.drlapp.models.Event;

// Class bổ trợ kiểm tra logic và thời gian của sự kiện
public final class EventHelper {
    public static final long QR_OPEN_BEFORE_START_MS = 30 * 60 * 1000L;

    private EventHelper() {}

    // Kiểm tra tính hợp lệ của các mốc thời gian đăng ký và diễn ra sự kiện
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

    // Kiểm tra sự kiện có đang trong thời gian mở đăng ký không
    public static boolean isRegistrationOpen(Event event, long now) {
        if (event == null || !Constants.EVENT_STATUS_OPEN.equals(event.getStatus())) {
            return false;
        }
        long regStart = event.getRegistrationStartTime();
        long regEnd = event.getRegistrationEndTime();
        return regStart > 0 && regEnd > 0 && now >= regStart && now <= regEnd;
    }

    // Lấy nhãn hiển thị trạng thái đăng ký của sự kiện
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

    // Lấy thời điểm bắt đầu mở QR điểm danh
    public static long getQrOpenTime(Event event) {
        return event != null ? event.getStartTime() - QR_OPEN_BEFORE_START_MS : 0L;
    }

    // Kiểm tra tính năng QR điểm danh có đang mở không
    public static boolean isQrAttendanceOpen(Event event, long now) {
        if (event == null || !Constants.EVENT_STATUS_OPEN.equals(event.getStatus())) {
            return false;
        }
        long start = event.getStartTime();
        long end = event.getEndTime();
        return start > 0 && end > 0 && now >= (start - QR_OPEN_BEFORE_START_MS) && now <= end;
    }

    // Lấy lý do nếu tính năng QR chưa hoặc không khả dụng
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
