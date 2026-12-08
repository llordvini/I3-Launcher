package ohi.andre.consolelauncher.tuils;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import androidx.core.app.RemoteInput;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import android.text.SpannableStringBuilder;
import android.text.Spanned;

import ohi.andre.consolelauncher.BuildConfig;
import ohi.andre.consolelauncher.MainManager;
import ohi.andre.consolelauncher.managers.TerminalManager;
import ohi.andre.consolelauncher.tuils.interfaces.Inputable;
import ohi.andre.consolelauncher.tuils.interfaces.Outputable;

/**
 * Created by francescoandreuzzi on 18/08/2017.
 */

public class PrivateIOReceiver extends BroadcastReceiver {

//    this class handles incoming intent to
//    process input
//    show custom output

    public static final String ACTION_OUTPUT = BuildConfig.APPLICATION_ID + ".action_output";
    public static final String ACTION_INPUT = BuildConfig.APPLICATION_ID + ".action_input";

    public static final String TEXT = BuildConfig.APPLICATION_ID + ".text";
    public static final String TYPE = BuildConfig.APPLICATION_ID + ".type";
    public static final String COLOR = BuildConfig.APPLICATION_ID + ".color";
    public static final String ACTION = BuildConfig.APPLICATION_ID + ".action";
    public static final String LONG_ACTION = BuildConfig.APPLICATION_ID + ".longaction";
    public static final String BUNDLE = BuildConfig.APPLICATION_ID + ".bundle";
    public static final String ID = BuildConfig.APPLICATION_ID + ".id";
    public static final String CURRENT_ID = BuildConfig.APPLICATION_ID + ".current_id";
    public static final String INFO_AREA = BuildConfig.APPLICATION_ID + ".info_area";

    Outputable outputable;
    Inputable inputable;

    public static int currentId = 0;

    public PrivateIOReceiver(Outputable outputable, Inputable inputable) {
        this.outputable = outputable;
        this.inputable = inputable;
    }

    @Override
    public void onReceive(Context context, Intent intent) {
//        to avoid double onReceive calls
        int cId = intent.getIntExtra(CURRENT_ID, -1);
        if(cId != -1 && cId != currentId) return;
        currentId++;

        Bundle remoteInput = RemoteInput.getResultsFromIntent(intent);
        if(remoteInput == null || remoteInput.size() == 0) {
            CharSequence text = intent.getCharSequenceExtra(TEXT);
            if(text == null) text = intent.getStringExtra(TEXT);
            if(text == null) return;

            if(intent.getAction().equals(ACTION_OUTPUT)) {
                boolean infoArea = intent.getBooleanExtra(INFO_AREA, false);
                int color = intent.getIntExtra(COLOR, Integer.MAX_VALUE);

                Object singleClickExtraObject, longClickExtraObject;

                singleClickExtraObject = intent.getStringExtra(ACTION);
                longClickExtraObject = intent.getStringExtra(LONG_ACTION);

                if(singleClickExtraObject == null) singleClickExtraObject = intent.getParcelableExtra(ACTION);
                if(longClickExtraObject == null) longClickExtraObject = intent.getParcelableExtra(LONG_ACTION);

                if(singleClickExtraObject != null || longClickExtraObject != null) {
                    text = new SpannableStringBuilder(text);
                    ((SpannableStringBuilder) text).setSpan(new LongClickableSpan(singleClickExtraObject, longClickExtraObject), 0, text.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                }

                if(color != Integer.MAX_VALUE) outputable.onOutput(color, text);
                else {
                    int type = intent.getIntExtra(TYPE, -1);
                    if(type != -1) outputable.onOutput(text, type);
                    else outputable.onOutput(text, TerminalManager.CATEGORY_OUTPUT);
                }
            }
            else if(intent.getAction().equals(ACTION_INPUT)) {
                inputable.in(text.toString());
            }
        } else {
            String cmd = remoteInput.getString(TEXT);
            Intent i = new Intent(MainManager.ACTION_EXEC);
            i.putExtra(MainManager.CMD_COUNT, MainManager.commandCount);
            i.putExtra(MainManager.CMD, cmd);
            LocalBroadcastManager.getInstance(context.getApplicationContext()).sendBroadcast(i);
        }
    }
}
