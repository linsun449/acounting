package com.example.mumuaccounting;

import android.accessibilityservice.AccessibilityService;
import android.content.ContentValues;
import android.database.sqlite.SQLiteDatabase;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ImportAccessibilityService extends AccessibilityService {
    private String bill_id = "com.tencent.mm:id/nsv";
    private DBHelper dbHelper = new DBHelper(ImportAccessibilityService.this);
    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        int eventType = event.getEventType();
        if(eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            ArrayList<String> dat = getNodeInfo();
            SQLiteDatabase db = dbHelper.getWritableDatabase();
            for (String str: dat) {
                String[] dats = str.split(",");
                ContentValues values = new ContentValues();
                values.put("id", str.hashCode());

                values.put("time", Calendar.getInstance().get(Calendar.YEAR) + "年" + dats[1]);
                Matcher matcher = Pattern.compile("-?\\d+(\\.\\d+)?").matcher(dats[2]);
                if(matcher.find()) values.put("money", Float.parseFloat(matcher.group()));
                else values.put("money", 0.0);

                if(dats[2].contains("收入")) values.put("type", "收入");
                else if(dats[2].contains("支出")) values.put("type", "支出");

                values.put("description", str.split("。")[0]);
                db.beginTransaction();
                long code = db.insert("accounting", null, values);
                if(code !=-1) db.setTransactionSuccessful();
                db.endTransaction();
            }
            db.close();
            Toast.makeText(getApplicationContext(),
                    "导入完成：" + dat.size() + "条数据。", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onInterrupt() {
        // 当服务被中断时调用
    }

    public ArrayList<String> getNodeInfo(){
        ArrayList<String> result = new ArrayList<>();
        AccessibilityNodeInfo nodeInfo = getRootInActiveWindow();
        getNodeInfo(nodeInfo, result);
        nodeInfo.recycle();
        return result;
    }

    /**
     * 通过控件ID获取节点信息
     * @return
     */
    public void getNodeInfo(AccessibilityNodeInfo node, ArrayList<String> result){
        if (node != null) {
            if(node.getText() != null){
                String con_str = node.getText().toString();
                if (con_str.contains("点按两次并按住可长按")) {
                    con_str = con_str.replace(",按钮。点按两次并按住可长按", "。");
                    StringBuffer str = new StringBuffer(con_str);
                    for(int i = 1; ; i++){
                        if(!result.contains(str)) {
                            result.add(str.toString());
                            break;
                        }
                        else str = new StringBuffer(con_str + i);
                    }
                    Log.e("Mess", "getNodeInfo: " + str);
                }
            }

            for (int i = 0; i < node.getChildCount(); i++) {
                AccessibilityNodeInfo child = node.getChild(i);
                getNodeInfo(child, result);
                if(child != null) child.recycle();
            }
        }
    }
}