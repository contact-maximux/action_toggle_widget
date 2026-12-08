package com.notepad.actiontoggle;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class AgendaRefreshReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        if (intent != null && Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            ToggleWidgetProvider.scheduleRefresh(context);
        } else {
            ToggleWidgetProvider.updateAll(context);
        }
    }
}
