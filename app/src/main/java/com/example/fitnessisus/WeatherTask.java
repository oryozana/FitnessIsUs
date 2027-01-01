package com.example.fitnessisus;

import android.os.AsyncTask;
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

public class WeatherTask extends AsyncTask<Void, Void, Void> {

    private static final String WEATHER_API_KEY = "7fd9239e91743947217f48e81e11c139";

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

    @Override
    protected Void doInBackground(Void... voids) {
        try {
            if (!helper.getShowDigitalClockStatus() && helper.hasWeatherConditions()) {
                new Handler(Looper.getMainLooper()).post(() -> {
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
        return null;
    }

    private void fetchWeatherData() throws IOException {
        String encodedCity = URLEncoder.encode(cityName, StandardCharsets.UTF_8.name());
        URL url = new URL("https://api.openweathermap.org/data/2.5/weather?q="
                + encodedCity + "&units=metric&appid=" + WEATHER_API_KEY);

        HttpURLConnection con = (HttpURLConnection) url.openConnection();
        con.setRequestMethod("GET");

        if (con.getResponseCode() != 200)
            return;

        StringBuilder response = new StringBuilder();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(con.getInputStream()))) {
            String line;
            while ((line = in.readLine()) != null)
                response.append(line);
        }

        String json = response.toString();
        new Handler(Looper.getMainLooper()).post(() -> {
            MainActivity activity = activityRef.get();
            if (activity != null && MainActivity.isActivityActive())
                activity.updateWeatherInfo(json);
        });
    }
}
