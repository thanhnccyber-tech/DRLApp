package com.example.drlapp.ui.student;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.Criterion;
import com.example.drlapp.models.ScoreSummary;
import com.example.drlapp.models.Semester;
import com.example.drlapp.models.User;
import com.example.drlapp.utils.Constants;
import com.example.drlapp.utils.ScoreHelper;
import com.example.drlapp.utils.SemesterHelper;
import com.example.drlapp.utils.UiHelper;
import com.example.drlapp.utils.UserSession;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Fragment hiển thị bảng điểm ĐRL theo tiêu chí, lịch sử học kỳ & điểm CTXH
public class StudentScoreFragment extends Fragment {

    // Khai báo View giao diện
    private MaterialAutoCompleteTextView dropSemester;
    private View sectionDrl, sectionCtxh;
    private TextView tvDrlTotal, tvDrlGrade, tvDrlSemester, tvSemesterStatus,
            tvCriteriaEmpty, tvDrlEmpty, tvCtxhTotal, tvCtxhRequired, tvCtxhProgressText, tvCtxhEmpty;
    private LinearProgressIndicator progressCtxh;

    // Khai báo danh sách dữ liệu và Adapters
    private final List<Semester> semesters = new ArrayList<>();
    private final List<ProgressRowAdapter.Row> criteriaRows = new ArrayList<>();
    private final List<ProgressRowAdapter.Row> historyRows = new ArrayList<>();
    private final List<ScoreHelper.Item> drlItems = new ArrayList<>();
    private final List<ScoreHelper.Item> ctxhItems = new ArrayList<>();
    private ProgressRowAdapter criteriaAdapter, historyAdapter;
    private ScoreItemAdapter drlAdapter, ctxhAdapter;

    // Khai báo dữ liệu người dùng và học kỳ
    private User user;
    private Semester selectedSemester;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_student_score, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View v, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(v, savedInstanceState);

        // Ánh xạ View giao diện
        dropSemester = v.findViewById(R.id.dropSemester);
        sectionDrl = v.findViewById(R.id.sectionDrl);
        sectionCtxh = v.findViewById(R.id.sectionCtxh);
        tvDrlTotal = v.findViewById(R.id.tvDrlTotal);
        tvDrlGrade = v.findViewById(R.id.tvDrlGrade);
        tvDrlSemester = v.findViewById(R.id.tvDrlSemester);
        tvSemesterStatus = v.findViewById(R.id.tvSemesterStatus);
        tvCriteriaEmpty = v.findViewById(R.id.tvCriteriaEmpty);
        tvDrlEmpty = v.findViewById(R.id.tvDrlEmpty);
        tvCtxhTotal = v.findViewById(R.id.tvCtxhTotal);
        tvCtxhRequired = v.findViewById(R.id.tvCtxhRequired);
        tvCtxhProgressText = v.findViewById(R.id.tvCtxhProgressText);
        tvCtxhEmpty = v.findViewById(R.id.tvCtxhEmpty);
        progressCtxh = v.findViewById(R.id.progressCtxh);

        // Cấu hình các Adapters
        criteriaAdapter = new ProgressRowAdapter(criteriaRows);
        historyAdapter = new ProgressRowAdapter(historyRows);
        drlAdapter = new ScoreItemAdapter(drlItems);
        ctxhAdapter = new ScoreItemAdapter(ctxhItems);
        setupList(v, R.id.rvCriteria, criteriaAdapter);
        setupList(v, R.id.rvHistory, historyAdapter);
        setupList(v, R.id.rvDrlItems, drlAdapter);
        setupList(v, R.id.rvCtxhItems, ctxhAdapter);

        // Lắng nghe sự kiện chuyển Tab giữa ĐRL và CTXH
        TabLayout tabs = v.findViewById(R.id.tabLayout);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                boolean drl = tab.getPosition() == 0;
                sectionDrl.setVisibility(drl ? View.VISIBLE : View.GONE);
                sectionCtxh.setVisibility(drl ? View.GONE : View.VISIBLE);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        // Sự kiện các nút chức năng (Xem/khiếu nại điểm, Bảng xếp hạng, Nộp minh chứng)
        v.findViewById(R.id.btnReview).setOnClickListener(x -> {
            Intent i = new Intent(requireContext(), ScoreReviewActivity.class);
            if (selectedSemester != null) i.putExtra(ScoreReviewActivity.EXTRA_SEMESTER_ID, selectedSemester.getId());
            startActivity(i);
        });
        v.findViewById(R.id.btnLeaderboard).setOnClickListener(x -> {
            Intent i = new Intent(requireContext(), LeaderboardActivity.class);
            if (selectedSemester != null) i.putExtra(LeaderboardActivity.EXTRA_SEMESTER_ID, selectedSemester.getId());
            startActivity(i);
        });
        v.findViewById(R.id.btnSubmitEvidence).setOnClickListener(x ->
                startActivity(new Intent(requireContext(), SubmitEvidenceActivity.class)));

        tvCtxhRequired.setText("/ " + Constants.CTXH_REQUIRED_POINTS + " điểm tối thiểu tốt nghiệp");
        bindCtxh(0);

        // Tải thông tin người dùng
        UserSession.load(new UserSession.Callback() {
            @Override
            public void onLoaded(User u) {
                user = u;
                loadSemesters();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Cấu hình danh sách RecyclerView
    private void setupList(View root, int id, RecyclerView.Adapter<?> adapter) {
        RecyclerView rv = root.findViewById(id);
        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        rv.setAdapter(adapter);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (user != null && selectedSemester != null) loadScores();
    }

    // Tải danh sách học kỳ
    private void loadSemesters() {
        SemesterHelper.loadAll(new SemesterHelper.Callback() {
            @Override
            public void onLoaded(List<Semester> list) {
                if (!isAdded()) return;
                semesters.clear();
                semesters.addAll(list);
                selectedSemester = SemesterHelper.pickDefault(list);

                List<String> labels = new ArrayList<>();
                for (Semester s : list) labels.add(s.toString());
                UiHelper.bindDropdown(dropSemester, labels, list.indexOf(selectedSemester), pos -> {
                    selectedSemester = semesters.get(pos);
                    loadScores();
                });
                loadScores();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Tải và đồng bộ điểm ĐRL & CTXH của học kỳ chọn
    private void loadScores() {
        ScoreHelper.loadAndSync(user, selectedSemester, new ScoreHelper.Callback() {
            @Override
            public void onResult(ScoreHelper.Result r) {
                if (!isAdded()) return;
                bindDrl(r);
                bindCtxh(r.ctxhTotal);
                ctxhItems.clear();
                ctxhItems.addAll(r.ctxhItems);
                ctxhAdapter.notifyDataSetChanged();
                tvCtxhEmpty.setVisibility(ctxhItems.isEmpty() ? View.VISIBLE : View.GONE);
                loadSemesterHistory();
            }

            @Override
            public void onError(String message) {
                toast(message);
            }
        });
    }

    // Bơm dữ liệu ĐRL lên giao diện
    private void bindDrl(ScoreHelper.Result r) {
        tvDrlTotal.setText(String.valueOf(r.drlTotal));
        tvDrlGrade.setText("Xếp loại: " + ScoreHelper.grade(r.drlTotal));
        tvDrlSemester.setText(selectedSemester != null ? selectedSemester.getName() : "Chưa có học kỳ");
        tvSemesterStatus.setText(SemesterHelper.statusLabel(selectedSemester));
        String status = selectedSemester != null ? selectedSemester.getStatus() : Constants.SEMESTER_STATUS_OPEN;
        UiHelper.pill(tvSemesterStatus, Constants.SEMESTER_STATUS_PROVISIONAL.equals(status) ? UiHelper.PILL_ORANGE
                : Constants.SEMESTER_STATUS_FINAL.equals(status) ? UiHelper.PILL_GREEN : UiHelper.PILL_GREY);

        criteriaRows.clear();
        for (Criterion c : r.criteria) {
            Integer score = r.scoreByCriterion.get(c.getId());
            criteriaRows.add(new ProgressRowAdapter.Row(c.getCode() + " · " + c.getName(),
                    score != null ? score : 0, c.getMaxScore()));
        }
        criteriaAdapter.notifyDataSetChanged();
        tvCriteriaEmpty.setVisibility(criteriaRows.isEmpty() ? View.VISIBLE : View.GONE);

        drlItems.clear();
        drlItems.addAll(r.drlItems);
        drlAdapter.notifyDataSetChanged();
        tvDrlEmpty.setVisibility(drlItems.isEmpty() ? View.VISIBLE : View.GONE);
    }

    // Bơm dữ liệu CTXH lên giao diện
    private void bindCtxh(int total) {
        int required = Constants.CTXH_REQUIRED_POINTS;
        tvCtxhTotal.setText(String.valueOf(total));
        int percent = Math.min(100, total * 100 / required);
        progressCtxh.setProgress(percent);
        tvCtxhProgressText.setText(total >= required
                ? "Đã đủ điểm CTXH tối thiểu"
                : percent + "% · còn thiếu " + (required - total) + " điểm");
    }

    // Tải lịch sử điểm rèn luyện qua các học kỳ
    private void loadSemesterHistory() {
        FirebaseFirestore.getInstance().collection(Constants.COL_SCORE_SUMMARIES)
                .whereEqualTo("studentUid", user.getUid())
                .get()
                .addOnSuccessListener(query -> {
                    if (!isAdded()) return;
                    Map<String, String> names = new HashMap<>();
                    for (Semester s : semesters) names.put(s.getId(), s.getName());

                    List<ScoreSummary> list = new ArrayList<>();
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        ScoreSummary s = doc.toObject(ScoreSummary.class);
                        if (s != null) list.add(s);
                    }
                    List<String> order = new ArrayList<>();
                    for (Semester s : semesters) order.add(s.getId());
                    list.sort((a, b) -> Integer.compare(order.indexOf(b.getSemesterId()), order.indexOf(a.getSemesterId())));

                    historyRows.clear();
                    for (ScoreSummary s : list) {
                        String name = names.get(s.getSemesterId());
                        historyRows.add(new ProgressRowAdapter.Row(name != null ? name : s.getSemesterId(),
                                s.getDrlTotal(), Constants.DRL_MAX_TOTAL));
                    }
                    historyAdapter.notifyDataSetChanged();
                });
    }

    // Hiển thị Toast
    private void toast(String m) {
        if (isAdded()) Toast.makeText(requireContext(), m, Toast.LENGTH_LONG).show();
    }
}
