package com.example.question.data;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.opencsv.CSVReader;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(entities = {Question.class}, version = 1, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {

    public abstract QuestionDao questionDao();

    private static volatile AppDatabase INSTANCE;
    private static final int NUMBER_OF_THREADS = 4;
    public static final ExecutorService databaseWriteExecutor =
            Executors.newFixedThreadPool(NUMBER_OF_THREADS);

    public static AppDatabase getDatabase(final Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(context.getApplicationContext(),
                                    AppDatabase.class, "question_db")
                            .addCallback(new RoomDatabase.Callback() {
                                @Override
                                public void onCreate(@NonNull SupportSQLiteDatabase db) {
                                    super.onCreate(db);
                                    databaseWriteExecutor.execute(() -> {
                                        // 调用我们新的、优化的方法
                                        prePopulateDatabase(context, INSTANCE.questionDao());
                                    });
                                }
                            })
                            .build();
                }
            }
        }
        return INSTANCE;
    }

    private static void prePopulateDatabase(Context context, QuestionDao dao) {

        try (InputStream is = context.getAssets().open("question.csv");
             InputStreamReader isr = new InputStreamReader(is, StandardCharsets.UTF_8);
             CSVReader csvReader = new CSVReader(isr)) {

            List<Question> questions = new ArrayList<>();
            csvReader.readNext();
            String[] tokens;
            while ((tokens = csvReader.readNext()) != null) {
                if (tokens.length < 13) continue;
                Question q = new Question();

                q.setQuestionType(tokens[0]);
                q.setDifficulty(tokens[1]);
                q.setContent(tokens[2]);
                q.setOptionA(tokens[4]);
                q.setOptionB(tokens[5]);
                q.setOptionC(tokens[6]);
                q.setOptionD(tokens[7]);
                q.setOptionE(tokens[8]);
                q.setOptionF(tokens[9]);

                try {
                    q.setNumOptions(Integer.parseInt(tokens[10].trim()));
                } catch (NumberFormatException e) {
                    q.setNumOptions(4); // 默认值
                }

                q.setCorrectAnswer(tokens[11]);
                q.setExplanation(tokens[12]);

                q.setMarked(false);
                q.setWrong(false);

                questions.add(q);
            }

            dao.insertAll(questions);
            Log.d("AppDatabase", "Successfully pre-populated database using OpenCSV.");

        } catch (Exception e) {
            Log.e("AppDatabase", "Error pre-populating database with OpenCSV", e);
        }
    }
}