package com.example.mumuaccounting;

import android.annotation.SuppressLint;
import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;

import java.util.ArrayList;
import java.util.List;


public class DBHelper extends SQLiteOpenHelper {

    public static class Record {
        public long id;
        public String date;           // "2025-12-04"
        public double amount;
        public String type;
        public String category;
        public String description;
        public List<String> tags = new ArrayList<>();
        public String source;

        public int isRecord;
    }

    public static class Statics {
        public String date;
        public double income;
        public double expense;
    }

    private static final String DB_NAME = "accounting.db";
    private static final int DB_VERSION = 1;

    // 表名
    public static final String TABLE_RECORDS = "records";
    public static final String VIEW_HAS_RECORDS = "view_has_records";
    public static final String VIEW_NOT_RECORDS = "view_not_records";


    public static final String VIEW_SUMMARY_DAILY = "summary_daily";
    public static final String VIEW_SUMMARY_MONTHLY = "summary_monthly";
    public static final String VIEW_SUMMARY_YEARLY = "summary_yearly";

    // 字段
    public static final String COL_ID = "id";
    public static final String COL_DATE = "date";
    public static final String COL_AMOUNT = "amount";
    public static final String COL_TYPE = "type";
    public static final String COL_CATEGORY = "category";
    public static final String COL_DESCRIPTION = "description";
    public static final String COL_TAGS = "tags";
    public static final String COL_SOURCE = "source";
    public static final String COL_ISRECORD = "is_record";

    public DBHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // 创建主表
        String CREATE_RECORDS = "CREATE TABLE " + TABLE_RECORDS + " (" +
                COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, " +
                COL_DATE + " TEXT NOT NULL, " +
                COL_AMOUNT + " REAL NOT NULL CHECK("+ COL_AMOUNT + " > 0), " +
                COL_TYPE + " TEXT NOT NULL CHECK(" + COL_TYPE + " IN ('income','expense')), " +
                COL_CATEGORY + " TEXT, " +
                COL_ISRECORD + " INTEGER NOT NULL DEFAULT 1, " +
                COL_DESCRIPTION + " TEXT, " +
                COL_TAGS + " TEXT, " +
                COL_SOURCE + " TEXT DEFAULT 'manual'" +
                ");";

        db.execSQL(CREATE_RECORDS);

        // 创建索引
        db.execSQL("CREATE INDEX idx_records_date ON " + TABLE_RECORDS + "(" + COL_DATE + ");");
        db.execSQL("CREATE INDEX idx_records_type ON " + TABLE_RECORDS + "(" + COL_TYPE + ");");
        db.execSQL("CREATE INDEX idx_records_category ON " + TABLE_RECORDS + "(" + COL_CATEGORY + ");");


        db.execSQL("CREATE VIEW " + VIEW_HAS_RECORDS + " AS " +
                "SELECT * " +
                "FROM " + TABLE_RECORDS + " " +
                "WHERE " + COL_ISRECORD + " = 1;");

        db.execSQL("CREATE VIEW " + VIEW_NOT_RECORDS + " AS " +
                "SELECT * " +
                "FROM " + TABLE_RECORDS + " " +
                "WHERE " + COL_ISRECORD + " = 0;");

        // 日汇总
        db.execSQL("CREATE VIEW " + VIEW_SUMMARY_DAILY + " AS " +
                "SELECT substr(" + COL_DATE + ", 1, 10)" + " AS date, " +
                "SUM(CASE WHEN " + COL_TYPE + " = 'income' THEN " + COL_AMOUNT + " ELSE 0 END) AS income, " +
                "SUM(CASE WHEN " + COL_TYPE + " = 'expense' THEN " + COL_AMOUNT + " ELSE 0 END) AS expense " +
                "FROM " + VIEW_HAS_RECORDS + " " +
                "GROUP BY substr(" + COL_DATE + ", 1, 10);");

        // 月汇总
        db.execSQL("CREATE VIEW " + VIEW_SUMMARY_MONTHLY + " AS " +
                "SELECT substr(" + COL_DATE + ", 1, 7) AS month, " +
                "SUM(CASE WHEN " + COL_TYPE + " = 'income' THEN " + COL_AMOUNT + " ELSE 0 END) AS income, " +
                "SUM(CASE WHEN " + COL_TYPE + " = 'expense' THEN " + COL_AMOUNT + " ELSE 0 END) AS expense " +
                "FROM " + VIEW_HAS_RECORDS + " " +
                "GROUP BY substr(" + COL_DATE + ", 1, 7);");

        // 年汇总
        db.execSQL("CREATE VIEW " + VIEW_SUMMARY_YEARLY + " AS " +
                "SELECT substr(" + COL_DATE + ", 1, 4) AS year, " +
                "SUM(CASE WHEN " + COL_TYPE + " = 'income' THEN " + COL_AMOUNT + " ELSE 0 END) AS income, " +
                "SUM(CASE WHEN " + COL_TYPE + " = 'expense' THEN " + COL_AMOUNT + " ELSE 0 END) AS expense " +
                "FROM " + VIEW_HAS_RECORDS + " " +
                "GROUP BY substr(" + COL_DATE + ", 1, 4);");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {

    }

    public long insertRecord(@NonNull Record record) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_DATE, record.date);
        cv.put(COL_AMOUNT, record.amount);
        cv.put(COL_TYPE, record.type);
        cv.put(COL_CATEGORY, record.category);
        cv.put(COL_DESCRIPTION, record.description);
        cv.put(COL_TAGS, tagsToJson(record.tags));
        cv.put(COL_SOURCE, record.source);
        cv.put(COL_ISRECORD, record.isRecord);

        long id = db.insert(TABLE_RECORDS, null, cv);
        db.close();
        return id;
    }

    public boolean updateRecord(@NonNull Record record) {
        if (record.id <= 0) return false;

        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(COL_DATE, record.date);
        cv.put(COL_AMOUNT, record.amount);
        cv.put(COL_TYPE, record.type);
        cv.put(COL_CATEGORY, record.category);
        cv.put(COL_DESCRIPTION, record.description);
        cv.put(COL_TAGS, tagsToJson(record.tags));
        cv.put(COL_SOURCE, record.source);
        cv.put(COL_ISRECORD, record.isRecord);

        int rowsAffected = db.update(TABLE_RECORDS, cv,
                COL_ID + " = ?", new String[]{String.valueOf(record.id)}
        );
        db.close();
        return rowsAffected > 0;
    }

    public boolean deleteRecord(long id) {
        if (id <= 0) return false;
        SQLiteDatabase db = getWritableDatabase();
        int rowsAffected = db.delete(TABLE_RECORDS, COL_ID + " = ?", new String[]{String.valueOf(id)});
        db.close();
        return rowsAffected > 0;
    }

    @NonNull
    public ArrayList<Record> queryRecords(@Nullable String selection, @Nullable String[] selectionArgs, @Nullable String orderBy) {
        return queryRecords(VIEW_HAS_RECORDS, selection, selectionArgs, orderBy);
    }

    @NonNull
    public ArrayList<Record> queryRecords(@Nullable String tables, @Nullable String selection,
                                     @Nullable String[] selectionArgs, @Nullable String orderBy) {
        SQLiteDatabase db = getReadableDatabase();
        ArrayList<Record> list = new ArrayList<>();
        Cursor cursor = db.query(tables, null, selection, selectionArgs, null, null,
                orderBy != null ? orderBy : COL_DATE + " DESC, " + COL_ID + " DESC");

        while (cursor.moveToNext()) {
            Record r = new Record();
            r.id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID));
            r.date = cursor.getString(cursor.getColumnIndexOrThrow(COL_DATE));
            r.amount = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AMOUNT));
            r.type = cursor.getString(cursor.getColumnIndexOrThrow(COL_TYPE));
            r.category = cursor.getString(cursor.getColumnIndexOrThrow(COL_CATEGORY));
            r.description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION));
            r.tags = jsonToTags(cursor.getString(cursor.getColumnIndexOrThrow(COL_TAGS)));
            r.source = cursor.getString(cursor.getColumnIndexOrThrow(COL_SOURCE));
            r.isRecord = cursor.getInt(cursor.getColumnIndexOrThrow(COL_ISRECORD));
            list.add(r);
        }
        cursor.close();
        db.close();
        return list;
    }

    @NonNull
    public ArrayList<Record> getAllRecords() {
        return queryRecords(null, null, null);
    }

    // 按日期范围查询
    @NonNull
    public ArrayList<Record> getRecordsBetweenDates(String startDate, String endDate) {
        return queryRecords(COL_DATE + " BETWEEN ? AND ?", new String[]{startDate, endDate}, null);
    }

    // 按标签查询（模糊匹配 JSON 字符串）
    @NonNull
    public ArrayList<Record> getRecordsByTag(String tagKeyword) {
        return queryRecords(COL_TAGS + " LIKE ?", new String[]{"%" + tagKeyword + "%"}, null);
    }


    @SuppressLint("DefaultLocale")
    @NonNull
    public ArrayList<Statics> queryStaticsView(String viewName, @Nullable String selection,
                                                @Nullable String[] selectionArgs) {
        SQLiteDatabase db = getReadableDatabase();

        StringBuilder sql = new StringBuilder("SELECT * FROM " + viewName);

        if (selection != null && !selection.trim().isEmpty()) {
            sql.append(" WHERE ").append(selection);
        }
        ArrayList<Statics> list = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql.toString(), selectionArgs)) {
            while (cursor.moveToNext()) {
                Statics statics = new Statics();
                statics.date = cursor.getString(0);
                statics.income = cursor.getDouble(1);
                statics.expense = cursor.getDouble(2);
                list.add(statics);
            }
        }
        db.close();
        return list;
    }

    public ArrayList<Statics> queryStaticsView(String viewName, int offset, int limit) {
        // 确定排序字段
        String timeCol;
        if (viewName.equals(DBHelper.VIEW_SUMMARY_MONTHLY)) timeCol = "month";
        else if (viewName.equals(DBHelper.VIEW_SUMMARY_YEARLY)) timeCol = "year";
        else timeCol = "date";

        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT * FROM " + viewName + " ORDER BY " + timeCol + " DESC LIMIT ? OFFSET ?";
        String[] args = {String.valueOf(limit), String.valueOf(offset)};

        ArrayList<Statics> list = new ArrayList<>();
        try (Cursor cursor = db.rawQuery(sql, args)) {
            while (cursor.moveToNext()) {
                Statics s = new Statics();
                s.date = cursor.getString(0);
                s.income = cursor.getDouble(1);
                s.expense = cursor.getDouble(2);
                list.add(s);
            }
        }
        return list;
    }

    // List<String> → JSON 字符串
    public static String tagsToJson(List<String> tags) {
        if (tags == null || tags.isEmpty()) {
            return "[]";
        }
        JSONArray array = new JSONArray(tags);
        return array.toString();
    }

    // JSON 字符串 → List<String>
    public static List<String> jsonToTags(String json) {
        List<String> tags = new ArrayList<>();
        if (json == null || json.equals("[]")) {
            return tags;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                tags.add(array.getString(i));
            }
        } catch (JSONException e) {
            e.printStackTrace();
        }
        return tags;
    }
}