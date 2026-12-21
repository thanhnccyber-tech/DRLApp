package com.example.drlapp.utils;

import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

import com.example.drlapp.R;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.List;
import java.util.function.IntConsumer;

// Class bổ trợ định dạng giao diện UI
public final class UiHelper {
    // Khai báo kiểu nhãn trạng thái (Pill kind)
    public static final int PILL_BLUE = 0;
    public static final int PILL_GREY = 1;
    public static final int PILL_GREEN = 2;
    public static final int PILL_ORANGE = 3;
    public static final int PILL_RED = 4;

    private UiHelper() {}

    // Tô màu TextView thành nhãn trạng thái dạng viên thuốc
    public static void pill(TextView tv, int kind) {
        int bg, fg;
        switch (kind) {
            case PILL_BLUE:
                bg = R.drawable.bg_pill_blue;
                fg = R.color.white;
                break;
            case PILL_GREEN:
                bg = R.drawable.bg_pill_green;
                fg = R.color.green_ok;
                break;
            case PILL_ORANGE:
                bg = R.drawable.bg_pill_orange;
                fg = R.color.orange_warn;
                break;
            case PILL_RED:
                bg = R.drawable.bg_pill_red;
                fg = R.color.red_err;
                break;
            case PILL_GREY:
            default:
                bg = R.drawable.bg_pill_grey;
                fg = R.color.grey_text;
                break;
        }
        tv.setBackgroundResource(bg);
        tv.setTextColor(ContextCompat.getColor(tv.getContext(), fg));
    }

    // Gán dữ liệu cho ô chọn Dropdown
    public static void bindDropdown(MaterialAutoCompleteTextView view, List<String> labels,
                                    int selected, IntConsumer onSelect) {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(view.getContext(),
                android.R.layout.simple_list_item_1, labels);
        view.setAdapter(adapter);
        if (selected >= 0 && selected < labels.size()) {
            view.setText(labels.get(selected), false);
        } else {
            view.setText("", false);
        }
        view.setOnItemClickListener((parent, v, position, id) -> onSelect.accept(position));
    }

    // Định dạng chuỗi điểm số (+X hoặc -X)
    public static String formatPoints(int points) {
        return (points >= 0 ? "+" : "") + points;
    }
}
