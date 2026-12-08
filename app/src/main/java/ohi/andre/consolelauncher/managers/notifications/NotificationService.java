package ohi.andre.consolelauncher.managers.notifications;

/**
 * Created by francescoandreuzzi on 27/04/2017.
 */

import ohi.andre.consolelauncher.tuils.Palette;
import android.annotation.TargetApi;
import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import ohi.andre.consolelauncher.tuils.ErrorLog;
import ohi.andre.consolelauncher.tuils.LongClickableSpan;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.SystemClock;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import ohi.andre.consolelauncher.UIManager;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Parcel;
import android.os.Parcelable;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import androidx.core.app.NotificationCompat;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import ohi.andre.consolelauncher.managers.TerminalManager;
import ohi.andre.consolelauncher.managers.TimeManager;
import ohi.andre.consolelauncher.managers.xml.XMLPrefsManager;
import ohi.andre.consolelauncher.managers.xml.options.Notifications;
import ohi.andre.consolelauncher.tuils.StoppableThread;
import ohi.andre.consolelauncher.tuils.Tuils;

@TargetApi(Build.VERSION_CODES.JELLY_BEAN_MR2)
public class NotificationService extends NotificationListenerService {

    public static final String DESTROY = "destroy";
    public static final String SHOW_ACTIVE = "show_active";

    // last text shown for each media app, to avoid repeating the same track
    private final ConcurrentHashMap<String, String> lastMedia = new ConcurrentHashMap<>();

    private final int UPDATE_TIME = 2000;
    private String LINES_LABEL = "Lines";
    private String ANDROID_LABEL_PREFIX = "android.";
    private String NULL_LABEL = "null";

    HashMap<String, List<Notification>> pastNotifications;

    String format;
    int color;
    boolean enabled, click, longClick, active;

    java.util.concurrent.BlockingQueue<StatusBarNotification> queue;

    final String PKG = "%pkg", APP = "%app", NEWLINE = "%n";
    final Pattern timePattern = Pattern.compile("^%t[0-9]*$");

    PackageManager manager;
    NotificationManager notificationManager;

    private final Pattern formatPattern = Pattern.compile("%(?:\\[(\\d+)\\])?(?:\\[([^]]+)\\])?(?:(?:\\{)([a-zA-Z\\.\\:\\s]+)(?:\\})|([a-zA-Z\\.\\:]+))");

    StoppableThread bgThread;

    @Override
    public void onCreate() {
        super.onCreate();

        init();
    }

    private void init() {
        try {
            XMLPrefsManager.loadCommons(this);
            notificationManager = NotificationManager.create(this);
        } catch (Exception e) {
            Tuils.log(e);
            return;
        }

        bgThread = new StoppableThread() {
            @Override
            public void run() {
                super.run();

                if(!enabled) return;

                while(true) {
                    if(isInterrupted()) return;

                    StatusBarNotification sbn;
                    try {
                        // sleeps until a notification arrives: no periodic wake-ups
                        java.util.concurrent.BlockingQueue<StatusBarNotification> q = queue;
                        if(q == null) return;

                        sbn = q.take();
                    } catch (InterruptedException e) {
                        return;
                    }

                    try {
                        if (sbn != null) {

                            android.app.Notification notification = sbn.getNotification();
                            if (notification == null) {
                                continue;
                            }

                            String pack = sbn.getPackageName();

                            String appName;
                            try {
                                appName = manager.getApplicationInfo(pack, 0).loadLabel(manager).toString();
                            } catch (PackageManager.NameNotFoundException e) {
                                appName = "null";
                            }

                            boolean media = isMedia(notification);

                            NotificationManager.NotificatedApp nApp = notificationManager.getAppState(pack);
                            if ((nApp != null && !nApp.enabled)) {
                                continue;
                            }

                            if (nApp == null && !notificationManager.default_app_state) {
                                continue;
                            }

                            String f;
                            if(nApp != null && nApp.format != null) f = nApp.format;
                            else f = format;

                            int textColor;
                            if(nApp != null && nApp.color != null) textColor = Palette.parse(nApp.color);
                            else textColor = color;

                            CharSequence s = Tuils.span(f, textColor);

                            Bundle bundle = NotificationCompat.getExtras(notification);

                            if(bundle != null) {
                                Matcher m = formatPattern.matcher(s);
                                String match;
                                while(m.find()) {
                                    match = m.group(0);
                                    if (!match.startsWith(PKG) && !match.startsWith(APP) && !match.startsWith(NEWLINE) && !timePattern.matcher(match).matches()) {
                                        String length = m.group(1);
                                        String color = m.group(2);
                                        String value = m.group(3);

                                        if(value == null || value.length() == 0) value = m.group(4);

                                        if(value != null) value = value.trim();
                                        else continue;

                                        if(value.length() == 0) continue;

                                        if(value.equals("ttl")) value = "title";
                                        else if(value.equals("txt")) value = "text";

                                        String[] temp = value.split(":"), split;
//                                    this is an other way to do what I did in NotesManager for footer/header
                                        if(value.endsWith(":")) {
                                            split = new String[temp.length + 1];
                                            System.arraycopy(temp, 0, split, 0, temp.length);
                                            split[split.length - 1] = Tuils.EMPTYSTRING;
                                        } else split = temp;

//                                    because the last one is the default text, but only if there is more than one label
                                        int stopAt = split.length;
                                        if(stopAt > 1) stopAt--;

                                        CharSequence text = null;
                                        for(int j = 0; j < stopAt; j++) {
                                            if(split[j].contains(LINES_LABEL)) {
                                                CharSequence[] array = bundle.getCharSequenceArray(ANDROID_LABEL_PREFIX + split[j]);
                                                if(array != null) {
                                                    for(CharSequence c : array) {
                                                        if(text == null) text = c;
                                                        else text = TextUtils.concat(text, Tuils.NEWLINE, c);
                                                    }
                                                }
                                            } else {
                                                text = bundle.getCharSequence(ANDROID_LABEL_PREFIX + split[j]);
                                            }

                                            if(text != null && text.length() > 0) break;
                                        }

                                        if(text == null || text.length() == 0) {
                                            text = split.length == 1 ? NULL_LABEL : split[split.length - 1];
                                        }

                                        String stringed = text.toString().trim();

                                        try {
                                            int l = Integer.parseInt(length);
                                            stringed = stringed.substring(0,l);
                                        } catch (Exception e) {}

                                        try {
                                            text = Tuils.span(stringed, Palette.parse(color));
                                        } catch (Exception e) {
                                            text = stringed;
                                        }

                                        s = TextUtils.replace(s, new String[] {m.group(0)}, new CharSequence[] {text});
                                    }
                                }
                            }

                            String text = s.toString();

                            if(notificationManager.match(text)) continue;

                            if(media) {
                                String lastText = lastMedia.get(pack);
                                if(text.equals(lastText)) continue;
                                lastMedia.put(pack, text);
                            }

                            int found = isInPastNotifications(pack, text);

                            if(found == 2) continue;

//                        else
                            Notification n = new Notification(System.currentTimeMillis(), text, pack, notification.contentIntent);

                            if(found == 1) {
                                List<Notification> ns = new ArrayList<>();
                                ns.add(n);
                                pastNotifications.put(pack, ns);
                            } else if(found == 0) {
                                pastNotifications.get(pack).add(n);
                            }

                            s = TextUtils.replace(s, new String[]{PKG, APP, NEWLINE}, new CharSequence[]{pack, appName, Tuils.NEWLINE});
                            String st = s.toString();
                            while (st.contains(NEWLINE)) {
                                s = TextUtils.replace(s,
                                        new String[]{NEWLINE},
                                        new CharSequence[]{Tuils.NEWLINE});
                                st = s.toString();
                            }

                            try {
                                s = TimeManager.instance.replace(s);
                            } catch (Exception e) {
                                Tuils.log(e);
                            }

                            Tuils.sendOutput(NotificationService.this.getApplicationContext(), s, TerminalManager.CATEGORY_NO_COLOR, click ? notification.contentIntent : null, longClick ? n : null);

                        }
                        } catch (Exception e) {
                            Tuils.log(e);
                        }
                }
            }
        };

        manager = getPackageManager();
        enabled = true; // notifications are always shown in this build

        pastNotifications = new HashMap<>();

        format = XMLPrefsManager.get(Notifications.notification_format);
        if(format != null) format = format.replace(PKG, APP);
        color = XMLPrefsManager.getColor(Notifications.default_notification_color);

        click = true; // always on in this build
        longClick = true;


        queue = new ArrayBlockingQueue<>(50);
        bgThread.start();

        active = true;
        live = this;

        startMediaTracking();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if(intent != null) {
            boolean destroy = intent.getBooleanExtra(DESTROY, false);
            if(destroy) dispose();
        }

        if(!active) init();
        if(intent != null && intent.getBooleanExtra(SHOW_ACTIVE, false)) showActiveNotifications();

        return START_STICKY;
    }

    private void dispose() {
        stopMediaTracking();

        if(notificationManager != null) {
            notificationManager.dispose();
            notificationManager = null;
        }

        if(bgThread != null) {
            bgThread.interrupt();
            bgThread = null;
        }

        if(pastNotifications != null) {
            pastNotifications.clear();
            pastNotifications = null;
        }

        if(queue != null) {
            queue.clear();
            queue = null;
        }

        active = false;
        if(live == this) live = null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();

//        ondestroy won't ever be called
    }

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if(!enabled || queue == null) return;

        trackProgress(sbn);

        if(shouldShow(sbn)) {
            markShown(sbn);
            queue.offer(sbn);
        }
    }

    @Override
    public void onListenerConnected() {
        super.onListenerConnected();
        startMediaTracking();
        showActiveNotifications();
    }

    private void showActiveNotifications() {
        if(!enabled || queue == null) return;

        // the launcher is showing up (or the listener just connected): show what is in the
        // status bar and was not displayed yet, and refresh the running downloads
        try {
            StatusBarNotification[] actives = getActiveNotifications();
            if(actives == null) return;

            java.util.Set<String> activeKeys = new java.util.HashSet<>();
            for(StatusBarNotification sbn : actives) activeKeys.add(sbn.getKey());
            progressLines.keySet().retainAll(activeKeys);

            for(StatusBarNotification sbn : actives) {
                trackProgress(sbn);

                if(shouldShow(sbn) && !shownKeys.contains(keyOf(sbn))) {
                    markShown(sbn);
                    queue.offer(sbn);
                }
            }

            // the screen may not exist yet: send the downloads again a bit later
            new android.os.Handler(android.os.Looper.getMainLooper()).postDelayed(() -> publishProgress(), 1500);
        } catch (Exception e) {
            Tuils.log(e);
        }
    }

    // notifications already displayed (so they are not listed twice when the screen is re-created)
    private static final java.util.Set<String> shownKeys = java.util.Collections.synchronizedSet(new java.util.HashSet<String>());

    private static String keyOf(StatusBarNotification sbn) {
        return sbn.getKey() + "|" + sbn.getPostTime();
    }

    private static void markShown(StatusBarNotification sbn) {
        if(shownKeys.size() > 500) shownKeys.clear();
        shownKeys.add(keyOf(sbn));
    }

    // ---- running downloads (notifications with a progress bar), shown on a fixed line of the home ----
    private static class ProgressEntry {
        final String text;
        final PendingIntent intent;

        ProgressEntry(String text, PendingIntent intent) {
            this.text = text;
            this.intent = intent;
        }
    }

    // app labels never change while we run: avoids a PackageManager call on every update
    private final java.util.concurrent.ConcurrentHashMap<String, String> labelCache = new java.util.concurrent.ConcurrentHashMap<>();

    private String appLabel(String pkg) {
        String label = labelCache.get(pkg);
        if(label != null) return label;

        try {
            label = String.valueOf(getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(pkg, 0)));
        } catch (Exception e) {
            label = pkg;
        }

        labelCache.put(pkg, label);
        return label;
    }

    private static volatile NotificationService live;

    // the launcher just became visible: the bars are rebuilt once from the current state
    public static void onLauncherVisible() {
        final NotificationService s = live;
        if(s == null) return;

        s.mediaHandler.post(new Runnable() {
            @Override
            public void run() {
                s.syncVisible();
            }
        });
    }

    private void syncVisible() {
        try {
            StatusBarNotification[] actives = getActiveNotifications();
            if(actives != null) {
                java.util.Set<String> activeKeys = new java.util.HashSet<>();
                for(StatusBarNotification sbn : actives) activeKeys.add(sbn.getKey());
                progressLines.keySet().retainAll(activeKeys);

                for(StatusBarNotification sbn : actives) trackProgress(sbn);
            }

            updateMedia();
            publishProgress();
        } catch (Exception e) {
            // listener not connected yet: it will publish when it connects
            Tuils.log(e);
        }
    }

    private final java.util.LinkedHashMap<String, ProgressEntry> progressLines = new java.util.LinkedHashMap<>();

    private void trackProgress(StatusBarNotification sbn) {
        try {
            if(sbn == null) return;
            if(!UIManager.launcherVisible) return;

            android.app.Notification n = sbn.getNotification();
            if(n == null || getPackageName().equals(sbn.getPackageName())) return;

            Bundle b = NotificationCompat.getExtras(n);
            if(b == null) return;

            String key = sbn.getKey();

            int max = b.getInt(android.app.Notification.EXTRA_PROGRESS_MAX, 0);
            int progress = b.getInt(android.app.Notification.EXTRA_PROGRESS, 0);
            boolean indeterminate = b.getBoolean(android.app.Notification.EXTRA_PROGRESS_INDETERMINATE, false);

            if(max <= 0 && !indeterminate) {
                // no progress bar (anymore): not a running task
                if(progressLines.remove(key) != null) publishProgress();
                return;
            }

            String appName = appLabel(sbn.getPackageName());

            StringBuilder line = new StringBuilder("\u2193 ").append(appName);

            CharSequence title = b.getCharSequence(android.app.Notification.EXTRA_TITLE);
            if(title != null && title.length() > 0) {
                String t = title.toString();
                if(t.length() > 30) t = t.substring(0, 29) + "\u2026";
                line.append(" \u00b7 ").append(t);
            }

            line.append('\n');

            if(max <= 0) {
                line.append("...");
            } else {
                int percent = (int) Math.max(0, Math.min(100, progress * 100L / max));
                int cells = 20;
                int filled = percent * cells / 100;

                line.append('[');
                for(int i = 0; i < cells; i++) line.append(i < filled ? '\u2588' : '\u00a0');
                line.append("] ").append(percent).append('%');
            }

            progressLines.put(key, new ProgressEntry(line.toString(), n.contentIntent != null ? n.contentIntent : launchIntentFor(sbn.getPackageName())));
            publishProgress();
        } catch (Exception e) {
            Tuils.log(e);
        }
    }

    private void publishProgress() {
        if(!UIManager.launcherVisible) return;

        try {
            android.text.SpannableStringBuilder all = new android.text.SpannableStringBuilder();

            if(mediaText.length() > 0) appendEntry(all, mediaText, mediaIntent);

            int count = 0;
            for(ProgressEntry e : progressLines.values()) {
                if(count++ >= 4) break;
                appendEntry(all, e.text, e.intent);
            }

            Intent i = new Intent(UIManager.ACTION_PROGRESS);
            i.putExtra(UIManager.PROGRESS_TEXT, (CharSequence) all);
            LocalBroadcastManager.getInstance(getApplicationContext()).sendBroadcast(i);
        } catch (Exception e) {
            Tuils.log(e);
        }
    }

    // each entry is clickable: touching it opens the app it belongs to
    private static void appendEntry(android.text.SpannableStringBuilder all, String text, PendingIntent intent) {
        if(all.length() > 0) all.append('\n');

        int start = all.length();
        all.append(text);

        if(intent != null) {
            all.setSpan(new LongClickableSpan(intent), start, all.length(), android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    // opens the app, for when the notification or the media session gives no screen to open
    private PendingIntent launchIntentFor(String pkg) {
        try {
            Intent launch = getPackageManager().getLaunchIntentForPackage(pkg);
            if(launch == null) return null;

            return PendingIntent.getActivity(this, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        } catch (Exception e) {
            return null;
        }
    }

    // ---- media playback (music or video, any app): a progress bar on the fixed line of the home ----
    private MediaSessionManager mediaSessionManager;
    private ComponentName listenerComponent;
    private final List<MediaController> mediaControllers = new ArrayList<>();
    private String mediaText = "";
    private PendingIntent mediaIntent = null;
    private String mediaPackage = "";
    private boolean mediaTracking = false;
    private final Handler mediaHandler = new Handler(android.os.Looper.getMainLooper());

    private final Runnable mediaTick = new Runnable() {
        @Override
        public void run() {
            updateMedia();
        }
    };

    private final MediaController.Callback mediaCallback = new MediaController.Callback() {
        @Override
        public void onPlaybackStateChanged(PlaybackState state) {
            updateMedia();
        }

        @Override
        public void onMetadataChanged(MediaMetadata metadata) {
            updateMedia();
        }

        @Override
        public void onSessionDestroyed() {
            refreshMediaSessions();
        }
    };

    private final MediaSessionManager.OnActiveSessionsChangedListener sessionsListener = new MediaSessionManager.OnActiveSessionsChangedListener() {
        @Override
        public void onActiveSessionsChanged(List<MediaController> controllers) {
            refreshMediaSessions(controllers);
        }
    };

    private void startMediaTracking() {
        if(mediaTracking) return;

        try {
            mediaSessionManager = (MediaSessionManager) getSystemService(android.content.Context.MEDIA_SESSION_SERVICE);
            listenerComponent = new ComponentName(this, NotificationService.class);

            mediaSessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent);
            mediaTracking = true;

            refreshMediaSessions(mediaSessionManager.getActiveSessions(listenerComponent));
        } catch (Exception e) {
            // SecurityException if the notification access is not granted (yet): it is retried on connection
            Tuils.log(e);
        }
    }

    private void stopMediaTracking() {
        try {
            mediaHandler.removeCallbacksAndMessages(null);

            for(MediaController c : mediaControllers) {
                try {
                    c.unregisterCallback(mediaCallback);
                } catch (Exception e) {}
            }
            mediaControllers.clear();

            if(mediaSessionManager != null && mediaTracking) mediaSessionManager.removeOnActiveSessionsChangedListener(sessionsListener);
        } catch (Exception e) {
            Tuils.log(e);
        }

        mediaTracking = false;

        if(mediaText.length() > 0) {
            mediaText = "";
            publishProgress();
        }
    }

    private void refreshMediaSessions() {
        try {
            if(mediaSessionManager != null && listenerComponent != null) {
                refreshMediaSessions(mediaSessionManager.getActiveSessions(listenerComponent));
            }
        } catch (Exception e) {
            Tuils.log(e);
        }
    }

    private void refreshMediaSessions(List<MediaController> controllers) {
        for(MediaController c : mediaControllers) {
            try {
                c.unregisterCallback(mediaCallback);
            } catch (Exception e) {}
        }
        mediaControllers.clear();

        if(controllers != null) {
            for(MediaController c : controllers) {
                try {
                    c.registerCallback(mediaCallback);
                    mediaControllers.add(c);
                } catch (Exception e) {
                ErrorLog.report("media session", e);
            }
            }
        }

        updateMedia();
    }

    // picks the session that is playing (or, otherwise, a paused one) and builds its text
    private void updateMedia() {
        mediaHandler.removeCallbacks(mediaTick);

        // nothing to draw while the launcher is hidden: no per-second work (resumed by onLauncherVisible)
        if(!UIManager.launcherVisible) return;

        String text = "";
        boolean playing = false;
        MediaController chosen = null;

        try {
            for(MediaController c : mediaControllers) {
                PlaybackState state = c.getPlaybackState();
                if(state == null) continue;

                int st = state.getState();
                if(st == PlaybackState.STATE_PLAYING) {
                    chosen = c;
                    playing = true;
                    break;
                }

                if(chosen == null && st == PlaybackState.STATE_PAUSED) chosen = c;
            }

            if(chosen != null) text = buildMediaText(chosen, playing);
        } catch (Exception e) {
            Tuils.log(e);
        }

        if(!text.equals(mediaText)) {
            mediaText = text;

            if(chosen == null) {
                mediaIntent = null;
                mediaPackage = "";
            } else if(mediaIntent == null || !chosen.getPackageName().equals(mediaPackage)) {
                mediaPackage = chosen.getPackageName();

                try {
                    mediaIntent = chosen.getSessionActivity();
                } catch (Exception e) {
                    mediaIntent = null;
                }

                if(mediaIntent == null) mediaIntent = launchIntentFor(mediaPackage);
            }

            publishProgress();
        }

        // the bar only needs to move while something is playing
        if(playing) mediaHandler.postDelayed(mediaTick, 1000);
    }

    private String buildMediaText(MediaController c, boolean playing) {
        MediaMetadata md = c.getMetadata();
        String title = md != null ? md.getString(MediaMetadata.METADATA_KEY_TITLE) : null;
        String artist = md != null ? md.getString(MediaMetadata.METADATA_KEY_ARTIST) : null;
        long duration = md != null ? md.getLong(MediaMetadata.METADATA_KEY_DURATION) : 0;

        PlaybackState state = c.getPlaybackState();
        long position = state.getPosition();
        boolean knownPosition = position >= 0;

        if(playing && knownPosition) {
            long elapsed = SystemClock.elapsedRealtime() - state.getLastPositionUpdateTime();
            position += (long) (elapsed * state.getPlaybackSpeed());
        }
        if(duration > 0 && position > duration) position = duration;

        String appName = appLabel(c.getPackageName());

        StringBuilder line = new StringBuilder("\u266A ").append(appName);

        String info = title != null ? title : "";
        if(artist != null && artist.length() > 0) info = info.length() > 0 ? info + " - " + artist : artist;
        if(info.length() > 0) {
            if(info.length() > 40) info = info.substring(0, 39) + "\u2026";
            line.append(" \u00b7 ").append(info);
        }

        if(knownPosition) {
            line.append('\n');

            if(duration > 0) {
                int cells = 20;
                int filled = (int) Math.max(0, Math.min(cells, position * cells / duration));

                line.append('[');
                for(int i = 0; i < cells; i++) line.append(i < filled ? '\u2588' : '\u00a0');
                line.append("] ").append(formatTime(position)).append('/').append(formatTime(duration));
            } else {
                line.append(formatTime(position));
            }

            if(!playing) line.append(" (paused)");
        } else if(!playing) {
            line.append(" (paused)");
        }

        return line.toString();
    }

    private static String formatTime(long ms) {
        long total = Math.max(0, ms / 1000);
        long h = total / 3600;
        long m = (total % 3600) / 60;
        long sec = total % 60;

        if(h > 0) return String.format(java.util.Locale.US, "%d:%02d:%02d", h, m, sec);
        return String.format(java.util.Locale.US, "%d:%02d", m, sec);
    }

    // basic filter: skips our own notifications, group summaries (duplicates)
    // and ongoing system notifications, but always keeps media notifications
    private boolean shouldShow(StatusBarNotification sbn) {
        if(sbn == null) return false;

        android.app.Notification n = sbn.getNotification();
        if(n == null) return false;

        if(getPackageName().equals(sbn.getPackageName())) return false;
        if((n.flags & android.app.Notification.FLAG_GROUP_SUMMARY) != 0) return false;
        if((n.flags & android.app.Notification.FLAG_ONGOING_EVENT) != 0 && !isMedia(n)) return false;

        // downloads e similares: a barra de progresso da home ja mostra o andamento, e cada atualizacao
        // seria uma linha nova. O aviso final (sem barra de progresso) continua aparecendo.
        try {
            Bundle b = NotificationCompat.getExtras(n);
            if(b != null && !isMedia(n)) {
                int max = b.getInt(android.app.Notification.EXTRA_PROGRESS_MAX, 0);
                int progress = b.getInt(android.app.Notification.EXTRA_PROGRESS, 0);
                boolean indeterminate = b.getBoolean(android.app.Notification.EXTRA_PROGRESS_INDETERMINATE, false);

                if(indeterminate || (max > 0 && progress < max)) return false;
            }
        } catch (Exception e) {
            // sem os extras: segue como notificacao comum
        }

        return true;
    }

    // media notifications (any app): transport category, media session or MediaStyle template
    private boolean isMedia(android.app.Notification n) {
        try {
            if(android.app.Notification.CATEGORY_TRANSPORT.equals(n.category)) return true;

            Bundle b = NotificationCompat.getExtras(n);
            if(b != null) {
                if(b.containsKey("android.mediaSession")) return true;

                String template = b.getString("android.template");
                if(template != null && template.contains("MediaStyle")) return true;
            }
        } catch (Exception e) {}

        return false;
    }

//    0 = not found
//    1 = the app wasnt found -> this is the first notification from this app
//    2 = found
    private int isInPastNotifications(String pkg, String text) {
        try {
            List<Notification> notifications = pastNotifications.get(pkg);
            if(notifications == null) return 1;

            // forget the old ones here, instead of using a periodic task
            long now = System.currentTimeMillis();
            Iterator<Notification> it = notifications.iterator();
            while (it.hasNext()) {
                if (now - it.next().time >= UPDATE_TIME) it.remove();
            }

            for(Notification n : notifications) if(n.text.equals(text)) return 2;
        } catch (ConcurrentModificationException e) {}
        return 0;
    }

    @Override
    public void onNotificationRemoved(StatusBarNotification sbn) {
        try {
            if(sbn != null && progressLines.remove(sbn.getKey()) != null) publishProgress();
        } catch (Exception e) {
            Tuils.log(e);
        }
    }

    public static class Notification implements Parcelable {
        public long time;
        public String text, pkg;
        public PendingIntent pendingIntent;

        public Notification(long time, String text, String pkg, PendingIntent pi) {
            this.time = time;
            this.text = text;
            this.pkg = pkg;
            this.pendingIntent = pi;
        }

        protected Notification(Parcel in) {
            time = in.readLong();
            text = in.readString();
            pkg = in.readString();
            pendingIntent = in.readParcelable(PendingIntent.class.getClassLoader());
        }

        public static final Creator<Notification> CREATOR = new Creator<Notification>() {
            @Override
            public Notification createFromParcel(Parcel in) {
                return new Notification(in);
            }

            @Override
            public Notification[] newArray(int size) {
                return new Notification[size];
            }
        };

        @Override
        public int describeContents() {
            return 0;
        }

        @Override
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeLong(time);
            dest.writeString(text);
            dest.writeString(pkg);
            dest.writeParcelable(pendingIntent, flags);
        }
    }
}