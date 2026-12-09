package com.example.drlapp.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.ui.common.ProfileActivity;
import com.google.android.material.appbar.MaterialToolbar;

public class AdminMainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            return false;
        });

        findViewById(R.id.cardSemesterCriteria).setOnClickListener(v ->
                startActivity(new Intent(this, SemesterCriteriaActivity.class)));

        findViewById(R.id.cardApproveProofs).setOnClickListener(v ->
                Toast.makeText(this, "Đang phát triển (FR14)", Toast.LENGTH_SHORT).show());

        findViewById(R.id.cardScorePublish).setOnClickListener(v ->
                Toast.makeText(this, "Đang phát triển (FR15)", Toast.LENGTH_SHORT).show());

        findViewById(R.id.cardUserManagement).setOnClickListener(v ->
                Toast.makeText(this, "Đang phát triển (FR16 - Tài khoản)", Toast.LENGTH_SHORT).show());

        findViewById(R.id.cardStatistics).setOnClickListener(v ->
                Toast.makeText(this, "Đang phát triển (FR16 - Thống kê)", Toast.LENGTH_SHORT).show());
    }
}