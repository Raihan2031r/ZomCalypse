package com.raihan.frontend;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import com.raihan.frontend.observers.ScoreManager;
import com.raihan.frontend.save.SaveDTO;
import com.raihan.frontend.services.BackendService;

public class GameManager {
    private static GameManager instance;
    private final ScoreManager scoreManager;
    private String authToken;
    private BackendService backendService;
    private String username;

    private GameManager(){
        scoreManager = new ScoreManager();
        backendService = new BackendService();
        backendService.setUnauthorizedHandler(this::logout);
        backendService.pingBackend();
    }

    public static GameManager getInstance() {
        if (instance == null) {
            instance = new GameManager();
        }

        return instance;
    }

    public BackendService getBackendService() {
        return backendService;
    }

    public ScoreManager getScoreManager() {
        return scoreManager;
    }

    public void setAuthToken(String token) {
        authToken = token;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public void logout() {
        authToken = null;
        username = null;
        Gdx.app.log("PLAYER", "Session cleared.");
    }

    public interface LoginCallback {
        void onSuccess(String token);
        void onError(String error);
    }

    public void loginPlayer(String username, String password, LoginCallback callback) {
        backendService.loginPlayer(username, password, new BackendService.RequestCallback() {
            @Override
            public void onSuccess(String response) {
                try {
                    JsonValue parse = new JsonReader().parse(response);
                    authToken = parse.getString("token");
                    GameManager.this.username = username;
                    Gdx.app.log("PLAYER", "Login berhasil sebagai: " + username);
                    callback.onSuccess(authToken);
                } catch (Exception e) {
                    Gdx.app.error("JSON_ERROR", "Gagal parsing token", e);
                    callback.onError(e.getMessage());
                }
            }

            @Override
            public void onError(String error) {
                Gdx.app.error("LOGIN_ERROR", error);
                callback.onError(error);
            }
        });
    }

    public void registerPlayer(String username, String password, LoginCallback callback) {
        backendService.createPlayer(username, password, new BackendService.RequestCallback() {
            @Override
            public void onSuccess(String response) {
                Gdx.app.log("PLAYER", "Pendaftaran berhasil");
                loginPlayer(username, password, callback);
            }

            @Override
            public void onError(String error) {
                Gdx.app.error("REGISTER_ERROR", error);
                callback.onError(error);
            }
        });
    }

    public String getUsername() {
        return username;
    }

    public void endGame() {
        if (authToken == null) {
            Gdx.app.log("SCORE", "Pemain offline, skor tidak dikirim ke server.");
            return;
        }

        int score = scoreManager.getTotalScore();
        int zombieKilled = scoreManager.getZombieKills();
        int daysPassed = scoreManager.getDaysSurvived();

        backendService.submitScore(authToken, score, zombieKilled, daysPassed, new BackendService.RequestCallback() {
            @Override
            public void onSuccess(String response) {
                Gdx.app.log("SCORE_SUCCESS", "Berhasil mensubmit score ke Leaderboard!");
            }

            @Override
            public void onError(String error) {
                Gdx.app.error("SCORE_ERROR", error);
            }
        });
    }

    public String getAuthToken() {
        return authToken;
    }

    public void saveGameToCloud(SaveDTO saveData, BackendService.RequestCallback callback) {
        if (authToken == null) {
            Gdx.app.error("SAVE", "Pemain belum login. Save tidak dikirim ke cloud.");
            callback.onError("Not logged in");
            return;
        }

        Json json = new Json();
        json.setOutputType(JsonWriter.OutputType.json);
        String jsonString = json.toJson(saveData);

        backendService.saveGameData(authToken, jsonString, new BackendService.RequestCallback() {
            @Override
            public void onSuccess(String response) {
                Gdx.app.log("SAVE_SUCCESS", "Game berhasil disimpan ke Cloud!");
                callback.onSuccess(response);
            }

            @Override
            public void onError(String error) {
                Gdx.app.error("SAVE_ERROR", "Gagal menyimpan ke Cloud: " + error);
                callback.onError(error);
            }
        });
    }
}
