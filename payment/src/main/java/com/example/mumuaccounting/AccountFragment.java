package com.example.mumuaccounting;

import android.annotation.SuppressLint;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.mumuaccounting.databinding.FragmentAccountBinding;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.tabs.TabLayout;

import java.text.DecimalFormat;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Calendar;

public class AccountFragment extends Fragment {

    private long timeMillis;
    private AccountingAdapter mActiveAdapter, mDeActiveAdapter;
    private DBHelper dbHelper;

    private FragmentAccountBinding binding;

    public AccountFragment() {}


    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        dbHelper = new DBHelper(requireContext());
        timeMillis = Calendar.getInstance().getTimeInMillis();

    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        binding = FragmentAccountBinding.inflate(inflater, container, false);
        setupTabs();

        String def_date = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                .format(Instant.ofEpochMilli(timeMillis).atZone(ZoneId.systemDefault()));
        mActiveAdapter = new AccountingAdapter(requireContext(),
                dbHelper.getRecordsBetweenDates(def_date, def_date + " 23:59:59"));
        mActiveAdapter.setOnItemClickListener(new AccountingAdapter.OnItemClickListener() {
            @Override
            public void onEditClick(DBHelper.Record record) {
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, AddFragment.newInstance(record))
                        .commit();
            }
            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onDelClick(DBHelper.Record record) {
                dbHelper.deleteRecord(record.id);
                mActiveAdapter.mDatList.remove(record);
                setStatics(Calendar.getInstance().getTimeInMillis());
                updateInfoView();
                mActiveAdapter.notifyDataSetChanged();
            }
            @Override
            public void onOKClick(DBHelper.Record record) {}
        });
        binding.accountingList.setAdapter(mActiveAdapter);
        binding.accountingList.setLayoutManager(new LinearLayoutManager(requireContext()));

        mDeActiveAdapter = new AccountingAdapter(requireContext(),
                dbHelper.queryRecords(DBHelper.VIEW_NOT_RECORDS, null, null, null));
        mDeActiveAdapter.setOnItemClickListener(new AccountingAdapter.OnItemClickListener() {
            @Override
            public void onEditClick(DBHelper.Record record) {
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, AddFragment.newInstance(record))
                        .commit();
            }
            @SuppressLint("NotifyDataSetChanged")
            @Override
            public void onDelClick(DBHelper.Record record) {
                dbHelper.deleteRecord(record.id);
                mDeActiveAdapter.mDatList.remove(record);
                setStatics(Calendar.getInstance().getTimeInMillis());
                updateInfoView();
                mDeActiveAdapter.notifyDataSetChanged();
            }

            @Override
            public void onOKClick(DBHelper.Record record) {
                record.isRecord = 1;
                if(dbHelper.updateRecord(record)){
                    setPeriod(timeMillis);
                }else{
                    Toast.makeText(requireContext(), "更新失败", Toast.LENGTH_SHORT).show();
                }
            }
        });
        binding.notRecordList.setAdapter(mDeActiveAdapter);
        binding.notRecordList.setLayoutManager(new LinearLayoutManager(requireContext()));

        binding.tvCurrentPeriod.setOnClickListener(v -> this.showCustomPeriodPicker());

        setPeriod(timeMillis);
        return binding.getRoot();
    }

    private void setupTabs() {
        binding.tabPeriod.addTab(binding.tabPeriod.newTab().setText("日"));
        binding.tabPeriod.addTab(binding.tabPeriod.newTab().setText("周"));
        binding.tabPeriod.addTab(binding.tabPeriod.newTab().setText("月"));
        binding.tabPeriod.addTab(binding.tabPeriod.newTab().setText("年"));
        binding.tabPeriod.addTab(binding.tabPeriod.newTab().setText("筛选"));
        binding.tabPeriod.addTab(binding.tabPeriod.newTab().setText("总计"));

        binding.tabPeriod.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @RequiresApi(api = Build.VERSION_CODES.O)
            @Override public void onTabSelected(TabLayout.Tab tab) {
                setPeriod(Calendar.getInstance().getTimeInMillis());
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    @SuppressLint("NotifyDataSetChanged")
    private void setPeriod(long timeMillis) {
        this.timeMillis = timeMillis;
        String[] period = calPeriod(timeMillis);
        String time = period[0] + (period[0].equals(period[1]) ? "": " ~ " + period[1]);
        binding.tvCurrentPeriod.setText(time);
        binding.accountHead.setText(time);
        mActiveAdapter.mDatList = dbHelper.getRecordsBetweenDates(period[0], period[1] + " 23:59");
        mActiveAdapter.notifyDataSetChanged();

        mDeActiveAdapter.mDatList = dbHelper.queryRecords(DBHelper.VIEW_NOT_RECORDS, null, null, null);
        mDeActiveAdapter.notifyDataSetChanged();
        updateInfoView();
        setStatics(timeMillis);
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private String[] calPeriod(long timeMillis){
        String startTime, endTime;
        long period = 0;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(timeMillis);
        switch (binding.tabPeriod.getSelectedTabPosition()) {
            case 1 -> {
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                period = 6L * 24 * 60 * 60 * 1000;
            }
            case 2 -> {
                cal.set(Calendar.DAY_OF_MONTH, 1);
                period = (cal.getActualMaximum(Calendar.DAY_OF_MONTH) - 1) * 24L * 60 * 60 * 1000;
            }
            case 3 -> {
                cal.set(Calendar.DAY_OF_YEAR, 1);
                period = (cal.getActualMaximum(Calendar.DAY_OF_YEAR) - 1) * 24L * 60 * 60 * 1000;
            }
        }
        startTime = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                .format(Instant.ofEpochMilli(cal.getTimeInMillis()).atZone(ZoneId.systemDefault()));
        endTime = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                .format(Instant.ofEpochMilli(cal.getTimeInMillis() + period).atZone(ZoneId.systemDefault()));
        return new String[]{startTime, endTime};
    }

    @SuppressLint("DefaultLocale")
    @RequiresApi(api = Build.VERSION_CODES.O)
    private void setStatics(long timeMillis){
        String[] period = calPeriod(timeMillis);
        int idx = binding.tabPeriod.getSelectedTabPosition();
        ArrayList<DBHelper.Statics> staticsInfo;
        if (idx == 1) {
            staticsInfo = dbHelper.queryStaticsView(DBHelper.VIEW_SUMMARY_DAILY,
                    "date BETWEEN ? AND ?", new String[]{period[0], period[1]});
        } else if (idx == 0) {
            staticsInfo = dbHelper.queryStaticsView(DBHelper.VIEW_SUMMARY_DAILY,
                    "date = ?", new String[]{period[0]});
        } else if (idx == 2) {
            staticsInfo = dbHelper.queryStaticsView(DBHelper.VIEW_SUMMARY_MONTHLY,
                    "month = ?", new String[]{period[0].substring(0, 7)});
        }else {
            staticsInfo = dbHelper.queryStaticsView(DBHelper.VIEW_SUMMARY_YEARLY,
                    "year = ?",  new String[]{period[0].substring(0, 4)});
        }
        double income = 0, expense = 0;
        for (DBHelper.Statics s : staticsInfo) {
            income += s.income;
            expense += s.expense;
        }
        showPieChat(income, expense);
        double left = income - expense;
        DecimalFormat df = new DecimalFormat("¥#,##0.00");
        binding.tvRemainingAmount.setText(df.format(left));
        if (left == 0) {
            binding.tvRemainingAmount.setTextColor(Color.GRAY);
            return;
        }
        int color = left > 0
                ? ContextCompat.getColor(requireContext(), R.color.color_income)
                : ContextCompat.getColor(requireContext(), R.color.color_expense);
        binding.tvRemainingAmount.setTextColor(color);
    }

    private void showPieChat(double income, double expense){

        DecimalFormat df = new DecimalFormat("¥#,##0.00");

        ArrayList<PieEntry> entries = new ArrayList<>();
        entries.add(new PieEntry((float) (expense + 0.00001), "消费: " + df.format(expense)));
        entries.add(new PieEntry((float) (income + 0.00001), "收入: " + df.format(income)));

        ArrayList<Integer> colors = new ArrayList<>();
        colors.add(ContextCompat.getColor(requireContext(), R.color.color_expense));
        colors.add(ContextCompat.getColor(requireContext(), R.color.color_income));

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setDrawValues(false);

        PieData pieData = new PieData(dataSet);
        binding.pieChart.setData(pieData);

        Legend legend = binding.pieChart.getLegend();

        legend.setVerticalAlignment(Legend.LegendVerticalAlignment.CENTER);
        legend.setHorizontalAlignment(Legend.LegendHorizontalAlignment.RIGHT);
        legend.setOrientation(Legend.LegendOrientation.VERTICAL);

        legend.setTextSize(12f);
        legend.setTextColor(Color.GRAY);
        legend.setFormSize(10f);
        legend.setXEntrySpace(10f);
        legend.setYEntrySpace(6f);

        legend.setEnabled(true);

        binding.pieChart.getDescription().setEnabled(false);
        binding.pieChart.setHoleRadius(50f);
        binding.pieChart.setTransparentCircleRadius(55f);
        binding.pieChart.setDrawEntryLabels(false);
        binding.pieChart.setRotationEnabled(false);
        binding.pieChart.setHighlightPerTapEnabled(false);
        binding.pieChart.animateY(600);

        binding.pieChart.invalidate();
    }
    private void updateInfoView(){
        if (mDeActiveAdapter.mDatList == null || mDeActiveAdapter.mDatList.size() == 0){
            binding.notRecordLayout.setVisibility(View.GONE);
        }else{
            binding.notRecordLayout.setVisibility(View.VISIBLE);
        }
        if (mActiveAdapter.mDatList == null || mActiveAdapter.mDatList.size() == 0){
            binding.noInfo.setVisibility(View.VISIBLE);
        }else{
            binding.noInfo.setVisibility(View.GONE);
        }


    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private void showCustomPeriodPicker() {
        MaterialDatePicker<Long> datePicker =
                MaterialDatePicker.Builder.datePicker()
                        .setTitleText("选择日期")
                        .setSelection(timeMillis)
                        .build();

        datePicker.addOnPositiveButtonClickListener(this::setPeriod);
        datePicker.show(getParentFragmentManager(), "date_picker");
    }
}