package com.example.autoclockin;

import android.content.ContentValues;
import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.StringReader;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ExportHelper {

    public static void exportWorkSessions(Context context, List<WorkSession> sessions, String fileName) {
        if (sessions == null || sessions.isEmpty()) {
            Toast.makeText(context, "没有数据可导出", Toast.LENGTH_SHORT).show();
            return;
        }

        // 生成 CSV 内容
        StringBuilder sb = new StringBuilder();
        sb.append("ID,Start Time,End Time,Ongoing\n");
        SimpleDateFormat dateTimeFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

        for (WorkSession s : sessions) {
            sb.append(s.id).append(",");
            sb.append(dateTimeFmt.format(new Date(s.startTime))).append(",");
            sb.append(s.endTime == null ? "" : dateTimeFmt.format(new Date(s.endTime))).append(",");
            sb.append(s.isOngoing ? "1" : "0").append("\n");
        }

        String csvContent = sb.toString();

        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, fileName + ".csv");
        values.put(MediaStore.Downloads.MIME_TYPE, "text/csv");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

        Uri uri = null;
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            uri = context.getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        }
        if (uri == null) {
            Toast.makeText(context, "创建文件失败", Toast.LENGTH_SHORT).show();
            return;
        }

        try (OutputStream os = context.getContentResolver().openOutputStream(uri)) {
            os.write(csvContent.getBytes());
            os.flush();
            Toast.makeText(context, "导出成功: " + fileName + ".csv", Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(context, "导出失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    public static void importCsvToDb(Context context, Uri csvUri, SQLiteDatabase db) {
        try (InputStream is = context.getContentResolver().openInputStream(csvUri);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is))) {

            String line;
            boolean firstLine = true;
            db.beginTransaction();
            while ((line = reader.readLine()) != null) {
                if (firstLine) { // 跳过表头
                    firstLine = false;
                    continue;
                }
                String[] parts = line.split(",");
                if (parts.length >= 4) {
                    ContentValues values = new ContentValues();
                    values.put("id", Integer.parseInt(parts[0]));
                    values.put("time_start", parseDateToMillis(parts[1]));
                    values.put("time_end", parts[2].isEmpty() ? null : parseDateToMillis(parts[2]));
                    values.put("on_going", Integer.parseInt(parts[3]));
                    db.insertWithOnConflict("clockin", null, values, SQLiteDatabase.CONFLICT_REPLACE);
                }
            }
            db.setTransactionSuccessful();
            db.endTransaction();
            Toast.makeText(context, "导入成功", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "导入失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    // 新增：从 CSV 字符串导入数据库
    public static void importCsvStringToDb(Context context, String csvContent, SQLiteDatabase db) {
        try {
            BufferedReader reader = new BufferedReader(new StringReader(csvContent));
            String line;
            boolean firstLine = true;
            db.beginTransaction();
            while ((line = reader.readLine()) != null) {
                if (firstLine) { // 跳过表头
                    firstLine = false;
                    continue;
                }
                String[] parts = line.split(",", -1); // -1 保留尾部空字段
                if (parts.length >= 4) {
                    ContentValues values = new ContentValues();
                    try {
                        values.put("id", Integer.parseInt(parts[0].trim()));
                        values.put("time_start", parseDateToMillis(parts[1].trim()));
                        String endTimeStr = parts[2].trim();
                        values.put("time_end", endTimeStr.isEmpty() ? null : parseDateToMillis(endTimeStr));
                        values.put("on_going", Integer.parseInt(parts[3].trim()));
                        db.insertWithOnConflict("clockin", null, values, SQLiteDatabase.CONFLICT_REPLACE);
                    } catch (Exception e) {
                        // 可选：跳过无效行，或记录日志
                        continue;
                    }
                }
            }
            db.setTransactionSuccessful();
            db.endTransaction();
            Toast.makeText(context, "云端备份导入成功", Toast.LENGTH_LONG).show();
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(context, "导入失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
    private static long parseDateToMillis(String dateStr) throws ParseException {
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
        Date d = sdf.parse(dateStr);
        return d != null ? d.getTime() : 0;
    }
    @RequiresApi(api = Build.VERSION_CODES.O)
    public static void uploadWorkSessionsToSupabase(Context context, List<WorkSession> sessions,
                                                    String alias, String password,
                                                    Callback clientCallback) {
        if (sessions == null || sessions.isEmpty()) {
            Toast.makeText(context, "没有数据可上传", Toast.LENGTH_SHORT).show();
            return;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("ID,Start Time,End Time,Ongoing\n");
        SimpleDateFormat dateTimeFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

        for (WorkSession s : sessions) {
            sb.append(s.id).append(",");
            sb.append(dateTimeFmt.format(new Date(s.startTime))).append(",");
            sb.append(s.endTime == null ? "" : dateTimeFmt.format(new Date(s.endTime))).append(",");
            sb.append(s.isOngoing ? "1" : "0").append("\n");
        }
        String csvContent = sb.toString();
        SupaBaseHelper.EncryptBackupAndUpload(context, csvContent, alias, password, clientCallback);
    }

}
