package com.notepad.actiontoggle;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;

/** Confirms hiding an agenda event before changing the widget. */
public class AgendaConfirmationActivity extends Activity {
    public static final String EXTRA_EVENT_ID = "confirm_event_id";
    public static final String EXTRA_TITLE = "action_title";
    public static final String EXTRA_TIME = "action_time";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        String id = getIntent().getStringExtra(EXTRA_EVENT_ID);
        if (id == null) { finish(); return; }
        String title = getIntent().getStringExtra(EXTRA_TITLE);
        String time = getIntent().getStringExtra(EXTRA_TIME);
        String message = title == null || title.trim().isEmpty() ? "Untitled event" : title;
        if (time != null && !time.trim().isEmpty()) message += "\n" + time;
        new AlertDialog.Builder(this)
                .setTitle("Mark event as done?")
                .setMessage(message)
                .setPositiveButton("Done", (dialog, which) -> {
                    Intent hide = new Intent(this, AgendaActionReceiver.class);
                    hide.setAction(AgendaActionReceiver.ACTION_HIDE_EVENT);
                    hide.putExtra("event_id", id);
                    sendBroadcast(hide);
                    finish();
                })
                .setNegativeButton("Keep Pending", (dialog, which) -> finish())
                .setOnCancelListener(dialog -> finish())
                .show();
    }
}
