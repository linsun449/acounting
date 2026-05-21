package com.example.mumuaccounting;

import android.app.ActivityManager;
import android.app.NotificationManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.app.AlertDialog;
import android.os.PowerManager;

import java.util.Set;

public class PaymentSettingFragment extends Fragment {

    private SwitchCompat switchNotification, switchAccessNotification, switchBackground;
    private LinearLayout layoutAccessNotification, layoutBackground;

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_payment_setting, container, false);

        switchNotification = view.findViewById(R.id.switch_notification);
        switchAccessNotification = view.findViewById(R.id.switch_access_notification);
        switchBackground = view.findViewById(R.id.switch_background);

        layoutAccessNotification = view.findViewById(R.id.permission_access_notification);
        layoutBackground = view.findViewById(R.id.permission_background);

        layoutAccessNotification.setOnClickListener(v -> handleNotificationAccessClick());
        layoutBackground.setOnClickListener(v -> handleBackgroundClick());

        switchAccessNotification.setOnClickListener(v -> handleNotificationAccessClick());
        switchBackground.setOnClickListener(v -> handleBackgroundClick());

        updateSwitchStates();

        view.findViewById(R.id.container_auto_accounting).setOnClickListener(v -> {
            if (!isNotificationListenerEnabled()) {
                Intent intent = new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS);
                startActivity(intent);
                Toast.makeText(requireContext(), "请开启通知访问权限以监听支付宝支付通知", Toast.LENGTH_LONG).show();
            }else {
                toggleNotificationListenerService(requireContext());
            }
        });

        return view;
    }

    private void toggleNotificationListenerService(Context context) {
        ComponentName thisComponent = new ComponentName(context, AlipayNotificationListener.class);
        PackageManager pm = context.getPackageManager();
        pm.setComponentEnabledSetting(thisComponent,
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        pm.setComponentEnabledSetting(thisComponent,
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
    }

    private void updateSwitchStates() {
        switchNotification.setChecked(canPostNotifications());
        switchAccessNotification.setChecked(isNotificationListenerEnabled());
        switchBackground.setChecked(hasFullBackgroundAccess());
    }

    public boolean canPostNotifications() {
        NotificationManager notificationManager =
                (NotificationManager) requireContext().getSystemService(Context.NOTIFICATION_SERVICE);
        return notificationManager.areNotificationsEnabled();
    }
    private boolean isNotificationListenerEnabled() {
        String pkgName = requireContext().getPackageName();
        Set<String> enabledListeners = NotificationManagerCompat.getEnabledListenerPackages(requireContext());
        return enabledListeners.contains(pkgName);
    }

    public boolean hasFullBackgroundAccess() {
        Context context = requireContext();
        PowerManager pm = (PowerManager) context.getSystemService(Context.POWER_SERVICE);
        boolean ignoresBatteryOptimizations = pm != null &&
                pm.isIgnoringBatteryOptimizations(context.getPackageName());

        boolean notBackgroundRestricted = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ActivityManager am = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
            notBackgroundRestricted = am != null && !am.isBackgroundRestricted();
        }
        return ignoresBatteryOptimizations && notBackgroundRestricted;
    }

    private void handleNotificationAccessClick() {
        if (!isNotificationListenerEnabled()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle("需要通知访问权限")
                    .setMessage("请开启通知访问权限，以便自动读取支付宝/微信的支付通知并记账。")
                    .setPositiveButton("去设置", (d, w) -> openNotificationAccessSettings())
                    .setNegativeButton("取消", null)
                    .show();
        } else {
            Toast.makeText(requireContext(), "通知访问权限已开启", Toast.LENGTH_SHORT).show();
        }
        switchAccessNotification.setChecked(isNotificationListenerEnabled());
    }
    private void openNotificationAccessSettings() {
        Intent intent = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
        startActivity(intent);
    }
    private void handleBackgroundClick() {
        new AlertDialog.Builder(requireContext())
                .setTitle("后台运行权限")
                .setMessage("为确保消费识别持续工作，请允许应用在后台运行。\n部分手机需在“电池”或“应用启动管理”中手动开启。")
                .setPositiveButton("去设置", (d, w) -> openAppDetailSettings())
                .setNeutralButton("提示", (d, w) ->
                        Toast.makeText(requireContext(), "请允许后台活动、自启动和关联启动", Toast.LENGTH_LONG).show())
                .setNegativeButton("取消", null)
                .show();
        switchBackground.setChecked(true);
    }

    private void openAppDetailSettings() {
        Intent intent = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS);
        Uri uri = Uri.fromParts("package", requireContext().getPackageName(), null);
        intent.setData(uri);
        startActivity(intent);
    }

    @Override
    public void onResume() {
        super.onResume();
        updateSwitchStates();
    }
}