package com.example.autoclockin;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.wdullaer.materialdatetimepicker.date.DatePickerDialog;
import com.wdullaer.materialdatetimepicker.time.TimePickerDialog;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class WorkTimeFragment extends Fragment {

    private TextView tvDate, tvTotalTime;
    private MaterialButton btnClock;
    private RecyclerView recyclerView;
    private WorkSessionAdapter adapter;
    private DBHelper dbHelper;
    private WorkSession ongoingSession; // 正在上班的记录

    public interface OnSessionActionListener {
        void onEditSession(WorkSession session);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_worktime, container, false);

        tvDate = view.findViewById(R.id.tv_date);
        tvTotalTime = view.findViewById(R.id.tv_total_time);
        btnClock = view.findViewById(R.id.btn_clock);
        recyclerView = view.findViewById(R.id.recycler_sessions);

        dbHelper = new DBHelper(requireContext());

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        // 初始加载当天记录
        List<WorkSession> todaySessions = dbHelper.getSessions(DBHelper.VIEW_DAY);
        adapter = new WorkSessionAdapter(todaySessions, this::showEditDeleteDialog);
        recyclerView.setAdapter(adapter);

        ongoingSession = null;
        for (WorkSession s : todaySessions) {
            if (s.endTime == null) ongoingSession = s;
        }
        updateClockButton();

        updateTotal(todaySessions);

        btnClock.setOnClickListener(v -> {
            if (ongoingSession == null) startWork();
            else endWork();
        });

        dbHelper.splitOngoingRecordsAtMidnight();
        return view;
    }

    private void updateClockButton() {
        if (ongoingSession == null) {
            btnClock.setText("上班打卡");
        } else {
            btnClock.setText("下班打卡");
        }
    }
    private void startWork() {
        if (ongoingSession != null) {
            Toast.makeText(getContext(), "已开始，请先结束当前工时", Toast.LENGTH_SHORT).show();
            return;
        }
        long now = System.currentTimeMillis();
        long id = dbHelper.insertStart(now);
        ongoingSession = new WorkSession(id, now, null, true);
        adapter.getList().add(0, ongoingSession);
        updateClockButton();
        adapter.notifyDataSetChanged();
    }

    private void endWork() {
        if (ongoingSession == null) {
            Toast.makeText(getContext(), "未开始，请先上班打卡", Toast.LENGTH_SHORT).show();
            return;
        }
        long now = System.currentTimeMillis();
        ongoingSession.endTime = now;
        ongoingSession.isOngoing = false;
        dbHelper.updateEnd(ongoingSession.id, now);
        ongoingSession = null;
        updateClockButton();
        adapter.notifyDataSetChanged();
        updateTotal(adapter.getList());
    }

    private void updateTotal(List<WorkSession> sessions) {
        long total = 0;
        for (WorkSession s : sessions) {
            if (s.endTime != null) total += (s.endTime - s.startTime);
        }
        long hours = total / (1000 * 60 * 60);
        long minutes = (total / (1000 * 60)) % 60;
        tvTotalTime.setText("今日累计：" + hours + "小时 " + minutes + "分钟");
    }

    private void showEditDeleteDialog(WorkSession session) {
        String[] options = {"修改开始时间", "修改结束时间", "删除记录"};
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("操作记录")
                .setItems(options, (dialog, which) -> {
                    if (which < 2) {
                        showTimePicker(session, which);
                    } else {
                        dbHelper.deleteRecord(session.id);
                        adapter.getList().remove(session);
                        adapter.notifyDataSetChanged();
                        updateTotal(adapter.getList());
                    }
                }).show();
    }

    private void showTimePicker(WorkSession session, int which) {
        if (session.endTime == null){
            Toast.makeText(requireContext(), "请结束后修改", Toast.LENGTH_SHORT).show();
            return;
        }
        Calendar now = Calendar.getInstance();
        now.setTimeInMillis(which == 0 ? session.startTime : session.endTime);

        DatePickerDialog dpd = DatePickerDialog.newInstance(
                (view, year, monthOfYear, dayOfMonth) -> {
                    now.set(Calendar.YEAR, year);
                    now.set(Calendar.MONTH, monthOfYear);
                    now.set(Calendar.DAY_OF_MONTH, dayOfMonth);

                    TimePickerDialog tpd = TimePickerDialog.newInstance(
                            (timeView, hourOfDay, minute, second) -> {
                                now.set(Calendar.HOUR_OF_DAY, hourOfDay);
                                now.set(Calendar.MINUTE, minute);
                                now.set(Calendar.SECOND, 0);

                                if (which == 0) session.startTime = now.getTimeInMillis();
                                else session.endTime = now.getTimeInMillis();

                                dbHelper.updateTime(session.id, session.startTime, session.endTime);
                                adapter.notifyDataSetChanged();
                                updateTotal(adapter.getList());

                            }, now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), true
                    );
                    tpd.show(getParentFragmentManager(), "TimePickerDialog");
                },
                now.get(Calendar.YEAR),
                now.get(Calendar.MONTH),
                now.get(Calendar.DAY_OF_MONTH)
        );
        dpd.show(getParentFragmentManager(), "DatePickerDialog");
    }

    // ------------------ Adapter ------------------
    static class WorkSessionAdapter extends RecyclerView.Adapter<WorkSessionAdapter.VH> {
        private final List<WorkSession> list;
        private final OnSessionActionListener listener;
        @SuppressLint("NewApi")
        private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

        WorkSessionAdapter(List<WorkSession> list, OnSessionActionListener listener) {
            this.list = list;
            this.listener = listener;
        }

        public List<WorkSession> getList() {
            return list;
        }

        static class VH extends RecyclerView.ViewHolder {
            ImageView imgStart;
            TextView tvTime, tvDuration;

            VH(View v) {
                super(v);
                imgStart = v.findViewById(R.id.img_start);
                tvTime = v.findViewById(R.id.tv_time);
                tvDuration = v.findViewById(R.id.tv_duration);
            }
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_session, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            WorkSession s = list.get(position);

            if (s.isOngoing) {
                holder.tvTime.setText("上班时间：" + timeFormat.format(new Date(s.startTime)) + " - 上班中");
                holder.imgStart.setImageResource(R.drawable.ic_clock_working);
                holder.tvDuration.setVisibility(View.GONE);
            } else {
                holder.tvTime.setText(timeFormat.format(new Date(s.startTime)) + " - " + timeFormat.format(new Date(s.endTime)));
                long durationMs = s.endTime - s.startTime;
                long hours = durationMs / (1000 * 60 * 60);
                long minutes = (durationMs / (1000 * 60)) % 60;
                holder.imgStart.setImageResource(R.drawable.ic_clock_statics);
                holder.tvDuration.setText(hours + "小时 " + minutes + "分钟");
                holder.tvDuration.setVisibility(View.VISIBLE);
            }
            holder.itemView.setOnLongClickListener(v -> {
                if (listener != null) listener.onEditSession(s);
                return true;
            });
        }
        @Override
        public int getItemCount() {
            return list.size();
        }
    }
}
