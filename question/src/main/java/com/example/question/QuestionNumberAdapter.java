package com.example.question;

import android.annotation.SuppressLint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.question.data.Question;

public class QuestionNumberAdapter extends ListAdapter<Question, QuestionNumberAdapter.NumberViewHolder> {

    public interface OnItemClickListener {
        void onItemClick(int questionId);
    }

    private final OnItemClickListener listener;

    protected QuestionNumberAdapter(OnItemClickListener listener) {
        super(DIFF_CALLBACK);
        this.listener = listener;
    }

    private static final DiffUtil.ItemCallback<Question> DIFF_CALLBACK = new DiffUtil.ItemCallback<Question>() {
        @Override
        public boolean areItemsTheSame(@NonNull Question oldItem, @NonNull Question newItem) {
            return oldItem.getId() == newItem.getId();
        }

        @SuppressLint("DiffUtilEquals")
        @Override
        public boolean areContentsTheSame(@NonNull Question oldItem, @NonNull Question newItem) {
            return oldItem.equals(newItem);
        }
    };

    @NonNull
    @Override
    public NumberViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_question_number, parent, false);
        return new NumberViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull NumberViewHolder holder, int position) {
        Question question = getItem(position);
        holder.bind(question, listener);
    }

    static class NumberViewHolder extends RecyclerView.ViewHolder {
        private final TextView textNumber;

        public NumberViewHolder(@NonNull View itemView) {
            super(itemView);
            textNumber = itemView.findViewById(R.id.text_number);
        }

        public void bind(Question question, OnItemClickListener listener) {
            textNumber.setText(String.valueOf(question.getId()));
            itemView.setOnClickListener(v -> listener.onItemClick(question.getId()));
        }
    }
}
