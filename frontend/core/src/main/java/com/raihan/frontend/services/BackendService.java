package com.raihan.frontend.services;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import okhttp3.*;

import java.io.IOException;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

public class BackendService {
    private static final String DEFAULT_BASE_URL = "http://localhost:8081";
    private static final MediaType JSON_MEDIA_TYPE = MediaType.parse("application/json; charset=utf-8");
    private static final OkHttpClient client = new OkHttpClient();

    private final String baseUrl;
    private final Json json;
    private Runnable unauthorizedHandler;

    public BackendService() {
        this.baseUrl = resolveBaseUrl();
        this.json = new Json();
        this.json.setOutputType(JsonWriter.OutputType.json);
    }

    public void setUnauthorizedHandler(Runnable handler) {
        this.unauthorizedHandler = handler;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    private String resolveBaseUrl() {
        String sysProp = System.getProperty("zomcalypse.api.url");
        if (sysProp != null && !sysProp.trim().isEmpty()) {
            return stripTrailingSlash(sysProp.trim());
        }

        String envUrl = System.getenv("ZOMCALYPSE_API_URL");
        if (envUrl != null && !envUrl.trim().isEmpty()) {
            return stripTrailingSlash(envUrl.trim());
        }

        if (Gdx.files != null) {
            try {
                FileHandle configFile = Gdx.files.internal("config.properties");
                if (configFile.exists()) {
                    Properties props = new Properties();
                    props.load(new StringReader(configFile.readString("UTF-8")));
                    String propUrl = props.getProperty("api.baseUrl");
                    if (propUrl != null && !propUrl.trim().isEmpty()) {
                        return stripTrailingSlash(propUrl.trim());
                    }
                }
            } catch (Exception e) {
                Gdx.app.error("CONFIG", "Failed to read config.properties, using default URL", e);
            }
        }

        return DEFAULT_BASE_URL;
    }

    private String stripTrailingSlash(String url) {
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public interface RequestCallback {
        void onSuccess(String response);
        void onError(String error);
    }

    public void createPlayer(String username, String password, RequestCallback callback) {
        Map<String, String> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("password", password);

        RequestBody body = RequestBody.create(json.toJson(payload), JSON_MEDIA_TYPE);

        Request request = new Request.Builder()
            .url(baseUrl + "/auth/signup")
            .post(body)
            .build();

        send(request, callback, false);
    }

    public void loginPlayer(String username, String password, RequestCallback callback) {
        Map<String, String> payload = new HashMap<>();
        payload.put("username", username);
        payload.put("password", password);

        RequestBody body = RequestBody.create(json.toJson(payload), JSON_MEDIA_TYPE);

        Request request = new Request.Builder()
            .url(baseUrl + "/auth/login")
            .post(body)
            .build();

        send(request, callback, false);
    }

    public void getPlayer(String token, RequestCallback callback) {
        Request request = new Request.Builder()
            .url(baseUrl + "/api/players/me")
            .get()
            .addHeader("Authorization", "Bearer " + token)
            .build();

        send(request, callback, true);
    }

    public void getLeaderboard(int limit, RequestCallback callback) {
        Request request = new Request.Builder()
            .url(baseUrl + "/api/players/leaderboard/high-score?limit=" + limit)
            .get()
            .build();

        send(request, callback, false);
    }

    public void submitScore(String token, int score, int zombiesKilled, int daysPassed, RequestCallback callback) {
        Map<String, Integer> payload = new HashMap<>();
        payload.put("value", score);
        payload.put("zombies_killed", zombiesKilled);
        payload.put("days_Passed", daysPassed);

        RequestBody body = RequestBody.create(json.toJson(payload), JSON_MEDIA_TYPE);

        Request request = new Request.Builder()
            .url(baseUrl + "/api/scores")
            .post(body)
            .addHeader("Authorization", "Bearer " + token)
            .build();

        send(request, callback, true);
    }

    public void getPlayerSaves(String token, RequestCallback callback) {
        Request request = new Request.Builder()
            .url(baseUrl + "/api/games")
            .get()
            .addHeader("Authorization", "Bearer " + token)
            .build();

        send(request, callback, true);
    }

    public void saveGameData(String token, String jsonSaveData, RequestCallback callback) {
        RequestBody body = RequestBody.create(jsonSaveData, JSON_MEDIA_TYPE);

        Request request = new Request.Builder()
            .url(baseUrl + "/api/games/save")
            .post(body)
            .addHeader("Authorization", "Bearer " + token)
            .build();

        send(request, callback, true);
    }

    public void pingBackend() {
        Request request = new Request.Builder()
            .url(baseUrl + "/api/info")
            .get()
            .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                response.close();
            }
        });
    }

    private String extractErrorMessage(int code, String rawBody) {
        if (rawBody != null && !rawBody.trim().isEmpty()) {
            try {
                JsonValue parsed = new JsonReader().parse(rawBody);
                if (parsed != null && parsed.has("error")) {
                    return parsed.getString("error");
                }
            } catch (Exception ignored) {
                // Fall back to HTTP status code when response is not JSON
            }
        }
        return "HTTP " + code;
    }

    private void send(Request request, RequestCallback callback, boolean notifyUnauthorized) {
        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError(e.getMessage() != null ? e.getMessage() : "Network error");
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                try (ResponseBody responseBody = response.body()) {
                    String bodyText = responseBody != null ? responseBody.string() : "";
                    if (response.isSuccessful()) {
                        callback.onSuccess(bodyText);
                    } else {
                        if (notifyUnauthorized && response.code() == 401 && unauthorizedHandler != null) {
                            unauthorizedHandler.run();
                        }
                        callback.onError(extractErrorMessage(response.code(), bodyText));
                    }
                }
            }
        });
    }
}
