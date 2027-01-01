package com.example.fitnessisus;

import android.os.Handler;
import android.os.Looper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.ref.WeakReference;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class WeatherTask {

    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    private static final Handler MAIN_HANDLER = new Handler(Looper.getMainLooper());

    private final WeakReference<MainActivity> activityRef;
    private final FileAndDatabaseHelper helper;
    private final boolean online;
    private final String cityName;

    public WeatherTask(MainActivity activity, FileAndDatabaseHelper helper, boolean online) {
        this.activityRef = new WeakReference<>(activity);
        this.helper = helper;
        this.online = online;

        String[] parts = helper.getCityName().split(", ");
        this.cityName = parts.length > 0 ? parts[parts.length - 1] : "";
    }

    public void execute() {
        EXECUTOR.execute(() -> {
            try {
                if (!helper.getShowDigitalClockStatus() && helper.hasWeatherConditions()) {
                    MAIN_HANDLER.post(() -> {
                        MainActivity activity = activityRef.get();
                        if (activity != null && MainActivity.isActivityActive())
                            activity.setAvailableWeatherInfo();
                    });
                }

                if (online && !helper.getShowDigitalClockStatus() && !cityName.isEmpty())
                    fetchWeatherData();
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }

    private void fetchWeatherData() throws IOException {
        String apiKey = BuildConfig.OPENWEATHER_API_KEY;
        if (apiKey == null || apiKey.trim().isEmpty())
            return;

        String encodedCity = URLEncoder.encode(cityName, StandardCharsets.UTF_8.name());
        URL url = new URL("https://api.openweathermap.org/data/2.5/weather?q="
                + encodedCity + "&units=metric&appid=" + apiKey);

        HttpURLConnection con = (HttpURLConnection) url.openConnection();
        try {
            con.setRequestMethod("GET");
            con.setConnectTimeout(8000);
            con.setReadTimeout(8000);

            if (con.getResponseCode() != 200)
                return;

            StringBuilder response = new StringBuilder();
            try (BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()))) {
                String line;
                while ((line = in.readLine()) != null)
                    response.append(line);
            }

            String json = response.toString();
            MAIN_HANDLER.post(() -> {
                MainActivity activity = activityRef.get();
                if (activity != null && MainActivity.isActivityActive())
                    activity.updateWeatherInfo(json);
            });
        } finally {
            con.disconnect();
        }
    }
}
