package com.notepad.actiontoggle;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Google Tasks REST API access. Access tokens are supplied by Play Services AuthorizationClient
 * and are deliberately not persisted; only the user's task data is cached for widget rendering. */
public final class GoogleTasksManager {
    public static final String SCOPE = "https://www.googleapis.com/auth/tasks";
    private static final String CACHE_KEY = "google_tasks_cache_v1";
    private static final String CONNECTED_KEY = "google_tasks_connected";
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();

    public interface SyncCallback {
        void onComplete(int taskCount, Exception error);
    }

    private GoogleTasksManager() { }

    public static JSONArray readCachedTasks(Context context) {
        String raw = context.getSharedPreferences(ToggleWidgetProvider.PREFS, Context.MODE_PRIVATE)
                .getString(CACHE_KEY, "[]");
        try { return new JSONArray(raw); }
        catch (Exception ignored) { return new JSONArray(); }
    }

    public static boolean isConnected(Context context) {
        return context.getSharedPreferences(ToggleWidgetProvider.PREFS, Context.MODE_PRIVATE)
                .getBoolean(CONNECTED_KEY, false);
    }

    public static void sync(Context context, String accessToken, SyncCallback callback) {
        Context app = context.getApplicationContext();
        IO.execute(() -> {
            try {
                JSONArray tasks = fetchAllTasks(accessToken);
                SharedPreferences prefs = app.getSharedPreferences(ToggleWidgetProvider.PREFS, Context.MODE_PRIVATE);
                prefs.edit().putString(CACHE_KEY, tasks.toString()).putBoolean(CONNECTED_KEY, true).apply();
                ToggleWidgetProvider.updateAll(app);
                if (callback != null) callback.onComplete(tasks.length(), null);
            } catch (Exception e) {
                if (callback != null) callback.onComplete(0, e);
            }
        });
    }

    public static void completeTask(Context context, String accessToken, String listId, String taskId,
                                    SyncCallback callback) {
        Context app = context.getApplicationContext();
        IO.execute(() -> {
            try {
                String url = "https://tasks.googleapis.com/tasks/v1/lists/" + enc(listId)
                        + "/tasks/" + enc(taskId);
                JSONObject body = new JSONObject();
                body.put("status", "completed");
                request("PATCH", url, accessToken, body.toString());
                JSONArray tasks = fetchAllTasks(accessToken);
                app.getSharedPreferences(ToggleWidgetProvider.PREFS, Context.MODE_PRIVATE).edit()
                        .putString(CACHE_KEY, tasks.toString()).putBoolean(CONNECTED_KEY, true).apply();
                ToggleWidgetProvider.updateAll(app);
                if (callback != null) callback.onComplete(tasks.length(), null);
            } catch (Exception e) {
                if (callback != null) callback.onComplete(0, e);
            }
        });
    }

    private static JSONArray fetchAllTasks(String token) throws Exception {
        JSONArray output = new JSONArray();
        String nextListPage = null;
        do {
            String listUrl = "https://tasks.googleapis.com/tasks/v1/users/@me/lists?maxResults=1000"
                    + (nextListPage == null ? "" : "&pageToken=" + enc(nextListPage));
            JSONObject lists = new JSONObject(request("GET", listUrl, token, null));
            JSONArray items = lists.optJSONArray("items");
            if (items != null) {
                for (int i = 0; i < items.length(); i++) {
                    JSONObject list = items.optJSONObject(i);
                    if (list == null) continue;
                    String listId = list.optString("id", "");
                    String listTitle = list.optString("title", "Tasks");
                    if (listId.isEmpty()) continue;
                    String nextTaskPage = null;
                    do {
                        String tasksUrl = "https://tasks.googleapis.com/tasks/v1/lists/" + enc(listId)
                                + "/tasks?maxResults=100&showCompleted=true&showDeleted=false&showHidden=false"
                                + (nextTaskPage == null ? "" : "&pageToken=" + enc(nextTaskPage));
                        JSONObject page = new JSONObject(request("GET", tasksUrl, token, null));
                        JSONArray taskItems = page.optJSONArray("items");
                        if (taskItems != null) {
                            for (int j = 0; j < taskItems.length(); j++) {
                                JSONObject task = taskItems.optJSONObject(j);
                                if (task == null || task.optBoolean("deleted", false)) continue;
                                JSONObject saved = new JSONObject();
                                saved.put("id", task.optString("id", ""));
                                saved.put("listId", listId);
                                saved.put("listTitle", listTitle);
                                saved.put("title", task.optString("title", "Untitled task"));
                                saved.put("due", task.optString("due", ""));
                                saved.put("status", task.optString("status", "needsAction"));
                                if (!saved.optString("id").isEmpty()) output.put(saved);
                            }
                        }
                        nextTaskPage = page.optString("nextPageToken", null);
                        if (nextTaskPage != null && nextTaskPage.isEmpty()) nextTaskPage = null;
                    } while (nextTaskPage != null);
                }
            }
            nextListPage = lists.optString("nextPageToken", null);
            if (nextListPage != null && nextListPage.isEmpty()) nextListPage = null;
        } while (nextListPage != null);
        return output;
    }

    private static String request(String method, String urlText, String token, String body) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(urlText).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(15000);
        connection.setReadTimeout(20000);
        connection.setRequestProperty("Authorization", "Bearer " + token);
        connection.setRequestProperty("Accept", "application/json");
        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream out = connection.getOutputStream()) {
                out.write(body.getBytes("UTF-8"));
            }
        }
        int code = connection.getResponseCode();
        InputStream stream = code >= 200 && code < 300 ? connection.getInputStream() : connection.getErrorStream();
        StringBuilder result = new StringBuilder();
        if (stream != null) {
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, "UTF-8"))) {
                String line;
                while ((line = reader.readLine()) != null) result.append(line);
            }
        }
        connection.disconnect();
        if (code < 200 || code >= 300)
            throw new Exception("Google Tasks API error " + code + (result.length() == 0 ? "" : ": " + result));
        return result.toString();
    }

    private static String enc(String value) throws Exception {
        return URLEncoder.encode(value, "UTF-8").replace("+", "%20");
    }

    public static boolean isOverdue(String due) {
        if (due == null || due.length() < 10) return false;
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        return due.substring(0, 10).compareTo(today) < 0;
    }

    public static String taskDueDateLabel(String due) {
        if (due == null || due.length() < 10) return "";
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(due.substring(0, 10));
            return new SimpleDateFormat("d MMM", Locale.getDefault()).format(date);
        } catch (Exception ignored) { return due.substring(0, 10); }
    }

    public static boolean isTodayOrOverdue(String due) {
        if (due == null || due.length() < 10) return false;
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        return due.substring(0, 10).compareTo(today) <= 0;
    }

    public static boolean isWithinAgendaRange(String due, int days) {
        if (due == null || due.length() < 10) return true; // Undated tasks stay in Later.
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        // Match the calendar Instances query: [today at 00:00, today + days at 00:00).
        // The end date is exclusive, so a 7-day range includes today through day 6.
        Calendar endExclusive = Calendar.getInstance();
        endExclusive.set(Calendar.HOUR_OF_DAY, 0);
        endExclusive.set(Calendar.MINUTE, 0);
        endExclusive.set(Calendar.SECOND, 0);
        endExclusive.set(Calendar.MILLISECOND, 0);
        endExclusive.add(Calendar.DAY_OF_YEAR, Math.max(1, days));
        String endDayExclusive = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(endExclusive.getTime());
        String day = due.substring(0, 10);
        return day.compareTo(today) > 0 && day.compareTo(endDayExclusive) < 0;
    }

    public static String taskWhenLabel(String due) {
        if (due == null || due.length() < 10) return "No due date";
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        String day = due.substring(0, 10);
        if (day.compareTo(today) < 0) return "Overdue";
        if (day.equals(today)) return "Today";
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(day);
            return new SimpleDateFormat("EEE · d MMM", Locale.getDefault()).format(date);
        } catch (Exception ignored) { return day; }
    }
}
