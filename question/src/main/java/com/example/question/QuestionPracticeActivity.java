package com.example.question;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.example.question.data.Question;

import java.util.List;

public class QuestionPracticeActivity extends AppCompatActivity {

    public static final String EXTRA_MODE = "EXTRA_MODE";
    public static final String MODE_ALL = "ALL";
    public static final String MODE_WRONG = "WRONG";
    public static final String MODE_MARKED = "MARKED";

    public static final String MODE_SINGLE = "SINGLE";
    public static final String MODE_MULTI = "MULTI";
    public static final String MODE_JUDGE = "JUDGE";
    public static final String MODE_RANDOM = "RANDOM";


    private QuestionPracticeViewModel viewModel;
    private ViewPager2 viewPager;
    private QuestionFragmentAdapter adapter;
    private TextView textProgress;
    private ImageButton buttonMark;
    private List<Question> currentQuestionList;

    private int questionId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_question_practice);

        viewPager = findViewById(R.id.view_pager);
        textProgress = findViewById(R.id.text_progress);
        buttonMark = findViewById(R.id.button_mark);
        ImageButton buttonPrev = findViewById(R.id.button_prev);
        ImageButton buttonNext = findViewById(R.id.button_next);

        // 设置 Toolbar
        findViewById(R.id.toolbar).setOnClickListener(v -> finish());

        String mode = getIntent().getStringExtra(EXTRA_MODE);
        questionId = getIntent().getIntExtra("questionId", 0);
        if (mode == null) mode = MODE_ALL;

        viewModel = new ViewModelProvider(this).get(QuestionPracticeViewModel.class);

        // 根据模式获取不同的题目列表
        viewModel.loadQuestions(mode).observe(this, questions -> {
            if (questions == null || questions.isEmpty()) {
                Toast.makeText(this, "暂无此类题目", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            currentQuestionList = questions;
            if (adapter == null){
                adapter = new QuestionFragmentAdapter(this, questions);
                viewPager.setAdapter(adapter);
                viewPager.setCurrentItem(questionId);
                updateProgress(questionId, questions.size());
                updateMarkIcon(questions.get(questionId));
            }
        });

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                QuestionPracticeActivity.this.questionId = position;
                if (currentQuestionList != null) {
                    updateProgress(position, currentQuestionList.size());
                    updateMarkIcon(currentQuestionList.get(position));
                }
            }
        });

        buttonPrev.setOnClickListener(v -> viewPager.setCurrentItem(questionId - 1));
        buttonNext.setOnClickListener(v -> viewPager.setCurrentItem(questionId + 1));

        buttonMark.setOnClickListener(v -> {
            if (currentQuestionList != null) {
                Question currentQuestion = currentQuestionList.get(viewPager.getCurrentItem());
                currentQuestion.setMarked(!currentQuestion.isMarked());
                viewModel.updateQuestion(currentQuestion); // 更新数据库
                updateMarkIcon(currentQuestion);
            }
        });
    }

    private void updateProgress(int position, int total) {
        textProgress.setText((position + 1) + " / " + total);
    }

    private void updateMarkIcon(Question question) {
        if (question.isMarked()) {
            buttonMark.setImageResource(R.drawable.ic_star_solid); // 准备一个填充的星星图标
        } else {
            buttonMark.setImageResource(R.drawable.ic_star_border);
        }
    }
}