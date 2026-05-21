package com.example.mumuaccounting;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LLMApi {
    private static final String API_SPARK_URL = "https://spark-api-open.xf-yun.com/v1/chat/completions";
    private static final String API_SPARK_KEY = "Bearer qyHwIMAUIJzXSvNQjOYi:kBvGzXDEQruEjONZdVPi";
    private static final String API_QWEN_URL = "https://maas-api.cn-huabei-1.xf-yun.com/v1/chat/completions";
    private static final String API_QWEN_KEY = "sk-VWYcxFlME5ccFHSA787aAf68D36640CfB63fF3713933B7Ae";
    private static final String API_QWEN_ID = "xop3qwen1b7";
    private static final String API_DMX_URL = "https://www.dmxapi.cn/v1/chat/completions";
    private static final String API_DMX_KEY = "sk-A7zdzfMuhfSKvzwFC06J322TS3q1MVe9UqaoqeqBa16M4rkJ";
    public static final String API_DMX_QWEN3_8B = "Qwen3-8B";
    public static final String API_DMX_GLM4_5_Flash = "GLM-4.5-Flash";
    public static final String API_DMX_GLMZ1_Flash = "GLM-Z1-Flash";
    public static final String API_DMX_HUNYUAN_MT_7B = "Hunyuan-MT-7B";
    public static final String API_DMX_HUNYUAN_LITE = "hunyuan-lite";
    public static final String API_DMX_GLM_4_1V_THINKING_FLASH = "GLM-4.1V-Thinking-Flash";
    public static final String[] API_DMX_MODEL = {"Qwen3-8B",
            "GLM-4.5-Flash", "GLM-Z1-Flash",
            "Hunyuan-MT-7B", "hunyuan-lite", "GLM-4.1V-Thinking-Flash"
    };


    public static JSONObject callSparkApi(String text) throws IOException, JSONException {

        OkHttpClient client = new OkHttpClient();

        String prompt = text;

        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", prompt);

        JSONArray messages = new JSONArray();
        messages.put(message);

        JSONObject json = new JSONObject();
        json.put("max_tokens", 4096);
        json.put("top_k", 1);
        json.put("temperature", 0.1);
        json.put("model", "lite");
        json.put("stream", false);
        json.put("messages", messages);

        RequestBody body = RequestBody.create(
                json.toString(),
                MediaType.get("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(API_SPARK_URL)
                .addHeader("Authorization", API_SPARK_KEY)
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Unexpected code " + response);
            }

            String respBody = response.body().string();
            JSONObject obj = new JSONObject(respBody);
            JSONArray choices = obj.getJSONArray("choices");
            JSONObject messageObj = choices.getJSONObject(0).getJSONObject("message");

            return new JSONObject(messageObj.getString("content"));
        }
    }

    public static JSONObject callQwenApi(String text) throws IOException, JSONException {
        OkHttpClient client = new OkHttpClient();

        JSONObject message = new JSONObject();
        message.put("role", "user");
        message.put("content", text);

        JSONArray messages = new JSONArray();
        messages.put(message);

        JSONObject json = new JSONObject();
        json.put("model", API_QWEN_ID);
        json.put("messages", messages);
        json.put("temperature", 0.7);
        json.put("max_tokens", 4096);
        json.put("stream", false);

        RequestBody body = RequestBody.create(
                json.toString(),
                MediaType.get("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(API_QWEN_URL)
                .addHeader("Authorization", "Bearer " + API_QWEN_KEY)
                .addHeader("Content-Type", "application/json")
                .addHeader("lora_id", "0")
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Request failed: " + response.code() + ", body: " + response.body().string());
            }

            String respBody = response.body().string();
            JSONObject obj = new JSONObject(respBody);
            JSONArray choices = obj.getJSONArray("choices");
            JSONObject messageObj = choices.getJSONObject(0).getJSONObject("message");

            return new JSONObject(messageObj.getString("content"));
        }
    }


    public static JSONObject callDmxApi(String model, String userMessage) throws IOException, org.json.JSONException {
        OkHttpClient client = new OkHttpClient();

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", userMessage);

        JSONArray messages = new JSONArray();
        messages.put(userMsg);

        JSONObject json = new JSONObject();
        json.put("model", model);
        json.put("messages", messages);
        json.put("temperature", 0.7);
        json.put("max_tokens", 4096);
        json.put("stream", false);

        RequestBody body = RequestBody.create(
                json.toString(),
                MediaType.get("application/json; charset=utf-8")
        );

        Request request = new Request.Builder()
                .url(API_DMX_URL)
                .addHeader("Authorization", "Bearer " + API_DMX_KEY)
                .addHeader("Content-Type", "application/json")
                .post(body)
                .build();

        try (Response response = client.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Request failed: " + response.code() + ", body: " + response.body().string());
            }

            String respBody = response.body().string();
            JSONObject obj = new JSONObject(respBody);
            JSONArray choices = obj.getJSONArray("choices");
            JSONObject messageObj = choices.getJSONObject(0).getJSONObject("message");

            return new JSONObject(messageObj.getString("content"));
        }
    }
}
