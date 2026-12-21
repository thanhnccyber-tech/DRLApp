package com.example.drlapp.utils;

import android.graphics.Bitmap;
import android.graphics.Color;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.EnumMap;
import java.util.Map;

// Class bổ trợ sinh và xác thực mã QR điểm danh động
public final class QrCodeHelper {
    public static final long QR_REFRESH_INTERVAL_MS = 30_000L; // Tự đổi mã mỗi 30 giây
    private static final String PREFIX = "DRL";

    private QrCodeHelper() {}

    // Sinh chuỗi mã hóa bảo mật thời gian thực
    public static String buildDynamicPayload(String eventId, String qrSecret, long timestampMillis) {
        long timeWindow = timestampMillis / QR_REFRESH_INTERVAL_MS;
        return PREFIX + "|" + eventId + "|" + qrSecret + "|" + timeWindow;
    }

    // Kiểm tra tính hợp lệ và thời hạn của mã QR
    public static boolean isValidPayload(String rawContent, String expectedEventId, String expectedSecret) {
        if (rawContent == null || expectedEventId == null || expectedSecret == null) return false;
        String[] parts = rawContent.split("\\|");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) return false;
        if (!expectedEventId.equals(parts[1]) || !expectedSecret.equals(parts[2])) return false;

        try {
            long qrWindow = Long.parseLong(parts[3]);
            long currentWindow = System.currentTimeMillis() / QR_REFRESH_INTERVAL_MS;
            return Math.abs(currentWindow - qrWindow) <= 1;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    // Tạo hình ảnh Bitmap mã QR từ chuỗi
    public static Bitmap generateQrBitmap(String content, int sizePx) {
        try {
            Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
            hints.put(EncodeHintType.MARGIN, 1);

            BitMatrix matrix = new QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints);
            Bitmap bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.RGB_565);
            for (int x = 0; x < sizePx; x++) {
                for (int y = 0; y < sizePx; y++) {
                    bitmap.setPixel(x, y, matrix.get(x, y) ? Color.BLACK : Color.WHITE);
                }
            }
            return bitmap;
        } catch (WriterException e) {
            return null;
        }
    }
}
