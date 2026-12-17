package com.example.drlapp.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;
import com.example.drlapp.utils.NotificationHelper;
import com.example.drlapp.ui.common.NotificationsActivity;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.ui.common.ProfileActivity;
import com.google.android.material.appbar.MaterialToolbar;

public class AdminMainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_main);
        NotificationHelper.syncFcmToken();

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_notifications) {
                startActivity(new Intent(this, NotificationsActivity.class));
                return true;
            }
            if (item.getItemId() == R.id.action_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            return false;
        });

        findViewById(R.id.cardSemesterCriteria).setOnClickListener(v ->
                startActivity(new Intent(this, SemesterCriteriaActivity.class)));

        findViewById(R.id.cardApproveProofs).setOnClickListener(v ->
                startActivity(new Intent(this, ApproveProofsActivity.class)));

        findViewById(R.id.cardScorePublish).setOnClickListener(v ->
                startActivity(new Intent(this, ScorePublishActivity.class)));

        findViewById(R.id.cardUserManagement).setOnClickListener(v ->
                startActivity(new Intent(this, UserManagementActivity.class)));

        findViewById(R.id.cardStatistics).setOnClickListener(v ->
                startActivity(new Intent(this, StatisticsActivity.class)));
    }
}