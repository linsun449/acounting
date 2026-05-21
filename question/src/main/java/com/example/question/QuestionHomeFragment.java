package com.example.question;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.google.android.material.card.MaterialCardView;

public class QuestionHomeFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_question_home, container, false);

        MaterialCardView cardSingle = view.findViewById(R.id.card_practice_single);
        MaterialCardView cardMulti = view.findViewById(R.id.card_practice_multi);
        MaterialCardView cardJudge = view.findViewById(R.id.card_practice_judge);
        MaterialCardView cardRandom = view.findViewById(R.id.card_practice_random);
        MaterialCardView cardAll = view.findViewById(R.id.card_show_all);
        // 设置点击事件
        cardSingle.setOnClickListener(v -> startPractice(QuestionPracticeActivity.MODE_SINGLE));
        cardMulti.setOnClickListener(v -> startPractice(QuestionPracticeActivity.MODE_MULTI));
        cardJudge.setOnClickListener(v -> startPractice(QuestionPracticeActivity.MODE_JUDGE));
        cardRandom.setOnClickListener(v -> startPractice(QuestionPracticeActivity.MODE_RANDOM));

        cardAll.setOnClickListener(v -> {

            Bundle args = new Bundle();
            args.putString(QuestionPracticeActivity.EXTRA_MODE, QuestionPracticeActivity.MODE_ALL);
            QuestionSelectFragment fragment = new QuestionSelectFragment();
            fragment.setArguments(args);
            requireActivity().getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragment_container, fragment)
                    .commit();
        });
        return view;
    }

    private void startPractice(String mode) {
        Intent intent = new Intent(getActivity(), QuestionPracticeActivity.class);
        intent.putExtra(QuestionPracticeActivity.EXTRA_MODE, mode);
        startActivity(intent);
    }
}