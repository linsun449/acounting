package com.example.autoclockin;

import android.annotation.SuppressLint;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.wdullaer.materialdatetimepicker.date.DatePickerDialog;
import com.wdullaer.materialdatetimepicker.time.TimePickerDialog;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link AllHistoryFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class AllHistoryFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    RecyclerView all_history_recyclerview;
    private TextView tvCurrentDate;
    private LinearLayoutManager layoutManager;

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    private List<DisplayItem> groupedList = new ArrayList<>();
    private GroupedSessionAdapter adapter;
    private DBHelper dbHelper;
    // 显示项类型：可以是标题或普通记录
    public static class DisplayItem {
        public static final int TYPE_HEADER = 0;
        public static final int TYPE_SESSION = 1;
        public int type;
        public String dateLabel;   // 如果是标题
        public WorkSession session; // 如果是记录

        public DisplayItem(int type, String dateLabel, WorkSession session) {
            this.type = type;
            this.dateLabel = dateLabel;
            this.session = session;
        }
    }

    public interface OnDisplayItemListener {
        void onEditSession(DisplayItem session);
    }

    public AllHistoryFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment AllHistoryFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static AllHistoryFragment newInstance(String param1, String param2) {
        AllHistoryFragment fragment = new AllHistoryFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_all_history, container, false);
        all_history_recyclerview = view.findViewById(R.id.recycler_all);
        tvCurrentDate = view.findViewById(R.id.tv_current_date);
        layoutManager = new LinearLayoutManager(getContext());
        all_history_recyclerview.setLayoutManager(layoutManager);

        dbHelper = new DBHelper(requireContext());

        loadAllSessions();
        adapter = new GroupedSessionAdapter(groupedList, this::showEditDeleteDialog);
        all_history_recyclerview.setAdapter(adapter);

        all_history_recyclerview.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView rv, int dx, int dy) {
                super.onScrolled(rv, dx, dy);
                int firstPos = layoutManager.findFirstVisibleItemPosition();
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                if (firstPos >= 0 && firstPos < groupedList.size()) {
                    String date;
                    if (groupedList.get(firstPos).dateLabel != null)
                        date = groupedList.get(firstPos).dateLabel;
                    else
                        date = sdf.format(groupedList.get(firstPos).session.startTime);
                    tvCurrentDate.setText(date);
                }
            }
        });

        tvCurrentDate.setOnClickListener(v -> {
            MaterialDatePicker<Long> datePicker =
                    MaterialDatePicker.Builder.datePicker()
                            .setTitleText("选择日期")
                            .build();
            datePicker.addOnPositiveButtonClickListener(selection -> {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
                String dateStr = sdf.format(new Date(selection));
                tvCurrentDate.setText(dateStr);
                scrollToDate(dateStr);
            });
            datePicker.show(getParentFragmentManager(), "DATE_PICKER");
        });

        return view;
    }

    private void scrollToDate(String dateStr) {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        for (int i = 0; i < groupedList.size(); i++) {
            String itemDate;
            if (groupedList.get(i).dateLabel != null) {
                itemDate = groupedList.get(i).dateLabel;
            } else {
                itemDate = sdf.format(new Date(groupedList.get(i).session.startTime));
            }

            if (itemDate.equals(dateStr)) {
                layoutManager.scrollToPositionWithOffset(i, 0);
                return;
            }
        }
        Toast.makeText(requireContext(), "没有找到该日期的记录", Toast.LENGTH_SHORT).show();
    }


    private void loadAllSessions() {
        DBHelper dbHelper = new DBHelper(requireContext());
        List<WorkSession> allSessions = dbHelper.getSessions(DBHelper.TABLE_CLOCKIN); // 所有记录
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        groupedList.clear();
        String lastDate = "";
        for (WorkSession session : allSessions) {
            String date = dateFormat.format(new Date(session.startTime));
            if (!date.equals(lastDate)) {
                groupedList.add(new DisplayItem(DisplayItem.TYPE_HEADER, date, null));
                lastDate = date;
            }
            groupedList.add(new DisplayItem(DisplayItem.TYPE_SESSION, null, session));
        }
    }


    private void showEditDeleteDialog(DisplayItem item) {
        if (item.type == DisplayItem.TYPE_HEADER) return;
        String[] options = {"修改开始时间", "修改结束时间", "删除记录"};
        new android.app.AlertDialog.Builder(requireContext())
                .setTitle("操作记录")
                .setItems(options, (dialog, which) -> {
                    if (which < 2) {
                        showTimePicker(item.session, which);
                    } else {
                        dbHelper.deleteRecord(item.session.id);
                        groupedList.remove(item);
                        adapter.notifyDataSetChanged();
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

    static class GroupedSessionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private final List<DisplayItem> list;
        private OnDisplayItemListener listener;
        private final SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

        GroupedSessionAdapter(List<DisplayItem> list, OnDisplayItemListener listener) {
            this.list = list;
            this.listener = listener;
        }

        @Override
        public int getItemViewType(int position) {
            return list.get(position).type;
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == DisplayItem.TYPE_HEADER) {
                View v = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_date_header, parent, false);
                return new HeaderVH(v);
            } else {
                View v = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_session, parent, false);
                return new SessionVH(v);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            DisplayItem item = list.get(position);
            if (item.type == DisplayItem.TYPE_HEADER) {
                ((HeaderVH) holder).tvDate.setText(item.dateLabel);
            } else {
                WorkSession s = item.session;
                SessionVH vh = (SessionVH) holder;
                holder.itemView.setOnLongClickListener(v -> {
                    if (listener != null) listener.onEditSession(item);
                    return true;
                });
                if (s.isOngoing) {
                    vh.tvTime.setText("上班时间：" + timeFormat.format(new Date(s.startTime)) + " - 正在上班");
                    vh.imgStart.setImageResource(R.drawable.ic_clock_working);
                    vh.tvDuration.setVisibility(View.GONE);
                } else {
                    vh.tvTime.setText(timeFormat.format(new Date(s.startTime)) + " - " + timeFormat.format(new Date(s.endTime)));
                    long durationMs = s.endTime - s.startTime;
                    long hours = durationMs / (1000 * 60 * 60);
                    long minutes = (durationMs / (1000 * 60)) % 60;
                    vh.tvDuration.setText(hours + "小时 " + minutes + "分钟");
                    Log.e("DisplayItem", hours + "小时 " + minutes + "分钟");
                    vh.tvDuration.setVisibility(View.VISIBLE);
                }
            }
        }

        static class HeaderVH extends RecyclerView.ViewHolder {
            TextView tvDate;
            HeaderVH(View v) {
                super(v);
                tvDate = v.findViewById(R.id.tv_date_header);
            }
        }

        static class SessionVH extends RecyclerView.ViewHolder {
            ImageView imgStart;
            TextView tvTime, tvDuration;
            SessionVH(View v) {
                super(v);
                imgStart = v.findViewById(R.id.img_start);
                tvTime = v.findViewById(R.id.tv_time);
                tvDuration = v.findViewById(R.id.tv_duration);
            }
        }
    }

}