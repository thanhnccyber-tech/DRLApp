package com.example.drlapp.utils;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public final class DateTimeUtils {
    private static final SimpleDateFormat FORMAT_DATE_TIME =
            new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

    private DateTimeUtils() {}

    public interface OnDateTimeSelectedListener {
        void onSelected(long timestampMillis);
    }

    public static String formatDateTime(long millis) {
        if (millis <= 0) return "--";
        return FORMAT_DATE_TIME.format(new Date(millis));
    }

    public static String formatTimeRange(long startMillis, long endMillis) {
        if (startMillis <= 0 || endMillis <= 0) return "--";
        return formatDateTime(startMillis) + " - " + formatDateTime(endMillis);
    }

    public static void pickDateTime(Context context, long initialMillis, OnDateTimeSelectedListener listener) {
        Calendar cal = Calendar.getInstance();
        if (initialMillis > 0) cal.setTimeInMillis(initialMillis);

        new DatePickerDialog(context, (view, year, month, dayOfMonth) -> {
            cal.set(Calendar.YEAR, year);
            cal.set(Calendar.MONTH, month);
            cal.set(Calendar.DAY_OF_MONTH, dayOfMonth);

            new TimePickerDialog(context, (timeView, hourOfDay, minute) -> {
                cal.set(Calendar.HOUR_OF_DAY, hourOfDay);
                cal.set(Calendar.MINUTE, minute);
                cal.set(Calendar.SECOND, 0);
                cal.set(Calendar.MILLISECOND, 0);
                listener.onSelected(cal.getTimeInMillis());
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), true).show();

        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show();
    }
}