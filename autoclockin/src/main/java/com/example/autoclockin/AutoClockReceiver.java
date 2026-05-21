package com.example.autoclockin;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.location.LocationManager;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.widget.Toast;
import androidx.core.app.ActivityCompat;

public class AutoClockReceiver extends BroadcastReceiver {
    private static final String TARGET_SSID = "\"Company_WiFi\"";
    private static final double COMPANY_LAT = 36.673;
    private static final double COMPANY_LON = 117.123;
    private static final float RADIUS = 200;

    @SuppressLint("MissingPermission")
    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            WifiManager wifiManager = (WifiManager) context.getSystemService(Context.WIFI_SERVICE);
            WifiInfo info = wifiManager.getConnectionInfo();

            if (info != null && TARGET_SSID.equals(info.getSSID())) {
                NotificationHelper.showNotification(context, "检测到公司Wi-Fi", "点击进行打卡");
                return;
            }

            LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == 0) {
                Location loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if (loc != null) {
                    float[] results = new float[1];
                    Location.distanceBetween(loc.getLatitude(), loc.getLongitude(), COMPANY_LAT, COMPANY_LON, results);
                    if (results[0] < RADIUS) {
                        NotificationHelper.showNotification(context, "检测到您在公司附近", "是否上班打卡？");
                    }
                }
            }
        } catch (Exception e) {
            Toast.makeText(context, "自动检测失败：" + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}
