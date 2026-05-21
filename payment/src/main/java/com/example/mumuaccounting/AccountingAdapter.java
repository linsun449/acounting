package com.example.mumuaccounting;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.daimajia.swipe.SwipeLayout; // ✅ 改这里！

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class AccountingAdapter extends RecyclerView.Adapter<AccountingAdapter.AccountingViewHolder> {

    private Context context;
    public ArrayList<DBHelper.Record> mDatList;
    private OnItemClickListener listener;
    private SwipeLayout openSwipeLayout;


    public static final Map<String, Integer> CATEGORY_ICONS = new HashMap<>();
    static {
        for (int i = 0; i < AddFragment.description_payment.length; i++) {
            CATEGORY_ICONS.put(AddFragment.description_payment[i],
                    AddFragment.images_payment[i]);
        }
        for (int i = 0; i < AddFragment.description_income.length; i++) {
            CATEGORY_ICONS.put(AddFragment.description_income[i],
                    AddFragment.images_income[i]);
        }
        CATEGORY_ICONS.put("others", R.drawable.ic_svg_other);
    }

    public AccountingAdapter(Context context, ArrayList<DBHelper.Record> datList) {
        this.context = context;
        this.mDatList = datList;
        openSwipeLayout = null;
    }

    public interface OnItemClickListener {
        void onEditClick(DBHelper.Record record);
        void onDelClick(DBHelper.Record record);
        void onOKClick(DBHelper.Record record);
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public AccountingViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_layout, parent, false);
        SwipeLayout swipeLayout = view.findViewById(R.id.swipe_layout);
        swipeLayout.addDrag(SwipeLayout.DragEdge.Right, view.findViewById(R.id.operation));

        swipeLayout.setClickToClose(true);
        swipeLayout.addSwipeListener(new SwipeLayout.SwipeListener() {
            @Override
            public void onStartOpen(SwipeLayout layout) {
                if (openSwipeLayout != null && openSwipeLayout != layout)
                    openSwipeLayout.close();
            }
            @Override
            public void onOpen(SwipeLayout layout) {
                openSwipeLayout = layout;
            }
            @Override
            public void onStartClose(SwipeLayout layout) {}
            @Override
            public void onClose(SwipeLayout layout) {
                if (openSwipeLayout == layout) openSwipeLayout = null;
            }
            @Override
            public void onUpdate(SwipeLayout layout, int leftOffset, int topOffset) {}
            @Override
            public void onHandRelease(SwipeLayout layout, float xvel, float yvel) {}
        });

        return new AccountingViewHolder(view);
    }

    @SuppressLint({"ResourceAsColor", "DefaultLocale"})
    @Override
    public void onBindViewHolder(@NonNull AccountingViewHolder holder, int position) {
        DBHelper.Record record = mDatList.get(position);

        Integer iconRes = CATEGORY_ICONS.get(record.category);
        if (iconRes == null) iconRes = CATEGORY_ICONS.get("others");
        holder.mImage.setImageResource(iconRes);
        holder.mText.setText(record.category);
        holder.mDescription.setText(record.description);
        holder.mTime.setText(record.date);

        String sign = "income".equals(record.type) ? "+" : "-";
        double amount = Math.abs(record.amount);
        holder.mMoney.setText(String.format("%s%.2f", sign, amount));
        int color = "income".equals(record.type)
                ? ContextCompat.getColor(context, R.color.color_income)
                : ContextCompat.getColor(context, R.color.color_expense);
        holder.mMoney.setTextColor(color);

        holder.layout.removeAllViews();
        for (String s : record.tags) {
            TextView tagView = (TextView) LayoutInflater.from(context)
                    .inflate(R.layout.item_tag, holder.layout, false);
            tagView.setText(s);
            holder.layout.addView(tagView);
        }

        holder.mBtnOK.setVisibility(record.isRecord == 1 ? View.GONE : View.VISIBLE);
        holder.mBtnEdit.setOnClickListener(v -> {
            if (listener != null) listener.onEditClick(record);
        });
        holder.mBtnDel.setOnClickListener(v -> {
            if (listener != null) listener.onDelClick(record);
        });
        holder.mBtnOK.setOnClickListener(v -> {
            if (listener != null) listener.onOKClick(record);
        });
    }

    @Override
    public int getItemCount() {
        return mDatList.size();
    }

    static class AccountingViewHolder extends RecyclerView.ViewHolder {
        ImageView mImage;
        TextView mText, mTime, mMoney, mDescription;
        ImageButton mBtnEdit, mBtnDel, mBtnOK;
        LinearLayout layout, operation;

        SwipeLayout swipeLayout;

        public AccountingViewHolder(@NonNull View itemView) {
            super(itemView);
            mImage = itemView.findViewById(R.id.item_image);
            mText = itemView.findViewById(R.id.item_text);
            mTime = itemView.findViewById(R.id.item_time);
            mMoney = itemView.findViewById(R.id.item_money);
            mDescription = itemView.findViewById(R.id.item_description);
            layout = itemView.findViewById(R.id.label_layout);
            operation = itemView.findViewById(R.id.operation);
            mBtnEdit = itemView.findViewById(R.id.btn_edit);
            mBtnDel = itemView.findViewById(R.id.btn_delete);
            mBtnOK = itemView.findViewById(R.id.btn_ok);
            swipeLayout = itemView.findViewById(R.id.swipe_layout);
        }
    }
}