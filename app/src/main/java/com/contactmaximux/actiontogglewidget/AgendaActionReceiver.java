package com.notepad.actiontoggle;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import java.util.LinkedHashSet;
import java.util.Set;

public class AgendaActionReceiver extends BroadcastReceiver {
    public static final String ACTION_HIDE_EVENT = "com.notepad.actiontoggle.HIDE_EVENT";
    @Override public void onReceive(Context context, Intent intent) {
        if (intent == null) return;
        if (ACTION_HIDE_EVENT.equals(intent.getAction())) {
            String id = intent.getStringExtra("event_id");
            if (id != null) {
                android.content.SharedPreferences prefs = context.getSharedPreferences(ToggleWidgetProvider.PREFS, Context.MODE_PRIVATE);
                Set<String> ids = new LinkedHashSet<>();
                String saved = prefs.getString(ToggleWidgetProvider.HIDDEN_EVENTS, "");
                if (saved != null && !saved.isEmpty()) for (String item : saved.split(",")) if (!item.isEmpty()) ids.add(item);
                ids.add(id);
                prefs.edit().putString(ToggleWidgetProvider.HIDDEN_EVENTS, android.text.TextUtils.join(",", ids)).apply();
                ToggleWidgetProvider.updateAll(context);
            }
        }
    }
}
