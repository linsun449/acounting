package com.example.question;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.cardview.widget.CardView;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.example.question.data.Question;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class QuestionQuestionFragment extends Fragment {

    private static final String ARG_QUESTION_ID = "question_id";
    private int questionId;
    private QuestionPracticeViewModel viewModel;
    private Question currentQuestion;

    private TextView textType, textContent;
    private LinearLayout optionsContainer;
    private Button buttonSubmit;
    private CardView cardExplanation;
    private TextView textAnswerStatus, textCorrectAnswer, textExplanation;
    private RadioGroup singleChoiceGroup;
    private List<CheckBox> multiChoiceBoxes;

    public static QuestionQuestionFragment newInstance(int questionId) {
        QuestionQuestionFragment fragment = new QuestionQuestionFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_QUESTION_ID, questionId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            questionId = getArguments().getInt(ARG_QUESTION_ID);
        }
        viewModel = new ViewModelProvider(requireActivity()).get(QuestionPracticeViewModel.class);
        multiChoiceBoxes = new ArrayList<>();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_question_question, container, false);

        textType = view.findViewById(R.id.text_question_type);
        textContent = view.findViewById(R.id.text_question_content);
        optionsContainer = view.findViewById(R.id.options_container);
        buttonSubmit = view.findViewById(R.id.button_submit);
        cardExplanation = view.findViewById(R.id.card_explanation);
        textAnswerStatus = view.findViewById(R.id.text_answer_status);
        textCorrectAnswer = view.findViewById(R.id.text_correct_answer);
        textExplanation = view.findViewById(R.id.text_explanation);
        return view;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel.getQuestionById(questionId).observe(getViewLifecycleOwner(), question -> {
            if (question != null && currentQuestion == null) {
                currentQuestion = question;
                bindQuestionData(question);
            }
        });
        buttonSubmit.setOnClickListener(v -> handleSubmit());
    }

    private void bindQuestionData(Question question) {
        textType.setText("【" + question.getQuestionType() + "】");
        textContent.setText(question.getContent());

        optionsContainer.removeAllViews();
        multiChoiceBoxes.clear();

        boolean isSingleChoice = "单选题".equals(question.getQuestionType()) || "判断题".equals(question.getQuestionType());

        if (isSingleChoice) {
            singleChoiceGroup = new RadioGroup(getContext());
            optionsContainer.addView(singleChoiceGroup);
        }

        // 动态添加选项
        addOption(question.getOptionA(), "A", isSingleChoice);
        addOption(question.getOptionB(), "B", isSingleChoice);
        addOption(question.getOptionC(), "C", isSingleChoice);
        addOption(question.getOptionD(), "D", isSingleChoice);
        addOption(question.getOptionE(), "E", isSingleChoice);
        addOption(question.getOptionF(), "F", isSingleChoice);

    }

    private void addOption(String text, String tag, boolean isSingleChoice) {
        if (text == null || text.trim().isEmpty()) return;

        if (isSingleChoice) {
            RadioButton rb = new RadioButton(getContext());
            rb.setText(text);
            rb.setTag(tag);
            rb.setTextSize(16);
            singleChoiceGroup.addView(rb);
        } else {
            CheckBox cb = new CheckBox(getContext());
            cb.setText(text);
            cb.setTag(tag);
            cb.setTextSize(16);
            optionsContainer.addView(cb);
            multiChoiceBoxes.add(cb);
        }
    }

    private void handleSubmit() {
        if (currentQuestion == null) return;

        String userAnswer = "";
        boolean isSingleChoice = "单选题".equals(currentQuestion.getQuestionType()) || "判断题".equals(currentQuestion.getQuestionType());

        if (isSingleChoice) {
            if (singleChoiceGroup != null && singleChoiceGroup.getCheckedRadioButtonId() != -1) {
                RadioButton checkedRb = singleChoiceGroup.findViewById(singleChoiceGroup.getCheckedRadioButtonId());
                userAnswer = (String) checkedRb.getTag();
                singleChoiceGroup.setEnabled(false);
            }
        } else { // 多选题
            List<String> answers = new ArrayList<>();

            for (CheckBox cb : multiChoiceBoxes) {
                if (cb.isChecked()) {
                    answers.add((String) cb.getTag());
                }
            }
            Collections.sort(answers);
            userAnswer = String.join(",", answers);
        }

        if (userAnswer.isEmpty()) {
            Toast.makeText(getContext(), "请选择答案", Toast.LENGTH_SHORT).show();
            return;
        }

        currentQuestion.setUserAnswer(userAnswer);

        String correctAnswer = currentQuestion.getCorrectAnswer().replace("\"", "");
        boolean isCorrect = userAnswer.equals(correctAnswer);

        if (!isCorrect) currentQuestion.setWrong(true);

        viewModel.updateQuestion(currentQuestion); // 更新数据库
        showExplanation(isCorrect);
        disableOptions();
    }

    private void showExplanation(boolean isCorrect) {
        cardExplanation.setVisibility(View.VISIBLE);
        textCorrectAnswer.setText(currentQuestion.getCorrectAnswer().replace("\"", ""));
        textExplanation.setText(currentQuestion.getExplanation());
        if (isCorrect) {
            textAnswerStatus.setText("回答正确");
            textAnswerStatus.setTextColor(Color.GREEN);
        } else {
            textAnswerStatus.setText("回答错误");
            textAnswerStatus.setTextColor(Color.RED);
        }
    }

    private void disableOptions() {
        buttonSubmit.setVisibility(View.GONE);
        // 禁用单选
        if (singleChoiceGroup != null) {
            for (int i = 0; i < singleChoiceGroup.getChildCount(); i++) {
                View child = singleChoiceGroup.getChildAt(i);
                child.setEnabled(false); // 禁止点击
                child.setClickable(false);
                child.setFocusable(false);
            }
        }

        // 禁用多选
        for (CheckBox cb : multiChoiceBoxes) {
            cb.setEnabled(false);
            cb.setClickable(false);
            cb.setFocusable(false);
        }
    }

}