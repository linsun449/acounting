package com.example.mumuaccounting;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.example.mumuaccounting.databinding.FragmentChatBinding;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ChatFragment extends Fragment {

    private FragmentChatBinding binding;
    private DBHelper dbHelper;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        binding = FragmentChatBinding.inflate(inflater, container, false);

        dbHelper = new DBHelper(requireContext());
        initChatUI();

        requireActivity().getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        requireActivity().getWindow()
                .setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
                                | WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE
                );
        return binding.getRoot();
    }

    @Override
    public void onResume() {
        super.onResume();

        binding.editTextMessage.requestFocus();
        binding.editTextMessage.post(() -> {
            InputMethodManager imm = (InputMethodManager) requireContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.showSoftInput(binding.editTextMessage, InputMethodManager.SHOW_IMPLICIT);
        });
    }
    private void initChatUI() {

        binding.buttonSend.setOnClickListener(v -> {
            String msg = binding.editTextMessage.getText().toString().trim();
            if (TextUtils.isEmpty(msg)) {
                Toast.makeText(requireContext(), "请输入内容", Toast.LENGTH_SHORT).show();
                return;
            }
            DBHelper.Record record_msg = new DBHelper.Record();
            record_msg.description = msg;
            addMessageToChat(record_msg, msg, true);
            binding.editTextMessage.setText("");
            postMessageToLLM(msg);
        });
    }

    private void postMessageToLLM(String msg){
        new Thread(() -> {
            try {
                JSONObject res = LLMApi.callDmxApi(LLMApi.API_DMX_QWEN3_8B, getString(R.string.prompt_format, msg));
                DBHelper.Record record_llm = new DBHelper.Record();
                record_llm.isRecord = 0;
                record_llm.amount = res.getDouble("金额");
                record_llm.description = res.getString("描述");
                record_llm.date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
                record_llm.type = res.getString("收支");
                record_llm.category = res.getString("类型");
                record_llm.source = "用户";
                binding.editTextMessage.post(() -> addMessageToChat(record_llm, msg, false));
            } catch (IOException | JSONException e) {
                requireActivity().runOnUiThread(() -> {
                    binding.editTextMessage.setText(msg);
                    Log.i("LLMAPI", e + "");
                    Toast.makeText(requireContext(), "请求失败：" + e, Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private View addMessageToChat(DBHelper.Record record, String user_send, boolean isUser) {
        if (isUser) {
            View card = getLayoutInflater().inflate(R.layout.item_user_send, binding.chatContainer, false);
            TextView tv = card.findViewById(R.id.use_send);
            tv.setText(record.description);
            binding.chatContainer.addView(card);
            scrollChatToBottom();
            return card;
        } else {
            View view = getLayoutInflater().inflate(R.layout.item_llm_replay, binding.chatContainer, false);
            ImageView mImage = view.findViewById(R.id.item_image);
            TextView mText = view.findViewById(R.id.item_text);
            TextView mTime = view.findViewById(R.id.item_time);
            TextView mMoney = view.findViewById(R.id.item_money);
            TextView mDescription = view.findViewById(R.id.item_description);
            LinearLayout layout = view.findViewById(R.id.label_layout);

            Integer iconRes = AccountingAdapter.CATEGORY_ICONS.get(record.category);
            if (iconRes == null) iconRes = AccountingAdapter.CATEGORY_ICONS.get("others");
            mImage.setImageResource(iconRes); mText.setText(record.category);
            mDescription.setText(record.description); mTime.setText(record.date);
            String sign = "收入".equals(record.type) ? "+" : "-";
            double amount = Math.abs(record.amount);
            if (!"收入".equals(record.type) && !"支出".equals(record.type)) mMoney.setText("0.00");
            else mMoney.setText(String.format("%s%.2f", sign, amount));
            int color = "收入".equals(record.type) ?
                    ContextCompat.getColor(requireContext(), R.color.color_income) :
                    ContextCompat.getColor(requireContext(), R.color.color_expense);
            mMoney.setTextColor(color); layout.removeAllViews();
            for (String s : record.tags) {
                TextView tagView = (TextView) LayoutInflater.from(requireContext()).inflate(R.layout.item_tag, layout, false);
                tagView.setText(s);
                layout.addView(tagView);
            }
            view.findViewById(R.id.button_edit).setOnClickListener( v -> {
                if ( "无关".equals(record.type) ) return;
                record.type = "收入".equals(record.type)?"income":"expense";
                requireActivity().getSupportFragmentManager()
                        .beginTransaction()
                        .replace(R.id.fragment_container, AddFragment.newInstance(record))
                        .commit();
                });
            view.findViewById(R.id.button_refresh).setOnClickListener( v -> {
                        binding.chatContainer.removeView(view);
                        postMessageToLLM(user_send);
                    });
            view.findViewById(R.id.button_yes).setOnClickListener( v -> {
                if ( "无关".equals(record.type) ) return;
                record.isRecord = 1;
                record.type = "收入".equals(record.type)?"income":"expense";
                if (dbHelper.insertRecord(record) != -1) {
                    Intent intent = new Intent("toHome");
                    LocalBroadcastManager.getInstance(requireContext()).sendBroadcast(intent);
                } else {
                    Toast.makeText(requireContext(), "写入失败", Toast.LENGTH_SHORT).show();
                }
            });
            binding.chatContainer.addView(view);
            scrollChatToBottom();
            return view;
        }
    }

    private void scrollChatToBottom() {
        binding.chatScrollView.post(() -> binding.chatScrollView.fullScroll(View.FOCUS_DOWN));
    }
}