package io.github.jason840709.quickpic;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.BatteryManager;

/** Receives Android broadcasts for the player lifecycle. */
class at extends BroadcastReceiver {
    private final PlayerActivity activity;

    at(PlayerActivity activity) {
        this.activity = activity;
    }

    @Override public void onReceive(Context context, Intent status) {
        int scale = status.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (scale <= 0) return;
        int percent = status.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100 / scale;
        boolean charging = status.getIntExtra(BatteryManager.EXTRA_STATUS, 0)
                == BatteryManager.BATTERY_STATUS_CHARGING;
        activity.batteryShape.a(percent, charging);
        if (activity.batteryItem != null) {
            activity.batteryItem.setTitle(percent + "%");
            activity.batteryItem.setVisible(true);
        }
    }
}
