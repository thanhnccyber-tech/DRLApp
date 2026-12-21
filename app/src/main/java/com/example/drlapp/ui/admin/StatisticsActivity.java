package com.example.drlapp.ui.admin;

import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.drlapp.R;
import com.example.drlapp.models.ScoreSummary;
import com.example.drlapp.models.Semester;
import com.example.drlapp.utils.Constants;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Màn hình báo cáo và biểu đồ thống kê điểm rèn luyện & CTXH Toàn trường
public class StatisticsActivity extends AppCompatActivity {

    // Khai báo hằng số mục tiêu CTXH
    private static final double CTXH_TARGET = 15.0;

    // Khai báo View giao diện
    private Spinner spinnerSemester;
    private ProgressBar progressBar;
    private TextView tvTotalStudents, tvGoodRate, tvCtxhPassRate;
    private PieChart pieChartDrl;
    private BarChart barChartCtxh;

    // Khai báo kết nối Firestore và danh sách
    private FirebaseFirestore db;
    private final List<Semester> semesters = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        // Khởi tạo Firebase
        db = FirebaseFirestore.getInstance();

        // Cấu hình Toolbar
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        toolbar.setNavigationOnClickListener(v -> finish());

        // Ánh xạ View giao diện
        spinnerSemester = findViewById(R.id.spinnerSemester);
        progressBar = findViewById(R.id.progressBar);
        tvTotalStudents = findViewById(R.id.tvTotalStudents);
        tvGoodRate = findViewById(R.id.tvGoodRate);
        tvCtxhPassRate = findViewById(R.id.tvCtxhPassRate);
        pieChartDrl = findViewById(R.id.pieChartDrl);
        barChartCtxh = findViewById(R.id.barChartCtxh);

        // Cấu hình giao diện biểu đồ tròn và cột
        setupChartAppearance();

        // Tải danh sách học kỳ
        loadSemesters();
    }

    // Cấu hình thông số thẩm mỹ cho biểu đồ MPAndroidChart
    private void setupChartAppearance() {
        pieChartDrl.setUsePercentValues(true);
        pieChartDrl.getDescription().setEnabled(false);
        pieChartDrl.setDrawHoleEnabled(true);
        pieChartDrl.setHoleRadius(46f);
        pieChartDrl.setTransparentCircleRadius(52f);
        pieChartDrl.setCenterText("Xếp loại\nĐRL");
        pieChartDrl.setCenterTextSize(13f);
        pieChartDrl.setEntryLabelTextSize(11f);
        pieChartDrl.setEntryLabelColor(Color.WHITE);
        pieChartDrl.setNoDataText("Chưa có dữ liệu điểm cho học kỳ này.");

        Legend pieLegend = pieChartDrl.getLegend();
        pieLegend.setWordWrapEnabled(true);
        pieLegend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.CENTER);

        barChartCtxh.getDescription().setEnabled(false);
        barChartCtxh.getLegend().setEnabled(false);
        barChartCtxh.getAxisRight().setEnabled(false);
        barChartCtxh.getAxisLeft().setAxisMinimum(0f);
        barChartCtxh.getAxisLeft().setGranularity(1f);
        barChartCtxh.setFitBars(true);
        barChartCtxh.setNoDataText("Chưa có dữ liệu CTXH.");

        XAxis xAxis = barChartCtxh.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setGranularity(1f);
    }

    // Tải danh sách học kỳ từ Firestore
    private void loadSemesters() {
        progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_SEMESTERS).get()
                .addOnSuccessListener(snapshots -> {
                    semesters.clear();
                    List<String> labels = new ArrayList<>();
                    int activeIndex = 0;

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Semester s = doc.toObject(Semester.class);
                        if (s != null) {
                            s.setId(doc.getId());
                            if (s.isActive()) activeIndex = semesters.size();
                            semesters.add(s);
                            labels.add(s.getName() != null ? s.getName() : s.getId());
                        }
                    }

                    if (semesters.isEmpty()) {
                        progressBar.setVisibility(View.GONE);
                        Toast.makeText(this, "Chưa có học kỳ nào trong hệ thống.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                            this, android.R.layout.simple_spinner_item, labels);
                    spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                    spinnerSemester.setAdapter(spinnerAdapter);
                    spinnerSemester.setSelection(activeIndex);

                    spinnerSemester.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                        @Override
                        public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                            loadStatsForSemester(semesters.get(pos).getId());
                        }

                        @Override
                        public void onNothingSelected(AdapterView<?> parent) {}
                    });
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Lỗi tải học kỳ: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Tải số liệu thống kê cho học kỳ được chọn
    private void loadStatsForSemester(String semesterId) {
        progressBar.setVisibility(View.VISIBLE);
        db.collection(Constants.COL_SCORE_SUMMARIES)
                .whereEqualTo("semesterId", semesterId)
                .get()
                .addOnSuccessListener(snapshots -> {
                    progressBar.setVisibility(View.GONE);

                    int total = 0;
                    int xuatSac = 0, tot = 0, kha = 0, trungBinh = 0, yeuKem = 0;
                    int ctxh0_4 = 0, ctxh5_9 = 0, ctxh10_14 = 0, ctxh15Plus = 0;

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        ScoreSummary s = doc.toObject(ScoreSummary.class);
                        if (s == null) continue;
                        total++;

                        int drl = s.getDrlTotal();
                        if (drl >= 90) xuatSac++;
                        else if (drl >= 80) tot++;
                        else if (drl >= 65) kha++;
                        else if (drl >= 50) trungBinh++;
                        else yeuKem++;

                        double ctxh = s.getCtxhTotal();
                        if (ctxh >= CTXH_TARGET) ctxh15Plus++;
                        else if (ctxh >= 10.0) ctxh10_14++;
                        else if (ctxh >= 5.0) ctxh5_9++;
                        else ctxh0_4++;
                    }

                    updateKpis(total, xuatSac + tot + kha, ctxh15Plus);
                    renderPieChart(xuatSac, tot, kha, trungBinh, yeuKem);
                    renderBarChart(ctxh0_4, ctxh5_9, ctxh10_14, ctxh15Plus);
                })
                .addOnFailureListener(e -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Lỗi tải dữ liệu thống kê: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    // Cập nhật các chỉ số KPI
    private void updateKpis(int total, int goodCount, int ctxhPassCount) {
        tvTotalStudents.setText(String.valueOf(total));
        if (total == 0) {
            tvGoodRate.setText("0%");
            tvCtxhPassRate.setText("0%");
            return;
        }
        tvGoodRate.setText(String.format(Locale.US, "%.0f%%", (goodCount * 100.0) / total));
        tvCtxhPassRate.setText(String.format(Locale.US, "%.0f%%", (ctxhPassCount * 100.0) / total));
    }

    // Bơm dữ liệu vào Biểu đồ tròn xếp loại ĐRL
    private void renderPieChart(int xuatSac, int tot, int kha, int trungBinh, int yeuKem) {
        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        if (xuatSac > 0) { entries.add(new PieEntry(xuatSac, "Xuất sắc")); colors.add(Color.parseColor("#1E88E5")); }
        if (tot > 0)     { entries.add(new PieEntry(tot, "Tốt"));          colors.add(Color.parseColor("#43A047")); }
        if (kha > 0)     { entries.add(new PieEntry(kha, "Khá"));          colors.add(Color.parseColor("#FB8C00")); }
        if (trungBinh > 0) { entries.add(new PieEntry(trungBinh, "Trung bình")); colors.add(Color.parseColor("#FDD835")); }
        if (yeuKem > 0)  { entries.add(new PieEntry(yeuKem, "Yếu/Kém"));   colors.add(Color.parseColor("#E53935")); }

        if (entries.isEmpty()) {
            pieChartDrl.clear();
            return;
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setSliceSpace(2f);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(Color.WHITE);

        PieData data = new PieData(dataSet);
        data.setValueFormatter(new PercentFormatter(pieChartDrl));

        pieChartDrl.setData(data);
        pieChartDrl.animateY(600);
        pieChartDrl.invalidate();
    }

    // Bơm dữ liệu vào Biểu đồ cột phân bố điểm CTXH
    private void renderBarChart(int c0_4, int c5_9, int c10_14, int c15Plus) {
        if (c0_4 + c5_9 + c10_14 + c15Plus == 0) {
            barChartCtxh.clear();
            return;
        }

        List<BarEntry> entries = new ArrayList<>();
        entries.add(new BarEntry(0, c0_4));
        entries.add(new BarEntry(1, c5_9));
        entries.add(new BarEntry(2, c10_14));
        entries.add(new BarEntry(3, c15Plus));

        BarDataSet dataSet = new BarDataSet(entries, "Số sinh viên");
        dataSet.setColors(
                Color.parseColor("#E53935"),
                Color.parseColor("#FB8C00"),
                Color.parseColor("#1E88E5"),
                Color.parseColor("#43A047")
        );
        dataSet.setValueTextSize(12f);
        dataSet.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float value) {
                return String.valueOf((int) value);
            }
        });

        String[] labels = new String[]{"0-4 ngày", "5-9 ngày", "10-14 ngày", ">=15 (Đạt)"};
        barChartCtxh.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.55f);
        barChartCtxh.setData(data);
        barChartCtxh.animateY(600);
        barChartCtxh.invalidate();
    }
}
