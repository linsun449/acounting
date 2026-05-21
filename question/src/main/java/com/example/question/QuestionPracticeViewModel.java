package com.example.question;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.example.question.data.AppDatabase;
import com.example.question.data.Question;
import com.example.question.data.QuestionDao;

import java.util.List;

public class QuestionPracticeViewModel extends AndroidViewModel {

    private QuestionDao questionDao;

    public QuestionPracticeViewModel(@NonNull Application application) {
        super(application);
        questionDao = AppDatabase.getDatabase(application).questionDao();
    }

    public LiveData<List<Question>> loadQuestions(String mode) {
        switch (mode) {
            case QuestionPracticeActivity.MODE_WRONG:
                return questionDao.getWrongQuestions();
            case QuestionPracticeActivity.MODE_MARKED:
                return questionDao.getMarkedQuestions();
            case QuestionPracticeActivity.MODE_SINGLE:
                return questionDao.getQuestionsByType("单选题");
            case QuestionPracticeActivity.MODE_MULTI:
                return questionDao.getQuestionsByType("多选题");
            case QuestionPracticeActivity.MODE_JUDGE:
                return questionDao.getQuestionsByType("判断题");
            case QuestionPracticeActivity.MODE_RANDOM:
                return questionDao.getRandomQuestions();
            case QuestionPracticeActivity.MODE_ALL:
            default:
                return questionDao.getAllQuestions();
        }
    }

    public LiveData<Question> getQuestionById(int id) {
        return questionDao.getQuestionById(id);
    }

    public void updateQuestion(Question question) {
        // 在后台线程中更新数据库
        AppDatabase.databaseWriteExecutor.execute(() -> questionDao.updateQuestion(question));
    }

}