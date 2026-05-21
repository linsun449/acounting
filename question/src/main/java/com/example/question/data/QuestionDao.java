package com.example.question.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface QuestionDao {

    // 插入所有题目 (通常只在第一次加载时使用)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<Question> questions);

    // 更新单个题目 (用于标记、答题)
    @Update
    void updateQuestion(Question question);

    // 获取所有题目
    @Query("SELECT * FROM question_table ORDER BY id ASC")
    LiveData<List<Question>> getAllQuestions();

    // 获取所有错题
    @Query("SELECT * FROM question_table WHERE isWrong = 1")
    LiveData<List<Question>> getWrongQuestions();

    // 获取所有标记的题
    @Query("SELECT * FROM question_table WHERE isMarked = 1")
    LiveData<List<Question>> getMarkedQuestions();

    // 根据ID列表获取题目 (用于启动特定练习)
    @Query("SELECT * FROM question_table WHERE id IN (:questionIds)")
    List<Question> getQuestionsByIds(List<Integer> questionIds);

    // 获取单个题目 (用于Fragment)
    @Query("SELECT * FROM question_table WHERE id = :id")
    LiveData<Question> getQuestionById(int id);

    // 重置所有刷题记录
    @Query("UPDATE question_table SET userAnswer = null, isWrong = 0")
    void resetAllProgress();

    // 获取数据库中的题目总数
    @Query("SELECT COUNT(*) FROM question_table")
    int getQuestionCount();

    @Query("SELECT * FROM question_table WHERE questionType = :type")
    LiveData<List<Question>> getQuestionsByType(String type);

    @Query("SELECT * FROM question_table ORDER BY RANDOM() LIMIT 20")
    LiveData<List<Question>> getRandomQuestions();

}