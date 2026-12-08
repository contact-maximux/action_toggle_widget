package com.notepad.actiontoggle;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.auth.api.identity.AuthorizationClient;
import com.google.android.gms.common.api.Scope;

import java.util.Collections;

/** Completes a Google Task after the user taps its widget checkbox. */
public class GoogleTasksActionActivity extends Activity {
    public static final String EXTRA_LIST_ID = "google_task_list_id";
    public static final String EXTRA_TASK_ID = "google_task_id";
    public static final String EXTRA_TITLE = "action_title";
    public static final String EXTRA_TIME = "action_time";
    private static final int REQUEST_AUTHORIZATION = 7312;
    private AuthorizationClient authorizationClient;
    private String listId, taskId;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        listId = getIntent().getStringExtra(EXTRA_LIST_ID);
        taskId = getIntent().getStringExtra(EXTRA_TASK_ID);
        if (listId == null || taskId == null) { finish(); return; }
        new android.app.AlertDialog.Builder(this)
                .setTitle("Mark task as done?")
                .setMessage(actionDetails())
                .setPositiveButton("Done", (d, w) -> beginCompletion())
                .setNegativeButton("Keep Pending", (d, w) -> finish())
                .setOnCancelListener(d -> finish())
                .show();
    }


    private String actionDetails() {
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String time = getIntent().getStringExtra(EXTRA_TIME);
        String detail = title == null || title.trim().isEmpty() ? "Untitled task" : title;
        if (time != null && !time.trim().isEmpty()) detail += "\n" + time;
        return detail;
    }

    private void beginCompletion() {
        getSharedPreferences(ToggleWidgetProvider.PREFS, MODE_PRIVATE).edit()
                .putString(ToggleWidgetProvider.PENDING_TASK_ID, listId + "|" + taskId).apply();
        ToggleWidgetProvider.updateAll(this);
        authorizationClient = Identity.getAuthorizationClient(this);
        requestAuthorization();
    }

    private void requestAuthorization() {
        AuthorizationRequest request = AuthorizationRequest.builder()
                .setRequestedScopes(Collections.singletonList(new Scope(GoogleTasksManager.SCOPE)))
                .build();
        authorizationClient.authorize(request)
                .addOnSuccessListener(this, this::handleAuthorization)
                .addOnFailureListener(this, error -> fail("Google authorization failed: " + error.getMessage()));
    }

    private void handleAuthorization(AuthorizationResult result) {
        if (result.hasResolution()) {
            try {
                startIntentSenderForResult(result.getPendingIntent().getIntentSender(), REQUEST_AUTHORIZATION,
                        null, 0, 0, 0);
            } catch (Exception e) { fail("Could not open Google permission screen: " + e.getMessage()); }
            return;
        }
        String token = result.getAccessToken();
        if (token == null || token.isEmpty()) { fail("Google did not return an access token."); return; }
        GoogleTasksManager.completeTask(this, token, listId, taskId, (count, error) -> runOnUiThread(() -> {
            getSharedPreferences(ToggleWidgetProvider.PREFS, MODE_PRIVATE).edit()
                    .remove(ToggleWidgetProvider.PENDING_TASK_ID).apply();
            ToggleWidgetProvider.updateAll(this);
            if (error != null) Toast.makeText(this, "Could not complete task: " + error.getMessage(), Toast.LENGTH_LONG).show();
            else Toast.makeText(this, "Task completed", Toast.LENGTH_SHORT).show();
            finish();
        }));
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_AUTHORIZATION) return;
        if (resultCode != RESULT_OK || data == null) { fail("Google Tasks permission was cancelled."); return; }
        try { handleAuthorization(authorizationClient.getAuthorizationResultFromIntent(data)); }
        catch (Exception e) { fail("Google authorization failed: " + e.getMessage()); }
    }

    private void fail(String message) {
        getSharedPreferences(ToggleWidgetProvider.PREFS, MODE_PRIVATE).edit()
                .remove(ToggleWidgetProvider.PENDING_TASK_ID).apply();
        ToggleWidgetProvider.updateAll(this);
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
        finish();
    }
}
