package com.example.drlapp.ui.student;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.drlapp.R;
import com.example.drlapp.models.ScoreSummary;

import java.util.List;

// Adapter hiển thị danh sách thứ hạng sinh viên
public class LeaderboardAdapter extends RecyclerView.Adapter<LeaderboardAdapter.ViewHolder> {

    // Khai báo biến
    private final List<ScoreSummary> items;
    private final List<Integer> ranks;
    private final String myUid;

    // Khởi tạo Adapter
    public LeaderboardAdapter(List<ScoreSummary> items, List<Integer> ranks, String myUid) {
        this.items = items;
        this.ranks = ranks;
        this.myUid = myUid;
    }

    // Tạo ViewHolder và nạp Layout
    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_leaderboard, parent, false));
    }

    // Gán dữ liệu lên ViewHolder
    @Override
    public void onBindViewHolder(@NonNull ViewHolder h, int position) {
        ScoreSummary s = items.get(position);
        int rank = ranks.get(position);
        boolean me = s.getStudentUid() != null && s.getStudentUid().equals(myUid);

        // Biểu tượng thứ hạng (Vàng, Bạc, Đồng)
        h.tvRank.setText(String.valueOf(rank));
        int bg, fg;
        if (me) {
            bg = R.drawable.bg_rank_circle_me;
            fg = R.color.white;
        } else if (rank == 1) {
            bg = R.drawable.bg_rank_gold;
            fg = R.color.white;
        } else if (rank == 2) {
            bg = R.drawable.bg_rank_silver;
            fg = R.color.white;
        } else if (rank == 3) {
            bg = R.drawable.bg_rank_bronze;
            fg = R.color.white;
        } else {
            bg = R.drawable.bg_rank_circle;
            fg = R.color.grey_text;
        }
        h.tvRank.setBackgroundResource(bg);
        h.tvRank.setTextColor(h.itemView.getContext().getColor(fg));

        // Thông tin sinh viên và điểm số
        String name = s.getFullName() != null ? s.getFullName() : "--";
        h.tvName.setText(me ? "Bạn · " + name : name);
        h.tvSub.setText((s.getStudentId() != null ? s.getStudentId() + " · " : "")
                + (s.getClassName() != null ? s.getClassName() : "--")
                + (s.getFaculty() != null ? " · " + s.getFaculty() : ""));
        h.tvScore.setText(String.valueOf(s.getDrlTotal()));

        h.card.setCardBackgroundColor(h.itemView.getContext().getColor(me ? R.color.blue_light : R.color.surface_card));
    }

    // Lấy số lượng phần tử
    @Override
    public int getItemCount() {
        return items.size();
    }

    // Class ViewHolder
    static class ViewHolder extends RecyclerView.ViewHolder {
        // Khai báo View
        final com.google.android.material.card.MaterialCardView card;
        final TextView tvRank, tvName, tvSub, tvScore;

        // Ánh xạ View
        ViewHolder(@NonNull View v) {
            super(v);
            card = v.findViewById(R.id.card);
            tvRank = v.findViewById(R.id.tvRank);
            tvName = v.findViewById(R.id.tvName);
            tvSub = v.findViewById(R.id.tvSub);
            tvScore = v.findViewById(R.id.tvScore);
        }
    }
}
