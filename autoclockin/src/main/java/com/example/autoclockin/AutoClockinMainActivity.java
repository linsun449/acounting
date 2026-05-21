package com.example.autoclockin;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.net.wifi.WifiManager;
import android.os.Build;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.question.QuestionMainActivity;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class AutoClockinMainActivity extends AppCompatActivity {
    AutoClockReceiver receiver = new AutoClockReceiver();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.autoclockin_activity_main);

        BottomNavigationView bottomNav = findViewById(R.id.clock_bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment;
            if (item.getItemId() == R.id.nav_statistics) {
                fragment = new StatisticsFragment();
            } else if (item.getItemId() == R.id.nav_history) {
                fragment = new AllHistoryFragment();
            }  else if (item.getItemId() == R.id.nav_worktime) {
                fragment = new WorkTimeFragment();
            } else if (item.getItemId() == R.id.nav_setting) {
                fragment = new SettingFragment();
            } else {
                fragment = new SettingFragment();
            }
            FragmentTransaction transaction = getSupportFragmentManager().beginTransaction();
            transaction.replace(R.id.fragment_container, fragment);
            transaction.commit();
            return true;
        });

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, new WorkTimeFragment())
                .commit();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                    != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                        this,
                        new String[]{Manifest.permission.POST_NOTIFICATIONS},
                        101
                );
            }
        }

    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        unregisterReceiver(receiver);
    }
}
