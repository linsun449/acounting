package com.example.mumuaccounting;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.autoclockin.AutoClockinMainActivity;
import com.example.mumuaccounting.databinding.ActivityHomeBinding;
import com.example.question.QuestionMainActivity;

public class HomeActivity extends AppCompatActivity {

    private ActivityHomeBinding binding;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHomeBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.openAuto.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, AutoClockinMainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
        binding.openQuestion.setOnClickListener(v -> {
            Intent intent = new Intent(HomeActivity.this, QuestionMainActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }
}