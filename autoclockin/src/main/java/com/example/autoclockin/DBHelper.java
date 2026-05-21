package com.example.autoclockin;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Environment;
import android.widget.Toast;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class DBHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "clockin.db";
    private static final int DB_VERSION = 1;
    public static final String TABLE_CLOCKIN = "clockin";
    public static final String VIEW_DAY = "view_day";
    public static final String VIEW_WEEK = "view_week";
    public static final String VIEW_MONTH = "view_month";
    public static final String VIEW_YEAR = "view_year";

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }


    @Override
    public void onCreate(SQLiteDatabase db) {
        // 创建主表
        String clockin = "CREATE TABLE IF NOT EXISTS " + TABLE_CLOCKIN + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "time_start INTEGER NOT NULL, " +
                "time_end INTEGER, " +        // 正在上班可为NULL
                "on_going INTEGER DEFAULT 0, " +
                "checked DEFAULT 0" +
                ");";
        db.execSQL(clockin);

        // 日视图 - 当天
        String viewDay = "CREATE VIEW IF NOT EXISTS VIEW_DAY AS " +
                "SELECT * FROM " + TABLE_CLOCKIN + " " +
                "WHERE date(time_start / 1000, 'unixepoch', 'localtime') = date('now', 'localtime');";
        db.execSQL(viewDay);

        // 周视图 - 本周
        String viewWeek = "CREATE VIEW IF NOT EXISTS VIEW_WEEK AS " +
                "SELECT * FROM " + TABLE_CLOCKIN + " " +
                "WHERE strftime('%Y-%W', time_start / 1000, 'unixepoch', 'localtime') = strftime('%Y-%W', 'now', 'localtime');";
        db.execSQL(viewWeek);

        // 月视图 - 本月
        String viewMonth = "CREATE VIEW IF NOT EXISTS VIEW_MONTH AS " +
                "SELECT * FROM " + TABLE_CLOCKIN + " " +
                "WHERE strftime('%Y-%m', time_start / 1000, 'unixepoch', 'localtime') = strftime('%Y-%m', 'now', 'localtime');";
        db.execSQL(viewMonth);

        // 年视图 - 本年
        String viewYear = "CREATE VIEW IF NOT EXISTS VIEW_YEAR AS " +
                "SELECT * FROM " + TABLE_CLOCKIN + " " +
                "WHERE strftime('%Y', time_start / 1000, 'unixepoch', 'localtime') = strftime('%Y', 'now', 'localtime');";
        db.execSQL(viewYear);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // 可按需求升级
    }

    // -------------------- 数据操作 --------------------

    // 添加一条上班记录
    public long insertStart(long startTime) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("INSERT INTO " + TABLE_CLOCKIN + "(time_start, on_going) VALUES (?, 1)", new Object[]{startTime});

        // 获取最后插入 ID
        Cursor cursor = db.rawQuery("SELECT last_insert_rowid()", null);
        long id = -1;
        if (cursor.moveToFirst()) id = cursor.getLong(0);
        cursor.close();
        return id;
    }

    // 更新下班时间
    public void updateEnd(long id, long endTime) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("UPDATE " + TABLE_CLOCKIN + " SET time_end=?, on_going=0 WHERE id=?", new Object[]{endTime, id});
    }

    // 删除记录
    public void deleteRecord(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("DELETE FROM " + TABLE_CLOCKIN + " WHERE id=?", new Object[]{id});
    }

    // 修改记录时间
    public void updateTime(long id, long newStart, Long newEnd) {
        SQLiteDatabase db = getWritableDatabase();
        db.execSQL("UPDATE " + TABLE_CLOCKIN + " SET time_start=?, time_end=? WHERE id=?",
                new Object[]{newStart, newEnd, id});
    }

    // 查询视图数据
    public List<WorkSession> getSessions(String viewName) {
        List<WorkSession> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id, time_start, time_end, on_going FROM " + viewName + " ORDER BY time_start DESC", null);
        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            long start = cursor.getLong(1);
            Long end = cursor.isNull(2) ? null : cursor.getLong(2);
            boolean ongoing = cursor.getInt(3) != 0;
            list.add(new WorkSession(id, start, end, ongoing));
        }
        cursor.close();
        return list;
    }

    public List<WorkSession> getSessionsByCustomPeriod(long startTime, long endTime) {
        List<WorkSession> list = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT id, time_start, time_end, on_going FROM " + TABLE_CLOCKIN +
                " WHERE time_start BETWEEN ? AND ? ORDER BY time_start ASC";
        Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(startTime), String.valueOf(endTime)});
        while (cursor.moveToNext()) {
            long id = cursor.getLong(0);
            long start = cursor.getLong(1);
            Long end = cursor.isNull(2) ? null : cursor.getLong(2);
            boolean ongoing = cursor.getInt(3) != 0;
            list.add(new WorkSession(id, start, end, ongoing));
        }
        cursor.close();
        return list;
    }

    public void splitOngoingRecordsAtMidnight() {
        SQLiteDatabase db = getWritableDatabase();
        long now = System.currentTimeMillis();

        // 查询所有未处理的记录（checked = 0）
        Cursor cursor = db.query(TABLE_CLOCKIN, null, "checked = 0", null, null, null, null);
        while (cursor.moveToNext()) {
            @SuppressLint("Range") long id = cursor.getLong(cursor.getColumnIndex("id"));
            @SuppressLint("Range") long start = cursor.getLong(cursor.getColumnIndex("time_start"));
            @SuppressLint("Range") Long end = cursor.isNull(cursor.getColumnIndex("time_end"))
                    ? null : cursor.getLong(cursor.getColumnIndex("time_end"));
            @SuppressLint("Range") int onGoing = cursor.getInt(cursor.getColumnIndex("on_going"));

            long recordEnd = (end == null) ? now : end;

            Calendar cal = Calendar.getInstance();
            cal.setTimeInMillis(start);

            // 按天拆分
            while (recordEnd > getMidnight(cal) + 24L * 60 * 60 * 1000) {
                long dayMidnight = getMidnight(cal) + 24L * 60 * 60 * 1000;
                updateEnd(id, dayMidnight - 1);
                id = insertStart(dayMidnight);
                if (onGoing == 0) updateEnd(id, recordEnd);
                cal.setTimeInMillis(dayMidnight);
            }
        }
        cursor.close();
    }

    public static long getMidnight(Calendar cal) {
        Calendar c = (Calendar) cal.clone();
        c.set(Calendar.HOUR_OF_DAY, 0);
        c.set(Calendar.MINUTE, 0);
        c.set(Calendar.SECOND, 0);
        c.set(Calendar.MILLISECOND, 0);
        return c.getTimeInMillis();
    }
}




