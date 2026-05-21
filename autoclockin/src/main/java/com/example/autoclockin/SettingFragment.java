package com.example.autoclockin;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatImageButton;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DividerItemDecoration;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import okhttp3.Call;
import okhttp3.Response;

/**
 * A simple {@link Fragment} subclass.
 * Use the {@link SettingFragment#newInstance} factory method to
 * create an instance of this fragment.
 */
public class SettingFragment extends Fragment {

    // TODO: Rename parameter arguments, choose names that match
    // the fragment initialization parameters, e.g. ARG_ITEM_NUMBER
    private static final String ARG_PARAM1 = "param1";
    private static final String ARG_PARAM2 = "param2";

    // TODO: Rename and change types of parameters
    private String mParam1;
    private String mParam2;

    private ActivityResultLauncher<Intent> importCsvLauncher;

    private AppCompatImageButton btnExport;
    private AppCompatImageButton btnImport;;
    private AppCompatImageButton btnUpload;
    private AppCompatImageButton btnDownload;

    private DBHelper dbHelper;

    public SettingFragment() {
        // Required empty public constructor
    }

    /**
     * Use this factory method to create a new instance of
     * this fragment using the provided parameters.
     *
     * @param param1 Parameter 1.
     * @param param2 Parameter 2.
     * @return A new instance of fragment SettingFragment.
     */
    // TODO: Rename and change types and number of parameters
    public static SettingFragment newInstance(String param1, String param2) {
        SettingFragment fragment = new SettingFragment();
        Bundle args = new Bundle();
        args.putString(ARG_PARAM1, param1);
        args.putString(ARG_PARAM2, param2);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (getArguments() != null) {
            mParam1 = getArguments().getString(ARG_PARAM1);
            mParam2 = getArguments().getString(ARG_PARAM2);
        }
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        // Inflate the layout for this fragment
        View view =  inflater.inflate(R.layout.fragment_setting, container, false);

        dbHelper = new DBHelper(requireContext());

        btnExport = view.findViewById(R.id.btn_export);
        btnImport = view.findViewById(R.id.btn_import);
        btnUpload = view.findViewById(R.id.btn_upload);
        btnDownload = view.findViewById(R.id.btn_download);

        btnUpload.setOnClickListener(v -> uploadData());
        btnDownload.setOnClickListener(v -> downloadData());
        btnExport.setOnClickListener(v -> exportData());
        btnImport.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("text/*");
            importCsvLauncher.launch(Intent.createChooser(intent, "选择 CSV 文件"));
        });

        importCsvLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null) {
                            ExportHelper.importCsvToDb(requireContext(), uri, dbHelper.getWritableDatabase());
                        }
                    }
                });
        return view;
    }

    private void exportData(){
        String viewName = "clockin";

        List<WorkSession> sessions = dbHelper.getSessions(viewName);

        String fileName = "work_sessions_" + viewName + "_" + System.currentTimeMillis();
        ExportHelper.exportWorkSessions(requireContext(), sessions, fileName);
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private void uploadData() {
        Context context = requireContext();

        View view = LayoutInflater.from(context).inflate(R.layout.dialog_backup_config, null);

        TextInputLayout aliasLayout = view.findViewById(R.id.textInputAlias);
        TextInputEditText etAlias = view.findViewById(R.id.aliasName);

        TextInputLayout passwordLayout = view.findViewById(R.id.textInputPassword);
        TextInputEditText etPassword = view.findViewById(R.id.editPassword);

        new AlertDialog.Builder(context)
            .setTitle("☁️ 上传到云端")
            .setView(view)
            .setPositiveButton("上传", (dialog, which) -> {
                String alias = Objects.requireNonNull(etAlias.getText()).toString().trim();
                String password = Objects.requireNonNull(etPassword.getText()).toString().trim();
                if (alias.isEmpty()) {
                    aliasLayout.setError("请输入备份名称");
                    return;
                }
                if (password.isEmpty()) {
                    passwordLayout.setError("请输入加密密码");
                    return;
                }
                List<WorkSession> sessions = dbHelper.getSessions("clockin");
                if (sessions == null || sessions.isEmpty()) {
                    Toast.makeText(context, "没有打卡数据可上传", Toast.LENGTH_SHORT).show();
                    return;
                }
                ExportHelper.uploadWorkSessionsToSupabase(context, sessions, alias, password,
                    new okhttp3.Callback() {
                        @Override
                        public void onFailure(okhttp3.Call call, IOException e) {
                            requireActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(), "上传失败-: " + e.getMessage(), Toast.LENGTH_LONG).show());
                        }
                        @Override
                        public void onResponse(@NonNull okhttp3.Call call, @NonNull Response response) throws IOException {
                            String error = response.body() != null ? response.body().string() : "Unknown error";
                            String msg = response.isSuccessful() ?
                                    alias + " 上传成功！":
                                    "上传失败: " + response.code() + " " + error;
                            requireActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(), msg, Toast.LENGTH_LONG).show());
                            response.close();
                        }
                    });
            })
            .setNegativeButton("取消", null)
            .show();
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private void downloadData() {
        SupaBaseHelper.listBackupAliases(new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), e.toString(), Toast.LENGTH_LONG).show());
                }
            }
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                try {
                    if (!response.isSuccessful()) {
                        String error = response.body() != null ? response.body().string() : "Unknown error";
                        if (isAdded()) {
                            requireActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(),
                                            "List failed: " + response.code() + " - " + error,
                                            Toast.LENGTH_LONG).show());
                        }
                        return;
                    }
                    List<String> aliases = new ArrayList<>();
                    List<String> times = new ArrayList<>();
                    try {
                        assert response.body() != null;
                        JSONArray array = new JSONArray(response.body().string());
                        for (int i = 0; i < array.length(); i++) {
                            JSONObject obj = array.getJSONObject(i);
                            String fullName = obj.getString("name");
                            String ModifiedTime = obj.getString("updated_at");
                            if (fullName.endsWith(".aci")) {
                                String alias = fullName.substring(0, fullName.lastIndexOf(".aci"));
                                aliases.add(alias);
                                times.add(ModifiedTime);
                            }
                        }
                    } catch (Exception e) {
                        if (isAdded()) {
                            requireActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(), "Parse error: " + e.getMessage(),
                                            Toast.LENGTH_LONG).show());
                        }
                        return;
                    }

                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            BottomSheetDialog bottomSheet = new BottomSheetDialog(requireContext());
                            View sheetView = LayoutInflater.from(requireContext())
                                    .inflate(R.layout.bottom_sheet_backup, null);
                            RecyclerView recyclerView = sheetView.findViewById(R.id.recyclerView);
                            View emptyView = sheetView.findViewById(R.id.layoutEmpty);

                            if (aliases.isEmpty()) {
                                recyclerView.setVisibility(View.GONE);
                                emptyView.setVisibility(View.VISIBLE);
                            } else {
                                recyclerView.setVisibility(View.VISIBLE);
                                emptyView.setVisibility(View.GONE);
                                recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
                                recyclerView.setAdapter(new BackupAdapter(aliases, times,  v -> {
                                    String alias = (String) v.getTag();
                                    bottomSheet.dismiss();
                                    SettingFragment.this.downloadData(alias);
                                }));
                            }

                            bottomSheet.setContentView(sheetView);
                            bottomSheet.show();

                        });
                    }

                } finally {
                    response.close();
                }
            }
        });
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    private void downloadData(String alias) {
        SupaBaseHelper.downloadAndDecryptBackup(alias, new okhttp3.Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (isAdded()) {
                    requireActivity().runOnUiThread(() ->
                            Toast.makeText(requireContext(), e.toString(), Toast.LENGTH_LONG).show());
                }
            }
            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) {
                try {
                    if (!response.isSuccessful()) {
                        String errorBody = response.body() != null ? response.body().string() : "No error body";
                        if (isAdded()) {
                            requireActivity().runOnUiThread(() ->
                                    Toast.makeText(requireContext(),
                                            "Download failed: " + response.code() + " - " + errorBody,
                                            Toast.LENGTH_LONG).show());
                        }
                        return;
                    }

                    String encryptedData = response.body().string();

                    if (isAdded()) {
                        requireActivity().runOnUiThread(() -> {
                            View view = LayoutInflater.from(requireContext())
                                    .inflate(R.layout.dialog_input_password, null);
                            TextInputEditText editText = view.findViewById(R.id.editPassword);

                            new AlertDialog.Builder(requireContext())
                                    .setTitle("输入密码")
                                    .setView(view)
                                    .setPositiveButton("确定", (dialog, which) -> {
                                        String password = editText.getText().toString().trim();
                                        if (password.isEmpty()) {
                                            Toast.makeText(requireContext(), "密码不能为空", Toast.LENGTH_SHORT).show();
                                            return;
                                        }
                                        try {
                                            String decryptedCsv = AESUtil.decrypt(password, encryptedData);
                                            ExportHelper.importCsvStringToDb(requireContext(), decryptedCsv,
                                                    dbHelper.getWritableDatabase());
                                            Toast.makeText(requireContext(), "恢复成功！", Toast.LENGTH_SHORT).show();
                                        } catch (Exception e) {
                                            Toast.makeText(requireContext(), "解密失败，请检查密码", Toast.LENGTH_LONG).show();
                                            e.printStackTrace();
                                        }
                                    })
                                    .setNegativeButton("取消", null)
                                    .show();
                        });
                    }
                } catch (Exception e) {
                    if (isAdded()) {
                        requireActivity().runOnUiThread(() ->
                                Toast.makeText(requireContext(), e.toString(), Toast.LENGTH_LONG).show());
                    }
                } finally {
                    response.close();
                }
            }
        });
    }

    private int dpToPx(int dp, Context context) {
        return (int) TypedValue.applyDimension(
                TypedValue.COMPLEX_UNIT_DIP, dp,
                context.getResources().getDisplayMetrics()
        );
    }

    public static class BackupAdapter extends RecyclerView.Adapter<BackupAdapter.ViewHolder> {
        private final List<String> alias;
        private final List<String> times;
        private final View.OnClickListener listener;
        public BackupAdapter(List<String> alias, List<String> times, View.OnClickListener listener) {
            this.alias = alias;
            this.times = times;
            this.listener = listener;
        }
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_backup_sheet, parent, false);
            return new ViewHolder(view);
        }
        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            holder.bind(alias.get(position), times.get(position));
            holder.itemView.setTag(alias.get(position));
            holder.itemView.setOnClickListener(listener);
        }
        @Override
        public int getItemCount() {
            return alias.size();
        }
        static class ViewHolder extends RecyclerView.ViewHolder {
            TextView textAlias;
            TextView textTime;
            ViewHolder(View itemView) {
                super(itemView);
                textAlias = itemView.findViewById(R.id.textAlias);
                textTime = itemView.findViewById(R.id.textTime);
            }
            void bind(String alias, String time) {
                textAlias.setText(alias);
                textTime.setText(time);
            }
        }
    }
}