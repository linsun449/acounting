package com.example.question;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

import com.example.question.data.AppDatabase;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class QuestionMainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_question_main);

        BottomNavigationView bottomNav = findViewById(R.id.question_bottom_navigation);

        // 确保数据库被初始化 (CSV导入发生在此)
        AppDatabase.getDatabase(getApplicationContext());

        // 设置导航栏监听器
        bottomNav.setOnItemSelectedListener(item -> {
            Fragment selectedFragment = null;
            int itemId = item.getItemId();

            if (itemId == R.id.nav_home) {
                selectedFragment = new QuestionHomeFragment();
            } else if (itemId == R.id.nav_wrong) {
                selectedFragment = new QuestionWrongFragment();
            } else if (itemId == R.id.nav_marked) {
                selectedFragment = new QuestionMarkedFragment();
            }

            if (selectedFragment != null) {
                loadFragment(selectedFragment);
            }
            return true;
        });
        if (savedInstanceState == null) {
            bottomNav.setSelectedItemId(R.id.nav_home);
            loadFragment(new QuestionHomeFragment());
        }
    }

    private void loadFragment(Fragment fragment) {
        FragmentManager fragmentManager = getSupportFragmentManager();
        FragmentTransaction transaction = fragmentManager.beginTransaction();
        transaction.replace(R.id.fragment_container, fragment);
        transaction.commit();
    }
}