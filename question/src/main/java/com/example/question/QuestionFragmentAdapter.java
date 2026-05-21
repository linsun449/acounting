package com.example.question;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.example.question.data.Question;

import java.util.List;

public class QuestionFragmentAdapter extends FragmentStateAdapter {

    private List<Question> questionList;

    public QuestionFragmentAdapter(@NonNull FragmentActivity fragmentActivity, List<Question> questions) {
        super(fragmentActivity);
        this.questionList = questions;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        // 传递 Question ID 而不是整个对象
        return QuestionQuestionFragment.newInstance(questionList.get(position).getId());
    }

    @Override
    public int getItemCount() {
        return questionList.size();
    }
}