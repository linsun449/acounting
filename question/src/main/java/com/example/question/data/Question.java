package com.example.question.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "question_table")
public class Question {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String questionType;    // 题目类型 (如 "单选题")
    private String difficulty;      // 题目难度
    private String content;         // 题目内容
    private String optionA;
    private String optionB;
    private String optionC;
    private String optionD;
    private String optionE;
    private String optionF;
    private String correctAnswer;   // 参考答案 (如 "D" 或 "A,B,C")
    private String explanation;     // 答案解释
    private int numOptions;         // 选项个数

    // --- 用户特定数据 ---
    private boolean isMarked;       // 是否标记
    private String userAnswer;      // 用户答案
    private boolean isWrong;        // 是否答错 (在提交后设置)

    // 1. id
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    // 2. questionType
    public String getQuestionType() { return questionType; }
    public void setQuestionType(String questionType) { this.questionType = questionType; }

    // 3. difficulty
    public String getDifficulty() { return difficulty; }
    public void setDifficulty(String difficulty) { this.difficulty = difficulty; }

    // 4. content
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    // 5. optionA
    public String getOptionA() { return optionA; }
    public void setOptionA(String optionA) { this.optionA = optionA; }

    // 6. optionB
    public String getOptionB() { return optionB; }
    public void setOptionB(String optionB) { this.optionB = optionB; }

    // 7. optionC
    public String getOptionC() { return optionC; }
    public void setOptionC(String optionC) { this.optionC = optionC; }

    // 8. optionD
    public String getOptionD() { return optionD; }
    public void setOptionD(String optionD) { this.optionD = optionD; }

    // 9. optionE
    public String getOptionE() { return optionE; }
    public void setOptionE(String optionE) { this.optionE = optionE; }

    // 10. optionF
    public String getOptionF() { return optionF; }
    public void setOptionF(String optionF) { this.optionF = optionF; }

    // 11. correctAnswer
    public String getCorrectAnswer() { return correctAnswer; }
    public void setCorrectAnswer(String correctAnswer) { this.correctAnswer = correctAnswer; }

    // 12. explanation
    public String getExplanation() { return explanation; }
    public void setExplanation(String explanation) { this.explanation = explanation; }

    // 13. numOptions
    public int getNumOptions() { return numOptions; }
    public void setNumOptions(int numOptions) { this.numOptions = numOptions; }

    // 14. isMarked (使用 isXxx 命名规范)
    public boolean isMarked() { return isMarked; }
    public void setMarked(boolean marked) { isMarked = marked; }

    // 15. userAnswer
    public String getUserAnswer() { return userAnswer; }
    public void setUserAnswer(String userAnswer) { this.userAnswer = userAnswer; }

    // 16. isWrong (使用 isXxx 命名规范)
    public boolean isWrong() { return isWrong; }
    public void setWrong(boolean wrong) { isWrong = wrong; }
}