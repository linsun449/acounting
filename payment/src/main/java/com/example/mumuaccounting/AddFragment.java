package com.example.mumuaccounting;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Rect;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;
import android.view.Window;
import android.view.WindowManager;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.example.mumuaccounting.databinding.FragmentAddBinding;
import com.google.android.material.chip.Chip;
import com.google.android.material.datepicker.CalendarConstraints;
import com.google.android.material.datepicker.DateValidatorPointBackward;
import com.google.android.material.datepicker.MaterialDatePicker;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.timepicker.MaterialTimePicker;
import com.google.android.material.timepicker.TimeFormat;
import com.google.gson.Gson;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class AddFragment extends Fragment implements View.OnClickListener {

    private static final String ARG_RECORD = "RECORD";
    private FragmentAddBinding binding;
    private ImageAdapter adapter;
    private DBHelper dbHelper;

    private String currentType = "用户";
    private int currentCategory = 0;

    // 用于动态引用
    private Chip dateChip, timeChip;
    private Chip typeChip;

    public static int[] images_payment = {
            R.drawable.ic_svg_cloth, R.drawable.ic_svg_beauty,
            R.drawable.ic_svg_eating, R.drawable.ic_svg_fruit, R.drawable.ic_svg_snack,
            R.drawable.ic_svg_house,
            R.drawable.ic_svg_car,
            R.drawable.ic_svg_daily_use, R.drawable.ic_svg_house_use, R.drawable.ic_svg_education,
            R.drawable.ic_svg_game, R.drawable.ic_svg_health, R.drawable.ic_svg_electron,
            R.drawable.ic_svg_couple,
            R.drawable.ic_svg_other
    };
    public static int[] images_income = {
            R.drawable.ic_svg_salary, R.drawable.ic_svg_award, R.drawable.ic_svg_packet,
            R.drawable.ic_svg_partjob, R.drawable.ic_svg_other
    };

    public static String[] description_payment = {
            "服装", "美妆",
            "餐饮", "水果", "零食",
            "居住",
            "交通",
            "日用", "家用", "教育", "娱乐", "健康", "电子", "恋爱",
            "其他"
    };
    public static String[] description_income = {
            "工资", "奖金", "红包", "兼职", "其他"
    };

    private StringBuffer inputs;
    private long initId = 0;

    private ViewTreeObserver.OnGlobalLayoutListener keyboardLayoutListener;

    public static AddFragment newInstance(DBHelper.Record record) {
        AddFragment fragment = new AddFragment();
        Bundle args = new Bundle();
        args.putString(ARG_RECORD, new Gson().toJson(record));
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentAddBinding.inflate(inflater, container, false);
        setupTabs();
        createTimeChip();
        createTypeChip();
        createAddLabelChip();

        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        if (getArguments() != null) {
            DBHelper.Record record = new Gson().fromJson(
                    getArguments().getString(ARG_RECORD), DBHelper.Record.class);
            dateChip.setText(record.date.split(" ")[0]);
            timeChip.setText(record.date.split(" ")[1]);
            if("income".equals(record.type)){
                for (int i = 0; i < description_income.length; i++) {
                    if(description_income[i].equals(record.category)) {
                        currentCategory = i;break;
                    }
                }
                Objects.requireNonNull(binding.tabType.getTabAt(1)).select();
                dbHelper = new DBHelper(requireContext());
                adapter = new ImageAdapter(requireContext(), images_income, description_income);
            } else {
                for (int i = 0; i < description_payment.length; i++) {
                    if(description_payment[i].equals(record.category)){
                        currentCategory = i;break;
                    }
                }
                dbHelper = new DBHelper(requireContext());
                adapter = new ImageAdapter(requireContext(), images_payment, description_payment);
            }
            inputs = new StringBuffer(String.format("%.2f", record.amount));
            binding.discription.setText(record.description);
            initId = record.id;
        } else {
            dbHelper = new DBHelper(requireContext());
            adapter = new ImageAdapter(requireContext(), images_payment, description_payment);
            inputs = new StringBuffer("0");
        }
        show();
        setListener();

        adapter.selected_id = currentCategory;
        binding.payType.setAdapter(adapter);
        binding.payType.setOnItemClickListener((parent, v, position, id) -> adapter.setSelected(position));

        keyboardLayoutListener = new ViewTreeObserver.OnGlobalLayoutListener() {
            private boolean isKeyboardShown = false;

            @Override
            public void onGlobalLayout() {
                // 🔒 安全检查：防止 binding 为 null
                if (binding == null) return;

                Rect r = new Rect();
                binding.getRoot().getWindowVisibleDisplayFrame(r);
                int screenHeight = binding.getRoot().getRootView().getHeight();
                int keypadHeight = screenHeight - r.bottom;

                if (keypadHeight > screenHeight * 0.15) {
                    if (!isKeyboardShown) {
                        binding.keybordNumber.setVisibility(View.GONE);
                        isKeyboardShown = true;
                    }
                } else {
                    if (isKeyboardShown) {
                        binding.keybordNumber.setVisibility(View.VISIBLE);
                        isKeyboardShown = false;
                    }
                }
            }
        };

        binding.getRoot().getViewTreeObserver().addOnGlobalLayoutListener(keyboardLayoutListener);
    }
    private void setupTabs() {
        binding.tabType.addTab(binding.tabType.newTab().setText("支出"));
        binding.tabType.addTab(binding.tabType.newTab().setText("收入"));

        binding.tabType.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                switch (tab.getPosition()) {
                    case 0 -> {
                        adapter = new ImageAdapter(requireContext(), images_payment, description_payment);
                        binding.payType.setAdapter(adapter);
                        binding.payType.setOnItemClickListener((parent, v, position, id) -> adapter.setSelected(position));
                    }
                    case 1 -> {
                        adapter = new ImageAdapter(requireContext(), images_income, description_income);
                        binding.payType.setAdapter(adapter);
                        binding.payType.setOnItemClickListener((parent, v, position, id) -> adapter.setSelected(position));
                    }
                }
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }
    private void createTimeChip() {
        String currentTime = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
        dateChip = (Chip) LayoutInflater.from(requireContext())
                .inflate(R.layout.item_chip, binding.labelLayoutFix, false);
        dateChip.setText(currentTime.split(" ")[0]);
        dateChip.setChipIcon(ContextCompat.getDrawable(requireContext(), R.drawable.ic_calendar));
        dateChip.setOnClickListener(v -> showDatePicker());
        binding.labelLayoutFix.addView(dateChip);

        timeChip = (Chip) LayoutInflater.from(requireContext())
                .inflate(R.layout.item_chip, binding.labelLayoutFix, false);
        timeChip.setText(currentTime.split(" ")[1]);
        timeChip.setChipIcon(ContextCompat.getDrawable(requireContext(), R.drawable.ic_clock));
        timeChip.setOnClickListener(v -> showTimePicker());
        binding.labelLayoutFix.addView(timeChip);
    }

    private void createTypeChip() {
        typeChip = (Chip) LayoutInflater.from(requireContext())
                .inflate(R.layout.item_chip, binding.labelLayoutFix, false);
        typeChip.setText(currentType);
        typeChip.setChipIcon(ContextCompat.getDrawable(requireContext(), R.drawable.ic_type));
        typeChip.setOnClickListener(v -> showTypePicker());
        binding.labelLayoutFix.addView(typeChip);
    }

    private void createAddLabelChip() {
        Chip addChip = (Chip) LayoutInflater.from(requireContext())
                .inflate(R.layout.item_chip, binding.labelLayoutFix, false);
        addChip.setText("添加标签");
        addChip.setChipIcon(ContextCompat.getDrawable(requireContext(), R.drawable.ic_add));
        addChip.setOnClickListener(v -> showAddTagDialog());
        binding.labelLayout.addView(addChip);
    }




    private void showDatePicker() {
        long today = MaterialDatePicker.todayInUtcMilliseconds();

        CalendarConstraints constraints = new CalendarConstraints.Builder()
                .setEnd(today)
                .setValidator(DateValidatorPointBackward.before(today))
                .build();

        MaterialDatePicker<Long> datePicker = MaterialDatePicker.Builder.datePicker()
                .setTitleText("选择日期")
                .setSelection(today)
                .setCalendarConstraints(constraints)
                .build();

        datePicker.addOnPositiveButtonClickListener(selection -> {
            String formatted = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
                    .format(new java.util.Date(selection));
            dateChip.setText(formatted);
        });

        datePicker.show(getParentFragmentManager(), "DATE_PICKER");
    }

    private void showTimePicker() {
        Calendar now = Calendar.getInstance();
        int defaultHour = now.get(Calendar.HOUR_OF_DAY);
        int defaultMinute = now.get(Calendar.MINUTE);

        MaterialTimePicker timePicker = new MaterialTimePicker.Builder()
                .setTimeFormat(TimeFormat.CLOCK_24H)
                .setHour(defaultHour)
                .setMinute(defaultMinute)
                .setTitleText("选择时间")
                .build();

        timePicker.addOnPositiveButtonClickListener(dialog -> {
            timeChip.setText(String.format("%02d:%02d", timePicker.getHour(), timePicker.getMinute()));
        });

        timePicker.show(getParentFragmentManager(), "TIME_PICKER");
    }

    private void showTypePicker() {
        List<String> list = Arrays.asList("用户", "支付宝", "微信");
        int defaultIndex = list.indexOf(currentType);
        if (defaultIndex == -1) defaultIndex = 0;

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("来源")
                .setSingleChoiceItems(
                        list.toArray(new CharSequence[0]),
                        defaultIndex,
                        (dialog, which) -> {
                            String selected = list.get(which);
                            typeChip.setText(selected);
                            currentType = selected;
                            dialog.dismiss();
                        }
                )
                .setNegativeButton("取消", null)
                .show();
    }

    private void showAddTagDialog() {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(requireContext());
        final AppCompatEditText editText = new AppCompatEditText(requireContext());
        editText.setHint("输入标签");
        editText.setSingleLine(true);
        editText.setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12));
        editText.setImeOptions(EditorInfo.IME_ACTION_DONE);
        editText.setInputType(InputType.TYPE_CLASS_TEXT);

        builder.setView(editText)
                .setTitle("添加标签")
                .setPositiveButton("确认", (dialog, which) -> {
                    String label = editText.getText().toString().trim();
                    if (!TextUtils.isEmpty(label)) {
                        addTag(label);
                    }
                })
                .setNegativeButton("取消", null);

        AlertDialog dialog = builder.create();
        Window window = dialog.getWindow();
        if (window != null) {
            window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
        }

        dialog.setOnShowListener(d -> editText.post(() -> {
            editText.setFocusable(true);
            editText.setFocusableInTouchMode(true);
            editText.requestFocus();
            InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.showSoftInput(editText, InputMethodManager.SHOW_IMPLICIT);
        }));
        editText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                String label = editText.getText().toString().trim();
                if (!TextUtils.isEmpty(label)) {
                    addTag(label);
                    dialog.dismiss();
                }
                return true;
            }
            return false;
        });
        dialog.show();
    }

    private void addTag(String labelText) {
        Chip chip = (Chip) LayoutInflater.from(requireContext())
                .inflate(R.layout.item_chip, binding.labelLayoutFix, false);
        chip.setText(labelText);
        chip.setCloseIconVisible(true);
        chip.setCloseIconTintResource(android.R.color.white);
        chip.setOnCloseIconClickListener(v -> binding.labelLayout.removeView(chip));
        int insertIndex = binding.labelLayout.getChildCount() - 1;
        binding.labelLayout.addView(chip, insertIndex);
    }

    public void SaveToDatabase() {
        DBHelper.Record dats = new DBHelper.Record();
        dats.id = initId;
        dats.amount = Double.parseDouble(inputs.toString());
        dats.date = dateChip.getText() + " " + timeChip.getText();
        dats.source = currentType;
        dats.isRecord = 1;
        if(binding.tabType.getSelectedTabPosition() == 0){
            dats.type = "expense";
            dats.category = description_payment[adapter.selected_id];
        }else {
            dats.type = "income";
            dats.category = description_income[adapter.selected_id];
        }
        dats.description = binding.discription.getText().toString();
        dats.tags = new ArrayList<>();

        for (int i = 0; i < binding.labelLayout.getChildCount() - 1; i++) {
            View child = binding.labelLayout.getChildAt(i);
            if (child instanceof Chip) {
                Chip chip = (Chip) child;
                dats.tags.add(chip.getText().toString());
            }
        }
        if (initId > 0 && dbHelper.updateRecord(dats)){
            Intent intent = new Intent("toHome");
            LocalBroadcastManager.getInstance(requireContext()).sendBroadcast(intent);
        } else if (initId == 0 && dbHelper.insertRecord(dats) != -1) {
            Intent intent = new Intent("toHome");
            LocalBroadcastManager.getInstance(requireContext()).sendBroadcast(intent);
        } else {
            Toast.makeText(requireContext(), "写入失败", Toast.LENGTH_SHORT).show();
        }
    }

    public void setListener(){
        binding.board0.setOnClickListener(this);
        binding.board1.setOnClickListener(this);
        binding.board2.setOnClickListener(this);
        binding.board3.setOnClickListener(this);
        binding.board4.setOnClickListener(this);
        binding.board5.setOnClickListener(this);
        binding.board6.setOnClickListener(this);
        binding.board7.setOnClickListener(this);
        binding.board8.setOnClickListener(this);
        binding.board9.setOnClickListener(this);
        binding.boardDot.setOnClickListener(this);
        binding.boardClear.setOnClickListener( v -> {
            int cnt = inputs.length();
            if(cnt > 0) {
                inputs.deleteCharAt(cnt - 1);
                show();
            }
        });
        binding.boardSave.setOnClickListener(v ->{
            try {
                SaveToDatabase();
            } catch (NumberFormatException e) {
                binding.textViewDisplay.setTextColor(Color.RED);
                Animation shake = AnimationUtils.loadAnimation(getContext(), R.anim.shake);
                shake.setDuration(50);
                shake.setRepeatCount(10);
                shake.setRepeatMode(Animation.REVERSE);
                binding.textViewDisplay.startAnimation(shake);
                binding.textViewDisplay.postDelayed(() -> {
                    binding.textViewDisplay.setTextColor(Color.GRAY);
                    binding.textViewDisplay.clearAnimation();
                }, 500);
            }
        });
    }

    public void show(){
        binding.textViewDisplay.setText(inputs.toString());
    }


    private int dpToPx(int dp) {
        return Math.round(dp * getResources().getDisplayMetrics().density);
    }

    @Override
    public void onClick(View v) {
        inputs.append(((Button)v).getText());
        show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (keyboardLayoutListener != null && binding != null) {
            binding.getRoot().getViewTreeObserver().removeOnGlobalLayoutListener(keyboardLayoutListener);
        }

        binding = null;
    }
}