package com.mobilecontrol.app.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import com.mobilecontrol.app.R;
import com.mobilecontrol.app.model.AppInfo;

import java.util.ArrayList;
import java.util.List;

public class AppListAdapter extends RecyclerView.Adapter<AppListAdapter.AppViewHolder> {

    public interface OnAppClickListener {
        void onAppClick(AppInfo app);
    }

    public interface OnAppLongClickListener {
        void onAppLongClick(AppInfo app);
    }

    private final Context context;
    private List<AppInfo> apps;
    private final OnAppClickListener clickListener;
    private final OnAppLongClickListener longClickListener;

    public AppListAdapter(Context context, List<AppInfo> apps,
                          OnAppClickListener clickListener,
                          OnAppLongClickListener longClickListener) {
        this.context = context;
        this.apps = new ArrayList<>(apps);
        this.clickListener = clickListener;
        this.longClickListener = longClickListener;
    }

    @NonNull
    @Override
    public AppViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context)
                .inflate(R.layout.item_app, parent, false);
        return new AppViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AppViewHolder holder, int position) {
        AppInfo app = apps.get(position);
        holder.bind(app);
    }

    @Override
    public int getItemCount() {
        return apps.size();
    }

    public void updateApps(List<AppInfo> newApps) {
        DiffUtil.DiffResult result = DiffUtil.calculateDiff(new DiffUtil.Callback() {
            @Override
            public int getOldListSize() { return apps.size(); }
            @Override
            public int getNewListSize() { return newApps.size(); }
            @Override
            public boolean areItemsTheSame(int oldPos, int newPos) {
                return apps.get(oldPos).getPackageName()
                        .equals(newApps.get(newPos).getPackageName());
            }
            @Override
            public boolean areContentsTheSame(int oldPos, int newPos) {
                AppInfo o = apps.get(oldPos);
                AppInfo n = newApps.get(newPos);
                return o.getAppName().equals(n.getAppName())
                        && o.isRunning() == n.isRunning();
            }
        });
        apps = new ArrayList<>(newApps);
        result.dispatchUpdatesTo(this);
    }

    class AppViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivIcon;
        private final TextView tvName;
        private final TextView tvPackage;
        private final View statusDot;
        private final CardView cardView;

        AppViewHolder(@NonNull View itemView) {
            super(itemView);
            ivIcon = itemView.findViewById(R.id.iv_app_icon);
            tvName = itemView.findViewById(R.id.tv_app_name);
            tvPackage = itemView.findViewById(R.id.tv_package_name);
            statusDot = itemView.findViewById(R.id.status_dot);
            cardView = (CardView) itemView;
        }

        void bind(AppInfo app) {
            ivIcon.setImageDrawable(app.getIcon());
            tvName.setText(app.getAppName());
            tvPackage.setText(app.getPackageName());
            statusDot.setBackgroundTintList(
                    context.getColorStateList(
                            app.isRunning() ? R.color.status_active : R.color.status_inactive));

            cardView.setOnClickListener(v -> clickListener.onAppClick(app));
            cardView.setOnLongClickListener(v -> {
                longClickListener.onAppLongClick(app);
                return true;
            });
        }
    }
}
