package com.example.mumuaccounting;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.BaseAdapter;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.content.ContextCompat;

public class ImageAdapter extends BaseAdapter {
    private Context mContext;
    private int[] mThumbIds;
    private String[] mDescription;

    public int selected_id = 0;

    static class ViewHolder {
        FrameLayout itemContainer;
        ImageView imageView;
        TextView description;
    }

    public ImageAdapter(Context context, int[] thumbIds, String[] description) {
        this.mContext = context;
        this.mThumbIds = thumbIds;
        this.mDescription = description;
    }

    @Override
    public int getCount() {
        return mThumbIds.length;
    }

    @Override
    public Object getItem(int position) {
        return null;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = LayoutInflater.from(mContext).inflate(R.layout.type_item, parent, false);
            holder = new ViewHolder();
            holder.itemContainer = convertView.findViewById(R.id.item_container);
            holder.imageView = convertView.findViewById(R.id.imageView);
            holder.description = convertView.findViewById(R.id.description);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        // 设置图标和描述
        holder.imageView.setImageResource(mThumbIds[position]);
        holder.description.setText(mDescription[position]);

        // 更新选中状态
        updateSelectionState(holder, position);

        return convertView;
    }

    private void updateSelectionState(ViewHolder holder, int position) {
        if (position == selected_id) {
            holder.itemContainer.setBackgroundResource(R.drawable.bg_type_item_selected);
            holder.description.setTextColor(ContextCompat.getColor(mContext, R.color.color_theme));

            Animation anim = AnimationUtils.loadAnimation(mContext, R.anim.scale_up);
            holder.itemContainer.startAnimation(anim);
        } else {
            holder.itemContainer.setBackgroundResource(R.drawable.bg_type_item_default);
            holder.description.setTextColor(ContextCompat.getColor(mContext, R.color.type_text_unselected));
        }
    }

    public void setSelected(int position) {
        this.selected_id = position;
        notifyDataSetChanged();
    }
}