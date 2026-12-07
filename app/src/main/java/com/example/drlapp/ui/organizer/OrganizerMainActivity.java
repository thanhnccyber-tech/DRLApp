package com.example.drlapp.ui.organizer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.ui.common.ProfileActivity;
import com.google.android.material.appbar.MaterialToolbar;

public class OrganizerMainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_organizer_main);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_profile) {
                startActivity(new Intent(this, ProfileActivity.class));
                return true;
            }
            return false;
        });

        findViewById(R.id.fabCreateEvent).setOnClickListener(v ->
                Toast.makeText(this, "Sẵn sàng cho bước tạo sự kiện (FR10)", Toast.LENGTH_SHORT).show());
    }
}