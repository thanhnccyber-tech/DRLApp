package com.example.drlapp.ui.common;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.AppNotification;
import com.example.drlapp.models.Survey;
import com.example.drlapp.models.SurveyResponse;
import com.example.drlapp.models.User;
import com.example.drlapp.ui.student.TakeSurveyActivity;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.DialogHelper;
import com.example.drlapp.utils.NotificationHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.gms.tasks.Tasks;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// Màn hình danh sách, quản lý và phê duyệt khảo sát cộng điểm
public class ManageSurveysActivity extends AppCompatActivity {

    // Khai báo View giao diện
    private RecyclerView rvSurveys;
    private TextView tvEmpty;
    private ExtendedFloatingActionButton fabCreateSurvey;
    private TabLayout tabLayout;

    // Khai báo dữ liệu và Adapter
    private FirebaseFirestore db;
    private User currentUser;
    private boolean isStudent = false;
    private final List<Survey> allSurveys = new ArrayList<>();
    private final List<Survey> filteredSurveys = new ArrayList<>();
    private final Set<String> completedSurveyIds = new HashSet<>();
    private SurveyAdapter adapter;
    private int currentTabPosition = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_surveys);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        rvSurveys = findViewById(R.id.rvSurveys);
        tvEmpty = findViewById(R.id.tvEmpty);
        fabCreateSurvey = findViewById(R.id.fabCreateSurvey);
        tabLayout = findViewById(R.id.tabLayout);

        rvSurveys.setLayoutManager(new LinearLayoutManager(this));
        fabCreateSurvey.setVisibility(View.GONE);
        fabCreateSurvey.setOnClickListener(v ->
                startActivity(new Intent(this, CreateEditSurveyActivity.class)));

        // Lắng nghe chuyển tab lọc
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                currentTabPosition = tab.getPosition();
                filterSurveys();
            }

            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Tải thông tin người dùng hiện tại
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User user) {
                currentUser = user;
                isStudent = Constants.ROLE_STUDENT.equals(user.getRole());
                setupUiForRole();
                adapter = new SurveyAdapter(filteredSurveys, currentUser.getRole(),
                        new SurveyAdapter.OnSurveyActionListener() {
                            @Override
                            public void onItemClick(Survey survey) {
                                if (isStudent) openSurveyForStudent(survey);
                            }

                            @Override
                            public void onTakeSurvey(Survey survey) {
                                openSurveyForStudent(survey);
                            }

                            @Override
                            public void onApprove(Survey survey) {
                                approveSurvey(survey);
                            }

                            @Override
                            public void onReject(Survey survey) {
                                rejectSurvey(survey);
                            }
                        });
                rvSurveys.setAdapter(adapter);
                loadSurveys();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (currentUser != null) {
            loadSurveys();
        }
    }

    // Điều chỉnh giao diện tab và nút tạo theo vai trò
    private void setupUiForRole() {
        if (isStudent) {
            fabCreateSurvey.setVisibility(View.GONE);
            setTabLabel(0, "Đang diễn ra");
            setTabLabel(1, "Đã làm");
            setTabLabel(2, "Tất cả");
        } else {
            fabCreateSurvey.setVisibility(View.VISIBLE);
            setTabLabel(0, "Tất cả");
            setTabLabel(1, "Chờ duyệt");
            setTabLabel(2, "Đã duyệt");
        }
    }

    // Cập nhật tiêu đề một tab nếu tồn tại
    private void setTabLabel(int index, String label) {
        TabLayout.Tab tab = tabLayout.getTabAt(index);
        if (tab != null) tab.setText(label);
    }

    // Tải danh sách khảo sát theo quyền của người dùng
    private void loadSurveys() {
        if (isStudent) {
            Tasks.whenAllSuccess(
                    db.collection(Constants.COL_SURVEYS)
                            .whereEqualTo("status", Constants.SURVEY_STATUS_APPROVED)
                            .get(),
                    db.collection(Constants.COL_SURVEY_RESPONSES)
                            .whereEqualTo("studentUid", currentUser.getUid())
                            .get()
            ).addOnSuccessListener(results -> {
                allSurveys.clear();
                QuerySnapshot surveySnap = (QuerySnapshot) results.get(0);
                for (DocumentSnapshot doc : surveySnap.getDocuments()) {
                    try {
                        Survey s = doc.toObject(Survey.class);
                        if (s != null) {
                            s.setId(doc.getId());
                            allSurveys.add(s);
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                allSurveys.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));

                completedSurveyIds.clear();
                QuerySnapshot respSnap = (QuerySnapshot) results.get(1);
                for (DocumentSnapshot doc : respSnap.getDocuments()) {
                    try {
                        SurveyResponse resp = doc.toObject(SurveyResponse.class);
                        if (resp != null && !TextUtils.isEmpty(resp.getSurveyId())) {
                            completedSurveyIds.add(resp.getSurveyId());
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }
                if (adapter != null) {
                    adapter.setCompletedSurveyIds(completedSurveyIds);
                }
                filterSurveys();
            }).addOnFailureListener(e -> toast("Lỗi tải danh sách khảo sát: " + e.getMessage()));
            return;
        }

        // Luồng Admin và Ban tổ chức: tải toàn bộ khảo sát và sắp xếp mới nhất lên đầu
        db.collection(Constants.COL_SURVEYS).get()
                .addOnSuccessListener(snapshots -> {
                    allSurveys.clear();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        try {
                            Survey s = doc.toObject(Survey.class);
                            if (s != null) {
                                s.setId(doc.getId());
                                allSurveys.add(s);
                            }
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                    allSurveys.sort((a, b) -> Long.compare(b.getCreatedAt(), a.getCreatedAt()));
                    filterSurveys();
                })
                .addOnFailureListener(e -> toast("Lỗi tải danh sách khảo sát: " + e.getMessage()));
    }

    // Lọc danh sách khảo sát theo tab đang chọn
    private void filterSurveys() {
        filteredSurveys.clear();
        long now = System.currentTimeMillis();

        if (isStudent) {
            for (Survey s : allSurveys) {
                boolean completed = s.getId() != null && completedSurveyIds.contains(s.getId());
                if (currentTabPosition == 0 && SurveyAdapter.isSurveyOngoing(s, now) && !completed) {
                    filteredSurveys.add(s);
                } else if (currentTabPosition == 1 && completed) {
                    filteredSurveys.add(s);
                } else if (currentTabPosition == 2) {
                    filteredSurveys.add(s);
                }
            }
            if (currentTabPosition == 0) {
                tvEmpty.setText("Hiện chưa có khảo sát đang diễn ra");
            } else if (currentTabPosition == 1) {
                tvEmpty.setText("Bạn chưa hoàn thành khảo sát nào");
            } else {
                tvEmpty.setText("Chưa có khảo sát nào");
            }
        } else {
            for (Survey s : allSurveys) {
                if (currentTabPosition == 0) {
                    filteredSurveys.add(s);
                } else if (currentTabPosition == 1 && Constants.SURVEY_STATUS_PENDING.equals(s.getStatus())) {
                    filteredSurveys.add(s);
                } else if (currentTabPosition == 2 && Constants.SURVEY_STATUS_APPROVED.equals(s.getStatus())) {
                    filteredSurveys.add(s);
                }
            }
            tvEmpty.setText("Chưa có khảo sát nào");
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
        tvEmpty.setVisibility(filteredSurveys.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // Kiểm tra điều kiện trước khi mở màn hình làm khảo sát cho sinh viên
    private void openSurveyForStudent(Survey survey) {
        if (!isStudent || survey == null || TextUtils.isEmpty(survey.getId())) return;
        long now = System.currentTimeMillis();

        if (!Constants.SURVEY_STATUS_APPROVED.equals(survey.getStatus())) {
            toast("Khảo sát này chưa được phát hành.");
            return;
        }
        if (completedSurveyIds.contains(survey.getId())) {
            toast("Bạn đã hoàn thành khảo sát này rồi.");
            return;
        }
        if (SurveyAdapter.isSurveyUpcoming(survey, now)) {
            toast("Khảo sát chưa đến giờ mở.");
            return;
        }
        if (SurveyAdapter.isSurveyExpired(survey, now)) {
            toast("Khảo sát đã hết hạn.");
            return;
        }

        Intent intent = new Intent(this, TakeSurveyActivity.class);
        intent.putExtra("SURVEY_ID", survey.getId());
        startActivity(intent);
    }

    // Phê duyệt đề xuất khảo sát và gửi thông báo in-app
    private void approveSurvey(Survey survey) {
        DialogHelper.confirm(this, "Phê duyệt khảo sát",
                "Bạn có chắc chắn muốn duyệt khảo sát \"" + survey.getTitle() + "\" và phát hành cho sinh viên?",
                () -> db.collection(Constants.COL_SURVEYS).document(survey.getId())
                        .update("status", Constants.SURVEY_STATUS_APPROVED)
                        .addOnSuccessListener(unused -> {
                            toast("Đã duyệt và phát hành khảo sát!");
                            notifyCreator(survey, true);
                            notifyAllStudents(survey);
                            loadSurveys();
                        })
                        .addOnFailureListener(e -> toast("Lỗi: " + e.getMessage())));
    }

    // Từ chối đề xuất khảo sát và thông báo lại cho người đề xuất
    private void rejectSurvey(Survey survey) {
        DialogHelper.confirm(this, "Từ chối khảo sát",
                "Bạn có chắc chắn muốn từ chối đề xuất khảo sát này?",
                () -> db.collection(Constants.COL_SURVEYS).document(survey.getId())
                        .update("status", Constants.SURVEY_STATUS_REJECTED)
                        .addOnSuccessListener(unused -> {
                            toast("Đã từ chối khảo sát");
                            notifyCreator(survey, false);
                            loadSurveys();
                        })
                        .addOnFailureListener(e -> toast("Lỗi: " + e.getMessage())));
    }

    // Gửi thông báo cho Ban tổ chức đã tạo đề xuất khảo sát
    private void notifyCreator(Survey survey, boolean approved) {
        String creatorUid = survey.getCreatedByUid();
        if (TextUtils.isEmpty(creatorUid) || (currentUser != null && creatorUid.equals(currentUser.getUid()))) {
            return;
        }
        String title = approved ? "Khảo sát đã được duyệt" : "Khảo sát bị từ chối";
        String body = approved
                ? "Đề xuất khảo sát \"" + survey.getTitle() + "\" đã được phát hành cho sinh viên."
                : "Đề xuất khảo sát \"" + survey.getTitle() + "\" chưa được duyệt.";
        NotificationHelper.sendInAppNotification(creatorUid, title, body, "SURVEY");
    }

    // Gửi thông báo in-app đến toàn bộ sinh viên đang hoạt động (chia lô 450 doc/batch)
    private void notifyAllStudents(Survey survey) {
        if (survey == null || TextUtils.isEmpty(survey.getTitle())) return;
        String title = "Khảo sát cộng điểm mới!";
        String body = "Khảo sát \"" + survey.getTitle() + "\" đã được phát hành. Tham gia ngay để cộng +"
                + survey.getPoints() + " điểm " + SurveyAdapter.formatPointType(survey.getPointType()) + "!";

        db.collection(Constants.COL_USERS)
                .whereEqualTo("role", Constants.ROLE_STUDENT)
                .get()
                .addOnSuccessListener(snapshots -> {
                    long now = System.currentTimeMillis();
                    WriteBatch batch = db.batch();
                    int count = 0;

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        User u = doc.toObject(User.class);
                        if (u == null || !u.isActive()) continue;
                        DocumentReference ref = db.collection(Constants.COL_NOTIFICATIONS).document();
                        AppNotification notif = new AppNotification(
                                ref.getId(), doc.getId(), title, body, "SURVEY", now);
                        batch.set(ref, notif);
                        count++;

                        if (count == 450) {
                            batch.commit();
                            batch = db.batch();
                            count = 0;
                        }
                    }
                    if (count > 0) {
                        batch.commit();
                    }
                });
    }

    // Hiển thị thông báo ngắn
    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}