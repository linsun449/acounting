package com.example.mumuaccounting;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.os.Build;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class AlipayNotificationListener extends NotificationListenerService {

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if ("com.eg.android.AlipayGphone".equals(sbn.getPackageName())) {
            Notification notification = sbn.getNotification();
            if (notification != null) {
                CharSequence tickerText = notification.tickerText;
                Log.i("AlipayListener", "notification.tickerText: " + tickerText);
                if (notification.extras != null) {
                    Log.i("AlipayListener", "=== AlipayGphone Notification Extras ===");
                    for (String key : notification.extras.keySet()) {
                        Object value = notification.extras.get(key);
                        Log.i("AlipayListener", key + " = " + value + " (" + (value != null ? value.getClass().getSimpleName() : "null") + ")");
                    }
                    Log.i("AlipayListener", "===============================");
                }
                new Thread(() -> {
                    String content = tickerText != null ? tickerText.toString() : "";
                    if (!content.equals("")){
                        try {
                            DBHelper dbHelper = new DBHelper(getApplicationContext());
                            JSONObject res = LLMApi.callDmxApi(LLMApi.API_DMX_QWEN3_8B,
                                    getString(R.string.prompt_format, content));
                            if ("无关".equals(res.getString("收支"))) return ;
                            showConsumeNotification("发现: " + content);
                            DBHelper.Record record_llm = new DBHelper.Record();
                            record_llm.isRecord = 0;
                            record_llm.amount = res.getDouble("金额");
                            record_llm.description = res.getString("描述");
                            record_llm.date = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(new Date());
                            record_llm.type = "收入".equals(res.getString("收支"))?"income":"expense";
                            record_llm.category = res.getString("类型");
                            record_llm.source = "支付宝";
                            dbHelper.insertRecord(record_llm);
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }
                }).start();
            }
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        Log.i("AlipayListener", "✅ NotificationListener 已连接成功");
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        String channelId = "service_channel";
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(channelId, "服务保活", NotificationManager.IMPORTANCE_LOW);
            manager.createNotificationChannel(channel);
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        Log.i("AlipayListener", "✅ NotificationListener 已断开");
    }

    private void showConsumeNotification(String content) {
        NotificationManager manager = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        String channelId = "consume_channel";

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    channelId,
                    "消费提醒",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("支付宝消费记录提醒");
            manager.createNotificationChannel(channel);
        }

        Notification notification = new NotificationCompat.Builder(this, channelId)
                .setContentTitle("未归档收支记录")
                .setContentText(content)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setAutoCancel(true)
                .build();

        manager.notify((int) System.currentTimeMillis(), notification);
    }
}
