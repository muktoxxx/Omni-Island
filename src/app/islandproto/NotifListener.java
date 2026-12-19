package app.islandproto;

import android.app.Notification;
import android.app.NotificationManager;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.Icon;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class NotifListener extends NotificationListenerService {
    static NotifListener inst;
    static final java.util.HashMap<String,String> lastSig = new java.util.HashMap<>();
    void replayActive(){lastSig.clear();try{StatusBarNotification[] all=getActiveNotifications();IslandService.unreadCount=all==null?0:all.length;for(StatusBarNotification sbn:all)onNotificationPosted(sbn);}catch(Exception ignored){}}
    public void onListenerConnected() { inst=this;
        // Auto-start after reinstall/update (service does not restart on
        // its own): unless the user explicitly stopped the island.
        if(IslandService.inst==null&&getSharedPreferences("island",MODE_PRIVATE).getBoolean("island_enabled",true)){
            try{startForegroundService(new android.content.Intent(this,IslandService.class));}catch(Exception ignored){}
        }
        replayActive(); }
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (IslandService.inst == null) return;
        String pkg = sbn.getPackageName();
        // Never surface ourselves or system overlay/service notices
        // (e.g. Android's "Island Proto is displaying over other apps").
        if (getPackageName().equals(pkg) || "android".equals(pkg)
                || "com.android.systemui".equals(pkg)) return;
        Notification n = sbn.getNotification();
        Bundle e = n.extras;
        String channel = n.getChannelId() != null ? n.getChannelId() : "";
        String chronoTag = e.getString("android.ongoingActivityNoti.chronometerRemoteViewTag", "");
        // Samsung Clock timer/stopwatch: category is null and the stopwatch
        // is a foreground-service notification, so category/FGS filters alone
        // drop or genericise them. Detect via channel + chronometer tag.
        boolean clockChrono = channel.contains("timer") || channel.contains("stopwatch")
                || chronoTag.contains("timer") || chronoTag.contains("stopwatch")
                || e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false);
        if ((n.flags & Notification.FLAG_FOREGROUND_SERVICE) != 0
                && !Notification.CATEGORY_NAVIGATION.equals(n.category) && !Notification.CATEGORY_CALL.equals(n.category)
                && !clockChrono) return; // Maps nav + Clock chrono are FGS
        if (!clockChrono && (Notification.CATEGORY_SERVICE.equals(n.category)
                || Notification.CATEGORY_SYSTEM.equals(n.category)
                || Notification.CATEGORY_STATUS.equals(n.category))) return;
        if ((n.flags & Notification.FLAG_GROUP_SUMMARY) != 0) return;
        if (Notification.CATEGORY_TRANSPORT.equals(n.category)) return;
        CharSequence t = e.getCharSequence(Notification.EXTRA_TITLE);
        if (t == null) t = e.getCharSequence("android.ongoingActivityNoti.nowbarPrimaryInfo");
        if (t == null) return;
        if (t.toString().contains("displaying over other apps")) return;
        CharSequence text = e.getCharSequence(Notification.EXTRA_TEXT);
        if (text == null) text = e.getCharSequence(Notification.EXTRA_BIG_TEXT);
        // A7: Samsung Clock reposts every second with identical content. Skip before decoding the
        // large icon (a new bitmap every second) - showNotif would drop it as identical anyway.
        StringBuilder sig = new StringBuilder().append(t).append('|').append(text).append('|')
                .append(e.getInt(Notification.EXTRA_PROGRESS, -1)).append('/').append(e.getInt(Notification.EXTRA_PROGRESS_MAX, 0))
                .append('|').append(sbn.isOngoing()).append('|').append(n.category);
        if (n.actions != null) for (Notification.Action act : n.actions) sig.append('|').append(act.title);
        String sigS = sig.toString();
        if (sigS.equals(lastSig.get(sbn.getKey()))) return;
        lastSig.put(sbn.getKey(), sigS);
        Bitmap icon = null;
        try {
            Icon large = n.getLargeIcon();
            if (large != null) {
                Drawable d = large.loadDrawable(this);
                icon = IslandService.drawableBitmap(d, 128);
            }
        } catch (Exception ignored) {}
        int prog = e.getInt(Notification.EXTRA_PROGRESS, -1);
        int progMax = e.getInt(Notification.EXTRA_PROGRESS_MAX, 0);
        if (e.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)) { prog = -1; progMax = 0; }
        CharSequence sub = e.getCharSequence(Notification.EXTRA_SUB_TEXT);
        // Chronometer / Samsung ongoing-activity extras
        boolean showChrono = e.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false);
        boolean countDown = e.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false);
        String secondary = e.getString("android.ongoingActivityNoti.secondaryInfo", null);
        // Notification actions (Pause/Cancel, Lap/Stop...) for expanded card
        String[] actLabels = null; android.app.PendingIntent[] actIntents = null;
        if (n.actions != null && n.actions.length > 0) {
            actLabels = new String[n.actions.length];
            actIntents = new android.app.PendingIntent[n.actions.length];
            for (int i = 0; i < n.actions.length; i++) {
                actLabels[i] = n.actions[i].title != null ? n.actions[i].title.toString() : "";
                actIntents[i] = n.actions[i].actionIntent;
            }
        }
        String[] replyChoices = null; android.app.PendingIntent replyIntent = null; String replyKey = null;
        if (n.actions != null) for (Notification.Action act : n.actions) {
            if (act.getRemoteInputs() != null && act.getRemoteInputs().length > 0) {
                android.app.RemoteInput ri = act.getRemoteInputs()[0];
                replyKey = ri.getResultKey(); replyIntent = act.actionIntent;
                CharSequence[] ch = ri.getChoices();
                if (ch != null && ch.length > 0) { replyChoices = new String[ch.length];
                    for (int i = 0; i < ch.length; i++) replyChoices[i] = ch[i].toString(); }
                break;
            }
        }
        IslandService.inst.showNotif(sbn.getKey(), sbn.getPackageName(),
                t.toString(), text != null ? text.toString() : null,
                sbn.isOngoing(), n.contentIntent, icon, n.category,
                prog, progMax, sub != null ? sub.toString() : null,
                channel, chronoTag, n.when, sbn.getPostTime(),
                showChrono, countDown, secondary, actLabels, actIntents, replyChoices, replyIntent, replyKey,
                e.getCharSequence(Notification.EXTRA_BIG_TEXT)!=null?e.getCharSequence(Notification.EXTRA_BIG_TEXT).toString():(text!=null?text.toString():null),
                isSilent(sbn));
    }
    boolean isSilent(StatusBarNotification sbn){
        try{Ranking r=new Ranking();
            if(getCurrentRanking()!=null&&getCurrentRanking().getRanking(sbn.getKey(),r))
                return r.getImportance()<=NotificationManager.IMPORTANCE_LOW;
        }catch(Exception ignored){}
        return false;
    }
    public void onListenerDisconnected(){inst=null;}
    public void onNotificationRemoved(StatusBarNotification sbn) {
        lastSig.remove(sbn.getKey());
        if (IslandService.inst != null) IslandService.inst.removeNotif(sbn.getKey());
    }
}
