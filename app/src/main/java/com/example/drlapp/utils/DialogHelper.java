package com.example.drlapp.utils;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.drlapp.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

// Class bổ trợ hiển thị hộp thoại nhập dữ liệu (Dialog)
public final class DialogHelper {
    private DialogHelper() {}

    // Interface callback xác nhận nhập liệu
    public interface OnInputConfirmListener {
        void onConfirm(String text);
    }

    public interface OnConfirmListener {
        void onConfirm();
    }

    // Hiển thị hộp thoại xác nhận đồng ý / hủy
    public static void confirm(Context context, String title, String message, OnConfirmListener listener) {
        new MaterialAlertDialogBuilder(context)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("Đồng ý", (dialog, which) -> {
                    dialog.dismiss();
                    if (listener != null) listener.onConfirm();
                })
                .setNegativeButton("Hủy", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // Hiển thị hộp thoại nhập văn bản tùy chỉnh
    public static void showInputDialog(Context context, String title, String message,
                                       String hint, String defaultValue, int inputType,
                                       OnInputConfirmListener listener) {
        View view = LayoutInflater.from(context).inflate(R.layout.dialog_input, null);

        TextView tvTitle = view.findViewById(R.id.tvDialogTitle);
        TextView tvMessage = view.findViewById(R.id.tvDialogMessage);
        TextInputLayout tilInput = view.findViewById(R.id.tilDialogInput);
        TextInputEditText edtInput = view.findViewById(R.id.edtDialogInput);
        MaterialButton btnCancel = view.findViewById(R.id.btnDialogCancel);
        MaterialButton btnConfirm = view.findViewById(R.id.btnDialogConfirm);

        tvTitle.setText(title);
        tvMessage.setText(message);
        tilInput.setHint(hint);
        edtInput.setInputType(inputType);

        if (defaultValue != null) {
            edtInput.setText(defaultValue);
            edtInput.setSelection(defaultValue.length());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(context)
                .setView(view)
                .create();

        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        btnCancel.setOnClickListener(v -> dialog.dismiss());
        btnConfirm.setOnClickListener(v -> {
            String text = edtInput.getText() != null ? edtInput.getText().toString().trim() : "";
            dialog.dismiss();
            listener.onConfirm(text);
        });

        dialog.show();
    }
}
