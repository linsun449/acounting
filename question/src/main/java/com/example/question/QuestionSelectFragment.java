package com.example.question;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class QuestionSelectFragment extends Fragment {

    private QuestionPracticeViewModel viewModel;
    private RecyclerView recyclerView;
    private QuestionNumberAdapter adapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_question_select, container, false);

        recyclerView = view.findViewById(R.id.recycler_question_numbers);
        recyclerView.setLayoutManager(new GridLayoutManager(getContext(), 4)); // 每行5个题号

        Bundle args = getArguments();
        String mode = QuestionPracticeActivity.MODE_ALL;
        if (args != null) mode = args.getString(QuestionPracticeActivity.EXTRA_MODE);

        String finalMode = mode;
        adapter = new QuestionNumberAdapter(questionId -> {
            // 点击题号后跳转
            Intent intent = new Intent(getActivity(), QuestionPracticeActivity.class);
            intent.putExtra(QuestionPracticeActivity.EXTRA_MODE, finalMode);
            intent.putExtra("questionId", questionId - 1);
            startActivity(intent);
        });
        recyclerView.setAdapter(adapter);

        viewModel = new ViewModelProvider(this).get(QuestionPracticeViewModel.class);
        viewModel.loadQuestions(mode).observe(getViewLifecycleOwner(),
                questions -> adapter.submitList(questions));

        return view;
    }
}
