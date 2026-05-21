package com.example.mumuaccounting;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.mumuaccounting.databinding.FragmentPaymentStaticsBinding;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.CombinedData;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.highlight.Highlight;
import com.github.mikephil.charting.listener.ChartTouchListener;
import com.github.mikephil.charting.listener.OnChartGestureListener;
import com.github.mikephil.charting.listener.OnChartValueSelectedListener;
import com.github.mikephil.charting.utils.ColorTemplate;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaymentStaticsFragment extends Fragment {

    private DBHelper dbHelper;

    private String currentGranularity = "daily"; // daily, monthly, yearly
    private List<String> xAxisLabels = new ArrayList<>();
    private Map<String, List<DBHelper.Record>> dateToRecordsMap = new HashMap<>();

    private int currentOffset = 0;
    private static final int LOAD_UNIT_COUNT = 12; // 每次加载12个单位
    private boolean isLoading = false;
    private FragmentPaymentStaticsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPaymentStaticsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        dbHelper = new DBHelper(requireContext());

        setupCombinedChart();
        setupPieChart();

        binding.radioGroupGranularity.setOnCheckedChangeListener((group, checkedId) -> {
            if (checkedId == R.id.rbDaily) currentGranularity = "daily";
            else if (checkedId == R.id.rbMonthly) currentGranularity = "monthly";
            else if (checkedId == R.id.rbYearly) currentGranularity = "yearly";
            resetAndLoad();
        });

        resetAndLoad();
    }

    private void resetAndLoad() {
        currentOffset = 0;
        xAxisLabels.clear();
        dateToRecordsMap.clear();
        loadChartData(0);
    }

    private void setupCombinedChart() {
        binding.combinedChart.getDescription().setEnabled(false);
        binding.combinedChart.setDrawGridBackground(false);
        binding.combinedChart.setDrawBarShadow(false);
        binding.combinedChart.setHighlightFullBarEnabled(false);
        binding.combinedChart.setPinchZoom(false);
        binding.combinedChart.setScaleEnabled(true);
        binding.combinedChart.setVisibleXRangeMaximum(10); // 最多同时显示10个单位

        XAxis xAxis = binding.combinedChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));

        YAxis leftAxis = binding.combinedChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        binding.combinedChart.getAxisRight().setEnabled(false);

        binding.combinedChart.setOnChartValueSelectedListener(new OnChartValueSelectedListener() {
            @Override
            public void onValueSelected(Entry e, Highlight h) {
                int index = (int) e.getX();
                if (index >= 0 && index < xAxisLabels.size()) {
                    String key = xAxisLabels.get(index);
                    updatePieChartForTimeKey(key);
                }
            }

            @Override
            public void onNothingSelected() {
                updatePieChartForTimeKey(null);
            }
        });

        binding.combinedChart.setOnChartGestureListener(new OnChartGestureListener() {
            @Override
            public void onChartGestureStart(MotionEvent me, ChartTouchListener.ChartGesture lastPerformedGesture) {}

            @Override
            public void onChartGestureEnd(MotionEvent me, ChartTouchListener.ChartGesture lastPerformedGesture) {
                if (isLoading) return;
                float lowestVisibleX = binding.combinedChart.getLowestVisibleX();
                if (lowestVisibleX <= 2f) { // 靠近最左侧
                    currentOffset += LOAD_UNIT_COUNT;
                    loadChartData(currentOffset);
                }
            }

            @Override
            public void onChartLongPressed(MotionEvent me) {}

            @Override
            public void onChartDoubleTapped(MotionEvent me) {}

            @Override
            public void onChartSingleTapped(MotionEvent me) {}

            @Override
            public void onChartFling(MotionEvent me1, MotionEvent me2, float velocityX, float velocityY) {}

            @Override
            public void onChartScale(MotionEvent me, float scaleX, float scaleY) {}

            @Override
            public void onChartTranslate(MotionEvent me, float dX, float dY) {}
        });
    }

    private void setupPieChart() {
        binding.pieChartExpense.getDescription().setEnabled(false);
        binding.pieChartExpense.setHoleRadius(50f);
        binding.pieChartExpense.setRotationEnabled(true);
        binding.pieChartExpense.setUsePercentValues(true);
    }

    private void loadChartData(int offset) {
        if (isLoading) return;
        isLoading = true;
        binding.progressBar.setVisibility(View.VISIBLE);

        String viewName = switch (currentGranularity) {
            case "daily" -> DBHelper.VIEW_SUMMARY_DAILY;
            case "yearly" -> DBHelper.VIEW_SUMMARY_YEARLY;
            default -> DBHelper.VIEW_SUMMARY_MONTHLY;
        };

        ArrayList<DBHelper.Statics> newData = dbHelper.queryStaticsView(viewName, offset, LOAD_UNIT_COUNT);
        if (newData.isEmpty() && offset > 0) {
            isLoading = false;
            binding.progressBar.setVisibility(View.GONE);
            return;
        }

        Collections.reverse(newData); // 从旧到新

        boolean isFirstLoad = (offset == 0);
        if (isFirstLoad) {
            xAxisLabels.clear();
            dateToRecordsMap.clear();
        }

        for (int i = newData.size() - 1; i >= 0; i--) {
            DBHelper.Statics s = newData.get(i);
            String key = s.date;
            xAxisLabels.add(0, key);
            dateToRecordsMap.put(key, queryRecordsByTimeKey(key));
        }

        CombinedData data = buildCombinedData();
        binding.combinedChart.setData(data);
        binding.combinedChart.notifyDataSetChanged();
        binding.combinedChart.invalidate();

        if (isFirstLoad) {
            binding.combinedChart.moveViewToX(xAxisLabels.size() - 1);
        }

        isLoading = false;
        binding.progressBar.setVisibility(View.GONE);

        if (isFirstLoad) updatePieChartForTimeKey(null);
    }

    private List<DBHelper.Record> queryRecordsByTimeKey(String timeKey) {
        String whereClause = switch (currentGranularity){
            case "daily" -> "substr(" + DBHelper.COL_DATE + ",1,10) = ?";
            case "yearly" -> "substr(" + DBHelper.COL_DATE + ",1,7) = ?";
            default -> "substr(" + DBHelper.COL_DATE + ",1,4) = ?";
        };
        return dbHelper.queryRecords(whereClause, new String[]{timeKey}, null);
    }

    private CombinedData buildCombinedData() {
        List<BarEntry> incomeEntries = new ArrayList<>();
        List<BarEntry> expenseEntries = new ArrayList<>();
        List<Entry> balanceEntries = new ArrayList<>();

        for (int i = 0; i < xAxisLabels.size(); i++) {
            String key = xAxisLabels.get(i);
            double income = 0, expense = 0;

            for (DBHelper.Record r : dateToRecordsMap.getOrDefault(key, new ArrayList<>())) {
                if ("income".equals(r.type)) income += r.amount;
                else if ("expense".equals(r.type)) expense += r.amount;
            }

            float balance = (float) (income - expense);
            incomeEntries.add(new BarEntry(i, (float) income));      // 向上
            expenseEntries.add(new BarEntry(i, (float) -expense));   // 向下（负值）
            balanceEntries.add(new Entry(i, balance));
        }

        // 柱状图数据集
        BarDataSet incomeSet = new BarDataSet(incomeEntries, "收入");
        incomeSet.setColor(ContextCompat.getColor(requireContext(), R.color.color_income));
        incomeSet.setDrawValues(true);
        incomeSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.color_income));

        BarDataSet expenseSet = new BarDataSet(expenseEntries, "支出");
        expenseSet.setColor(ContextCompat.getColor(requireContext(), R.color.color_expense));
        expenseSet.setDrawValues(true);
        expenseSet.setValueTextColor(ContextCompat.getColor(requireContext(), R.color.color_expense));

        BarData barData = new BarData(incomeSet, expenseSet);
        barData.setBarWidth(0.4f);

        // 折线图数据集
        LineDataSet balanceSet = new LineDataSet(balanceEntries, "结余");
        balanceSet.setColor(0xFF2196F3);
        balanceSet.setCircleColor(0xFF2196F3);
        balanceSet.setLineWidth(2f);
        balanceSet.setCircleRadius(3f);
        balanceSet.setDrawValues(true);
        balanceSet.setValueTextColor(0xFF2196F3);

        LineData lineData = new LineData(balanceSet);

        CombinedData combinedData = new CombinedData();
        combinedData.setData(barData);
        combinedData.setData(lineData);

        // ===== X 轴标签 =====
        XAxis xAxis = binding.combinedChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(xAxisLabels));
        xAxis.setGranularity(1f);
        xAxis.setAxisMinimum(-0.5f);
        xAxis.setAxisMaximum(xAxisLabels.size() - 0.5f);
        xAxis.setLabelRotationAngle(-15f);

        YAxis leftAxis = binding.combinedChart.getAxisLeft();
        leftAxis.setDrawZeroLine(true);
        leftAxis.setZeroLineColor(Color.GRAY);
        leftAxis.setZeroLineWidth(1.2f);

        binding.combinedChart.getAxisRight().setEnabled(false);

        return combinedData;
    }


    private void updatePieChartForTimeKey(String timeKey) {
        List<DBHelper.Record> expenses = timeKey == null ?
                dbHelper.queryRecords(DBHelper.COL_TYPE + " = ?", new String[]{"expense"}, null) :
                dateToRecordsMap.getOrDefault(timeKey, new ArrayList<>());

        Map<String, Double> categorySum = new HashMap<>();
        for (DBHelper.Record r : expenses) {
            String cat = r.category == null || r.category.trim().isEmpty() ? "其他" : r.category;
            categorySum.put(cat, categorySum.getOrDefault(cat, 0.0) + r.amount);
        }

        List<PieEntry> entries = new ArrayList<>();
        List<Integer> colors = new ArrayList<>();

        if (categorySum.isEmpty()) {
            entries.add(new PieEntry(1f, "无支出"));
            colors.add(0xFF9E9E9E);
        } else {
            for (Map.Entry<String, Double> entry : categorySum.entrySet()) {
                entries.add(new PieEntry(entry.getValue().floatValue(), entry.getKey()));
                colors.add(ColorTemplate.MATERIAL_COLORS[entries.size() % ColorTemplate.MATERIAL_COLORS.length]);
            }
        }

        PieDataSet dataSet = new PieDataSet(entries, "");
        dataSet.setColors(colors);
        dataSet.setValueTextSize(11f);
        dataSet.setSliceSpace(2f);

        binding.pieChartExpense.setData(new PieData(dataSet));
        binding.pieChartExpense.invalidate();

        if (timeKey == null) {
            binding.tvPieTitle.setText("全部支出分类分布");
        } else {
            String prefix = "daily".equals(currentGranularity) ? "当日" :
                    "monthly".equals(currentGranularity) ? "当月" : "当年";
            binding.tvPieTitle.setText(prefix + "（" + timeKey + "）支出分类");
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        if (dbHelper != null) {
            dbHelper.close();
        }
    }
}