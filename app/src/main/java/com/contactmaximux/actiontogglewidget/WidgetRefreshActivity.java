package com.notepad.actiontoggle;

import android.app.Activity;
import android.os.Bundle;
import android.widget.Toast;
import com.google.android.gms.auth.api.identity.AuthorizationClient;
import com.google.android.gms.auth.api.identity.AuthorizationRequest;
import com.google.android.gms.auth.api.identity.AuthorizationResult;
import com.google.android.gms.auth.api.identity.Identity;
import com.google.android.gms.common.api.Scope;
import java.util.Collections;

/** User-triggered widget refresh. Calendar is queried on render; Google Tasks are refreshed after fresh authorization. */
public class WidgetRefreshActivity extends Activity {
    private static final int REQUEST_AUTH = 8811;
    private AuthorizationClient client;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        ToggleWidgetProvider.updateAll(this);
        if (!GoogleTasksManager.isConnected(this)) {
            Toast.makeText(this, "Calendar refreshed. Connect Google Tasks in settings to refresh tasks.", Toast.LENGTH_LONG).show();
            finish(); return;
        }
        client = Identity.getAuthorizationClient(this);
        AuthorizationRequest request = AuthorizationRequest.builder()
                .setRequestedScopes(Collections.singletonList(new Scope(GoogleTasksManager.SCOPE))).build();
        client.authorize(request).addOnSuccessListener(this, this::handle)
                .addOnFailureListener(this, e -> fail("Refresh failed: " + e.getMessage()));
    }
    private void handle(AuthorizationResult result) {
        if (result.hasResolution()) {
            try { startIntentSenderForResult(result.getPendingIntent().getIntentSender(), REQUEST_AUTH, null, 0, 0, 0); }
            catch (Exception e) { fail("Could not open Google permission screen: " + e.getMessage()); }
            return;
        }
        String token = result.getAccessToken();
        if (token == null || token.isEmpty()) { fail("Google did not return an access token."); return; }
        GoogleTasksManager.sync(this, token, (count, error) -> runOnUiThread(() -> {
            if (error != null) Toast.makeText(this, "Google Tasks refresh failed: " + error.getMessage(), Toast.LENGTH_LONG).show();
            else Toast.makeText(this, "Calendar and " + count + " Google Tasks refreshed", Toast.LENGTH_SHORT).show();
            finish();
        }));
    }
    @Override protected void onActivityResult(int requestCode, int resultCode, android.content.Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_AUTH) return;
        if (resultCode != RESULT_OK || data == null) { fail("Google Tasks refresh permission was cancelled."); return; }
        try { handle(client.getAuthorizationResultFromIntent(data)); }
        catch (Exception e) { fail("Google authorization failed: " + e.getMessage()); }
    }
    private void fail(String message) { Toast.makeText(this, message, Toast.LENGTH_LONG).show(); finish(); }
}
