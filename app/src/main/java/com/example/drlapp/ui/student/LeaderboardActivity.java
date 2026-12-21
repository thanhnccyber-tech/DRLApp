package com.example.drlapp.ui.student;

import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.ScoreSummary;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.SemesterHelper;
import com.example.drlapp.utils.UiHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

// Màn hình bảng xếp hạng ĐRL theo Lớp, Khoa và Toàn trường
public class LeaderboardActivity extends AppCompatActivity {

    // Khai báo hằng số
    public static final String EXTRA_SEMESTER_ID = "extra_semester_id";
    private static final int MAX_ROWS = 100;

    // Khai báo View giao diện
    private MaterialAutoCompleteTextView dropSemester;
    private ChipGroup chipGroupScope;
    private View cardMyRank;
    private TextView tvMyRank, tvMyScore, tvEmpty;
    private ProgressBar progressBar;

    // Khai báo danh sách và Adapter
    private final List<Semester> semesters = new ArrayList<>();
    private final List<ScoreSummary> shown = new ArrayList<>();
    private final List<Integer> shownRanks = new ArrayList<>();
    private LeaderboardAdapter adapter;

    // Khai báo dữ liệu người dùng và học kỳ
    private User user;
    private Semester selectedSemester;
    private int requestToken = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_leaderboard);

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View
        dropSemester = findViewById(R.id.dropSemester);
        chipGroupScope = findViewById(R.id.chipGroupScope);
        cardMyRank = findViewById(R.id.cardMyRank);
        tvMyRank = findViewById(R.id.tvMyRank);
        tvMyScore = findViewById(R.id.tvMyScore);
        tvEmpty = findViewById(R.id.tvEmpty);
        progressBar = findViewById(R.id.progressBar);

        // Cấu hình RecyclerView
        RecyclerView rv = findViewById(R.id.rvLeaderboard);
        rv.setLayoutManager(new LinearLayoutManager(this));

        // Lắng nghe chọn phạm vi xếp hạng (Lớp, Khoa, Toàn trường)
        chipGroupScope.setOnCheckedStateChangeListener((group, ids) -> loadBoard());

        // Tải thông tin người dùng
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User u) {
                user = u;
                adapter = new LeaderboardAdapter(shown, shownRanks, u.getUid());
                rv.setAdapter(adapter);
                loadSemesters();
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                toast(message);
            }
        });
    }

    // Tải danh sách học kỳ
    private void loadSemesters() {
        SemesterHelper.loadAll(new SemesterHelper.Callback() {
            @Override
            public void onLoaded(List<Semester> list) {
                semesters.clear();
                semesters.addAll(list);
                String wanted = getIntent().getStringExtra(EXTRA_SEMESTER_ID);
                selectedSemester = null;
                for (Semester s : list) {
                    if (s.getId().equals(wanted)) selectedSemester = s;
                }
                if (selectedSemester == null) selectedSemester = SemesterHelper.pickDefault(list);

                List<String> labels = new ArrayList<>();
                for (Semester s : list) labels.add(s.toString());
                UiHelper.bindDropdown(dropSemester, labels, list.indexOf(selectedSemester), pos -> {
                    selectedSemester = semesters.get(pos);
                    loadBoard();
                });
                loadBoard();
            }

            @Override
            public void onError(String message) {
                progressBar.setVisibility(View.GONE);
                toast(message);
            }
        });
    }

    // Đồng bộ điểm bản thân và tải bảng xếp hạng
    private void loadBoard() {
        if (user == null || selectedSemester == null) {
            progressBar.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);
            return;
        }
        final int token = ++requestToken;
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        ScoreHelper.loadAndSync(user, selectedSemester, new ScoreHelper.Callback() {
            @Override
            public void onResult(ScoreHelper.Result r) {
                if (r.syncTask != null) {
                    r.syncTask.addOnCompleteListener(t -> queryBoard(token));
                } else {
                    queryBoard(token);
                }
            }

            @Override
            public void onError(String message) {
                queryBoard(token);
            }
        });
    }

    // Truy vấn danh sách xếp hạng từ Firestore theo phạm vi chọn
    private void queryBoard(int token) {
        Query query = FirebaseFirestore.getInstance().collection(Constants.COL_SCORE_SUMMARIES)
                .whereEqualTo("semesterId", selectedSemester.getId());

        int checked = chipGroupScope.getCheckedChipId();
        if (checked == R.id.chipClass) {
            if (user.getClassName() == null) {
                showError("Hồ sơ của bạn chưa có thông tin lớp.");
                return;
            }
            query = query.whereEqualTo("className", user.getClassName());
        } else if (checked == R.id.chipFaculty) {
            if (user.getFaculty() == null) {
                showError("Hồ sơ của bạn chưa có thông tin khoa.");
                return;
            }
            query = query.whereEqualTo("faculty", user.getFaculty());
        }

        query.get().addOnSuccessListener(snapshots -> {
            if (token != requestToken) return;
            List<ScoreSummary> all = new ArrayList<>();
            for (DocumentSnapshot doc : snapshots.getDocuments()) {
                ScoreSummary s = doc.toObject(ScoreSummary.class);
                if (s != null) all.add(s);
            }
            all.sort((a, b) -> {
                int byScore = Integer.compare(b.getDrlTotal(), a.getDrlTotal());
                if (byScore != 0) return byScore;
                return String.valueOf(a.getFullName()).compareToIgnoreCase(String.valueOf(b.getFullName()));
            });

            List<Integer> ranks = new ArrayList<>();
            int myRank = -1, myScore = 0;
            for (int i = 0; i < all.size(); i++) {
                int rank = (i > 0 && all.get(i).getDrlTotal() == all.get(i - 1).getDrlTotal())
                        ? ranks.get(i - 1) : i + 1;
                ranks.add(rank);
                if (user.getUid().equals(all.get(i).getStudentUid())) {
                    myRank = rank;
                    myScore = all.get(i).getDrlTotal();
                }
            }

            shown.clear();
            shownRanks.clear();
            int n = Math.min(MAX_ROWS, all.size());
            shown.addAll(all.subList(0, n));
            shownRanks.addAll(ranks.subList(0, n));
            adapter.notifyDataSetChanged();

            progressBar.setVisibility(View.GONE);
            tvEmpty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
            if (myRank > 0) {
                cardMyRank.setVisibility(View.VISIBLE);
                tvMyRank.setText("Hạng " + myRank + " / " + all.size());
                tvMyScore.setText(myScore + " điểm");
            } else {
                cardMyRank.setVisibility(View.GONE);
            }
        }).addOnFailureListener(e -> {
            if (token != requestToken) return;
            showError("Lỗi tải bảng xếp hạng: " + e.getMessage());
        });
    }

    // Hiển thị lỗi
    private void showError(String message) {
        progressBar.setVisibility(View.GONE);
        shown.clear();
        shownRanks.clear();
        if (adapter != null) adapter.notifyDataSetChanged();
        cardMyRank.setVisibility(View.GONE);
        tvEmpty.setVisibility(View.VISIBLE);
        toast(message);
    }

    // Hiển thị Toast
    private void toast(String m) {
        Toast.makeText(this, m, Toast.LENGTH_LONG).show();
    }
}
