package com.example.autoclockin;

import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.animation.Easing;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.DefaultValueFormatter;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.PercentFormatter;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.tabs.TabLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * 统计页面：使用现有 DBHelper.getSessions(viewName)
 * viewName: "view_day", "view_week", "view_month", "view_year"
 */
public class StatisticsFragment extends Fragment {

    private DBHelper dbHelper;
    private BarChart barChart;
    private LineChart lineChart;
    private PieChart pieChart;
    private TabLayout tabLayout;
    private TextView tvCurrentPeriod;
    private Calendar cal = Calendar.getInstance();

    private final SimpleDateFormat hourFmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat dayFmt = new SimpleDateFormat("MM-dd", Locale.getDefault());
    private final SimpleDateFormat monthFmt = new SimpleDateFormat("MM月", Locale.getDefault());


    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistics, container, false);

        dbHelper = new DBHelper(requireContext());
        barChart = view.findViewById(R.id.barChart);
        lineChart = view.findViewById(R.id.lineChart);
        pieChart = view.findViewById(R.id.pieChart);
        tabLayout = view.findViewById(R.id.tab_period);
        tvCurrentPeriod = view.findViewById(R.id.tv_current_period);
        tvCurrentPeriod.setOnClickListener(v -> showCustomPeriodPicker());

        setupTabs();
        tabLayout.getTabAt(0).select();
        cal = Calendar.getInstance();
        loadCustomPeriod("view_day");
        updateCurrentPeriod();

        return view;
    }

    private void showCustomPeriodPicker() {
        MaterialDatePicker<Long> datePicker =
                MaterialDatePicker.Builder.datePicker()
                        .setTitleText("选择日期")
                        .setSelection(cal.getTimeInMillis())
                        .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {

            int selectedTab = tabLayout.getSelectedTabPosition(); // 0:日, 1:周, 2:月, 3:年
            cal.setTimeInMillis(selection);

            switch (selectedTab) {
                case 0 -> // 日
                        loadCustomPeriod(DBHelper.VIEW_DAY);
                case 1 -> // 周
                        loadCustomPeriod(DBHelper.VIEW_WEEK);
                case 2 -> // 月
                        loadCustomPeriod(DBHelper.VIEW_MONTH);
                case 3 -> // 年
                        loadCustomPeriod(DBHelper.VIEW_YEAR);
            }
        });

        datePicker.show(getParentFragmentManager(), "date_picker");
    }


    private void updateCurrentPeriod() {
        String year = cal.get(Calendar.YEAR) + "年";
        String month = monthFmt.format(cal.getTime());
        String week = "  第" + cal.get(Calendar.WEEK_OF_MONTH) + "周";
        String day = cal.get(Calendar.DATE) + "日";
        String text = year + month + day  + week;

        tvCurrentPeriod.setText(text);
    }

    private void setupTabs() {
        tabLayout.addTab(tabLayout.newTab().setText("日"));
        tabLayout.addTab(tabLayout.newTab().setText("周"));
        tabLayout.addTab(tabLayout.newTab().setText("月"));
        tabLayout.addTab(tabLayout.newTab().setText("年"));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0 -> loadCustomPeriod("view_day");
                    case 1 -> loadCustomPeriod("view_week");
                    case 2 -> loadCustomPeriod("view_month");
                    case 3 -> loadCustomPeriod("view_year");
                }
                updateCurrentPeriod();
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    private void loadPeriodCharts(List<WorkSession> sessions, String viewName) {
        if (sessions == null || sessions.isEmpty()) {
            barChart.clear();
            lineChart.clear();
            pieChart.clear();
            barChart.setNoDataText("暂无数据");
            lineChart.setNoDataText("暂无数据");
            pieChart.setNoDataText("暂无数据");
            return;
        }

        // ---- 排序 ----
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            sessions.sort(Comparator.comparingLong(s -> s.startTime));
        }
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(this.cal.getTimeInMillis());
        Map<String, Float> aggregate = new LinkedHashMap<>();

        // ====================================================================================
        // 📅 聚合逻辑：按日 / 周 / 月 / 年统计
        // ====================================================================================
        if ("view_day".equals(viewName)) {
            for (WorkSession s : sessions) {
                long end = s.isOngoing ? System.currentTimeMillis() :
                        (s.endTime == null ? System.currentTimeMillis() : s.endTime);
                float hours = (end - s.startTime) / 3600000f;
                String label = hourFmt.format(new Date(s.startTime));
                aggregate.put(label, aggregate.getOrDefault(label, 0f) + hours);
            }
        } else if ("view_week".equals(viewName)) {
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
            List<String> keys = new ArrayList<>();
            for (int i = 0; i < 7; i++) {
                keys.add(dayFmt.format(cal.getTime()));
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }
            for (String k : keys) aggregate.put(k, 0f);
            for (WorkSession s : sessions) {
                long end = s.isOngoing ? System.currentTimeMillis() :
                        (s.endTime == null ? System.currentTimeMillis() : s.endTime);
                float hours = (end - s.startTime) / 3600000f;
                String dayLabel = dayFmt.format(new Date(s.startTime));
                if (aggregate.containsKey(dayLabel))
                    aggregate.put(dayLabel, aggregate.get(dayLabel) + hours);
            }
        } else if ("view_month".equals(viewName)) {
            Map<Integer, Float> tmp = new TreeMap<>();
            int maxWeek = cal.getActualMaximum(Calendar.WEEK_OF_MONTH);
            for (int i = 1; i <= maxWeek; i++) tmp.put(i, 0f);
            for (WorkSession s : sessions) {
                cal.setTimeInMillis(s.startTime);
                int weekIndex = cal.get(Calendar.WEEK_OF_MONTH);
                long end = s.isOngoing ? System.currentTimeMillis() :
                        (s.endTime == null ? System.currentTimeMillis() : s.endTime);
                float hours = (end - s.startTime) / 3600000f;
                tmp.put(weekIndex, tmp.getOrDefault(weekIndex, 0f) + hours);
            }
            for (Map.Entry<Integer, Float> e : tmp.entrySet()) {
                aggregate.put("第" + e.getKey() + "周", e.getValue());
            }
        } else { // 年视图
            Map<Integer, Float> tmp = new TreeMap<>();
            for (int m = 1; m <= 12; m++) tmp.put(m, 0f);
            for (WorkSession s : sessions) {
                cal.setTimeInMillis(s.startTime);
                int month = cal.get(Calendar.MONTH) + 1;
                long end = s.isOngoing ? System.currentTimeMillis() :
                        (s.endTime == null ? System.currentTimeMillis() : s.endTime);
                float hours = (end - s.startTime) / 3600000f;
                tmp.put(month, tmp.getOrDefault(month, 0f) + hours);
            }
            for (Map.Entry<Integer, Float> e : tmp.entrySet()) {
                aggregate.put(e.getKey() + "月", e.getValue());
            }
        }

        // ====================================================================================
        // 🎨 颜色与数据准备
        // ====================================================================================
        List<BarEntry> barEntries = new ArrayList<>();
        List<Entry> lineEntries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        List<Integer> segmentColors = new ArrayList<>();

        int idx = 0;
        float cumulative = 0f;
        for (Map.Entry<String, Float> e : aggregate.entrySet()) {
            float hours = e.getValue();
            barEntries.add(new BarEntry(idx, hours));
            cumulative += hours;
            lineEntries.add(new Entry(idx, cumulative));
            labels.add(e.getKey());

            // 柔和色彩方案
            float hue = (idx * 45f) % 360f;
            segmentColors.add(Color.HSVToColor(new float[]{hue, 0.5f, 0.95f}));
            idx++;
        }

        // ====================================================================================
        // 📊 柱状图
        // ====================================================================================
        BarDataSet barSet = new BarDataSet(barEntries, "单位工时（小时）");
        barSet.setColors(segmentColors);
        barSet.setValueTextSize(12f);
        barSet.setValueTextColor(Color.DKGRAY);
        BarData barData = new BarData(barSet);
        barData.setBarWidth(0.6f);

        barChart.setData(barData);
        barChart.setFitBars(true);
        barChart.getDescription().setEnabled(false);
        barChart.getXAxis().setGranularity(1f);
        barChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        barChart.getXAxis().setLabelRotationAngle(-30f);
        barChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        barChart.getAxisRight().setEnabled(false);
        barChart.getAxisLeft().setDrawGridLines(false);
        barChart.getLegend().setTextSize(12f);
        barChart.animateY(800, Easing.EaseInOutQuad);
        barChart.invalidate();

        // ====================================================================================
        // 📈 折线图
        // ====================================================================================
        LineDataSet lineSet = new LineDataSet(lineEntries, "累计工时（小时）");
        lineSet.setColor(Color.parseColor("#FF9800"));
        lineSet.setCircleColor(Color.parseColor("#F57C00"));
        lineSet.setValueFormatter(new DefaultValueFormatter(2));
        lineSet.setLineWidth(2.3f);
        lineSet.setCircleRadius(4f);
        lineSet.setValueTextSize(12f);
        lineSet.setValueTextColor(Color.DKGRAY);
        lineSet.setMode(LineDataSet.Mode.LINEAR);
        lineSet.setDrawFilled(true);
        lineSet.setFillAlpha(50);
        lineSet.setFillColor(Color.parseColor("#FFF3E0"));

        for (int i = 0; i < labels.size(); i++) {
            Log.d("ChartLabel", i + " -> " + labels.get(i));
        }
        for (Entry entry : lineEntries) {
            Log.d("ChartEntry", "x: " + entry.getX() + ", y: " + entry.getY());
        }


        lineChart.setData(new LineData(lineSet));
        lineChart.getDescription().setEnabled(false);

        lineChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        lineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        lineChart.getXAxis().setLabelRotationAngle(-30f);
        lineChart.getXAxis().setGranularity(1f); // 保证标签间隔为1，不出现中间值
        lineChart.getXAxis().setGranularityEnabled(true);
        lineChart.getXAxis().setLabelCount(labels.size(), true); // 强制标签数和labels数量一致

        lineChart.getAxisRight().setEnabled(false);
        lineChart.getAxisLeft().setDrawGridLines(false);
        lineChart.getLegend().setTextSize(12f);
        lineChart.animateX(800, Easing.EaseInOutQuad);
        lineChart.invalidate();

        // ====================================================================================
        // 🍩 饼图
        // ====================================================================================
        List<PieEntry> pieEntries = new ArrayList<>();
        float totalWorkHours = 0f;
        for (float v : aggregate.values()) totalWorkHours += v;

        for (Map.Entry<String, Float> e : aggregate.entrySet()) {
            float value = e.getValue() > 0f ? e.getValue() : 0.0001f;
            pieEntries.add(new PieEntry(value, e.getKey()));
        }

        float totalHours = switch (viewName) {
            case DBHelper.VIEW_DAY -> 24f;
            case DBHelper.VIEW_WEEK -> 7 * 24f;
            case DBHelper.VIEW_MONTH -> cal.getActualMaximum(Calendar.DAY_OF_MONTH) * 24f;
            case DBHelper.VIEW_YEAR -> cal.getActualMaximum(Calendar.DAY_OF_YEAR) * 24f;
            default -> 0f;
        };

        float remaining = Math.max(0f, totalHours - totalWorkHours);
        pieEntries.add(new PieEntry(remaining, "休息时间"));

        List<Integer> pieColors = new ArrayList<>(segmentColors);
        pieColors.add(Color.parseColor("#BDBDBD"));

        PieDataSet pieSet = new PieDataSet(pieEntries, "");
        pieSet.setColors(pieColors);
        pieSet.setValueTextSize(12f);
        pieSet.setValueTextColor(Color.DKGRAY);
        pieSet.setSliceSpace(2f);
        pieSet.setValueFormatter(new PercentFormatter(pieChart));

        // ---- 外部标签 + 自动避让 ----
        pieSet.setXValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
        pieSet.setYValuePosition(PieDataSet.ValuePosition.OUTSIDE_SLICE);
        pieSet.setValueLinePart1OffsetPercentage(80f);
        pieSet.setValueLinePart1Length(0.35f);
        pieSet.setValueLinePart2Length(0.4f);
        pieSet.setValueLineColor(Color.DKGRAY);

        pieChart.setUsePercentValues(true);
        pieChart.getDescription().setEnabled(false);
        pieChart.setDrawEntryLabels(false);
        pieChart.setHoleRadius(48f);
        pieChart.setTransparentCircleRadius(52f);
        pieChart.setCenterText("时间分布");
        pieChart.setCenterTextSize(14f);
        pieChart.setCenterTextColor(Color.DKGRAY);
        pieChart.animateY(800, Easing.EaseInOutQuad);
        pieChart.getLegend().setEnabled(false);
        pieChart.setData(new PieData(pieSet));
        pieChart.invalidate();
    }

    private void loadCustomPeriod(String viewName) {
        long startTime = 0, endTime = 0;
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(this.cal.getTimeInMillis());
        switch (viewName) {
            case DBHelper.VIEW_DAY:
                startTime = DBHelper.getMidnight(cal);
                endTime = startTime + 24L*60*60*1000 - 1;
                break;
            case DBHelper.VIEW_WEEK:
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                startTime = DBHelper.getMidnight(cal);
                endTime = startTime + 7L*24*60*60*1000 - 1;
                break;
            case DBHelper.VIEW_MONTH:
                cal.set(Calendar.DAY_OF_MONTH, 1);
                startTime = DBHelper.getMidnight(cal);
                int daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
                endTime = startTime + daysInMonth*24L*60*60*1000 - 1;
                break;
            case DBHelper.VIEW_YEAR:
                cal.set(Calendar.DAY_OF_YEAR, 1);
                startTime = DBHelper.getMidnight(cal);
                int daysInYear = cal.getActualMaximum(Calendar.DAY_OF_YEAR);
                endTime = startTime + daysInYear*24L*60*60*1000 - 1;
                break;
        }

        List<WorkSession> sessions = dbHelper.getSessionsByCustomPeriod(startTime, endTime);
        loadPeriodCharts(sessions, viewName);
        updateCurrentPeriod();
    }

}
