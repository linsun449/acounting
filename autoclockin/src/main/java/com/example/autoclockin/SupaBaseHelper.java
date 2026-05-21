package com.example.autoclockin;

import android.content.Context;
import android.os.Build;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.RequiresApi;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class SupaBaseHelper {
    static String projectUrl = "https://lqtkvlqjpksqpstbtvfz.supabase.co";
    static String apiKey = "sb_publishable_g750Ivv91yaN2Y4wLBI3AQ_-3OV9U6Q";
    static String bucketName = "android";
    public static void listBackupAliases(Callback callback) {
        String url = projectUrl + "/storage/v1/object/list/" + bucketName;

        MediaType jsonType = MediaType.get("application/json; charset=utf-8");
        String jsonBody = "{"
                + "\"prefix\": \"autoclickin/\","
                + "\"limit\": 100,"
                + "\"offset\": 0"
                + "}";

        RequestBody body = RequestBody.create(jsonBody, jsonType);
        Request request = new Request.Builder().url(url)
                .post(body).header("apikey", apiKey)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .build();
        new OkHttpClient().newCall(request).enqueue(callback);
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    public static void downloadAndDecryptBackup(String alias, Callback decryptionCallback) {

        String objectPath = "autoclickin/" + alias + ".aci";
        String url = projectUrl + "/storage/v1/object/" + bucketName + "/" + objectPath;
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(url).get()
                .header("Authorization", "Bearer " + apiKey)
                .build();
        client.newCall(request).enqueue(decryptionCallback);
    }

    @RequiresApi(api = Build.VERSION_CODES.O)
    public static void EncryptBackupAndUpload(Context context, String csvContent,
                                              String alias, String password,
                                              Callback clientCallback){
        String encryptedData;
        try {
            encryptedData = AESUtil.encrypt(password, csvContent);
        } catch (Exception e) {
            Toast.makeText(context, "加密失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            return;
        }
        String fileName = alias + ".aci";
        byte[] fileBytes = encryptedData.getBytes(StandardCharsets.UTF_8);

        OkHttpClient client = new OkHttpClient();
        String url = projectUrl + "/storage/v1/object/" + bucketName + "/autoclickin/" + fileName;
        RequestBody body = RequestBody.create(fileBytes, MediaType.get("application/octet-stream"));
        Request request = new Request.Builder().url(url).put(body).header("apikey", apiKey)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/octet-stream").build();

        client.newCall(request).enqueue(clientCallback);
    }
}
