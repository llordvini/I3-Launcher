package ohi.andre.consolelauncher.tuils;

import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Vibrator;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.text.TextPaint;
import android.text.style.ClickableSpan;
import android.view.View;

import ohi.andre.consolelauncher.MainManager;
import ohi.andre.consolelauncher.managers.notifications.NotificationService;

/**
 * Created by francescoandreuzzi on 22/10/2017.
 */

public class LongClickableSpan extends ClickableSpan {

    public static int longPressVibrateDuration = -1;

    private Object clickO, longClickO;
    private String longIntentKey;

    public LongClickableSpan(Object clickAction, Object longClickAction) {
        this.clickO = clickAction;
        this.longClickO = longClickAction;
        this.longIntentKey = null;
    }

    public LongClickableSpan(Object clickAction) {
        this.clickO = clickAction;
        this.longClickO = null;
        this.longIntentKey = null;
    }

    public LongClickableSpan(Object clickAction, Object longClickAction, String longIntentKey) {
        this.clickO = clickAction;
        this.longClickO = longClickAction;
        this.longIntentKey = longIntentKey;
    }

    public LongClickableSpan(Object clickAction, String longIntentKey) {
        this.clickO = clickAction;
        this.longClickO = null;
        this.longIntentKey = longIntentKey;
    }

    public LongClickableSpan(String longIntentKey) {
        this.clickO = null;
        this.longClickO = null;
        this.longIntentKey = longIntentKey;
    }

    public void updateDrawState(TextPaint ds) {}

    public boolean isNotification() {
        return longClickO instanceof NotificationService.Notification;
    }

    @Override
    public void onClick(View widget) {
        execute(widget, clickO);
    }

    public void onLongClick(View widget) {
        if(execute(widget, longClickO, longIntentKey) && longPressVibrateDuration > 0) ((Vibrator) widget.getContext().getApplicationContext().getSystemService(Context.VIBRATOR_SERVICE)).vibrate(longPressVibrateDuration);
    }

    private static boolean execute(View v, Object o) {
        return execute(v, o, null);
    }

    private static boolean execute(final View v, Object o, String intentKey) {
        if(o == null) return false;

        if(o instanceof String) {
            Intent intent = new Intent(intentKey != null ? intentKey : MainManager.ACTION_EXEC);
            intent.putExtra(PrivateIOReceiver.TEXT, (String) o);

            if(intentKey == null || intentKey.equals(MainManager.ACTION_EXEC)) {
                intent.putExtra(MainManager.NEED_WRITE_INPUT, false);
                intent.putExtra(MainManager.CMD_COUNT, MainManager.commandCount);
            }

            LocalBroadcastManager.getInstance(v.getContext().getApplicationContext()).sendBroadcast(intent);
        } else if(o instanceof PendingIntent) {
            PendingIntent pi = (PendingIntent) o;

            try {
                if (android.os.Build.VERSION.SDK_INT >= 34) {
                    // Android 14+: the sender must explicitly allow the other app to open its screen
                    android.app.ActivityOptions options = android.app.ActivityOptions.makeBasic();
                    options.setPendingIntentBackgroundActivityStartMode(android.app.ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED);
                    pi.send(v.getContext(), 0, null, null, null, null, options.toBundle());
                } else {
                    pi.send();
                }
            } catch (PendingIntent.CanceledException e) {
                Tuils.log(e);
            }
        } else if(o instanceof Uri) {
            Intent i = new Intent(Intent.ACTION_VIEW, (Uri) o);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

            try {
                v.getContext().startActivity(i);
            } catch (Exception e) {
                Tuils.sendOutput(v.getContext(), e.toString());
            }
        }

        return true;
    }
}

