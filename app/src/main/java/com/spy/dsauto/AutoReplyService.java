package com.spy.dsauto;

import android.app.Notification;
import android.app.RemoteInput;
import android.content.Intent;
import android.os.Bundle;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;
import android.util.Log;

import java.util.LinkedHashMap;
import java.util.Map;

/** 通知监听：负责「读到」多闪来的消息，优先用通知内联回复发 */
public class AutoReplyService extends NotificationListenerService {

    static final String TAG = "DS_AUTO";
    static final String TARGET = "my.maya.android";

    // ★ 运行期可调（MainActivity 改）
    static volatile boolean ENABLED = false;
    static volatile String  REPLY   = "111";
    static volatile String  MY_NAME = "我";

    // 去重：多闪同一条通知会推两遍
    static final Map<String, Long> SEEN = new LinkedHashMap<String, Long>() {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Long> e) {
            return size() > 64;
        }
    };

    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        if (!TARGET.equals(sbn.getPackageName())) return;

        Notification n = sbn.getNotification();
        Bundle ex = n.extras;
        if (ex == null) return;

        String title = str(ex.getCharSequence(Notification.EXTRA_TITLE));
        String text  = str(ex.getCharSequence(Notification.EXTRA_TEXT));
        String big   = str(ex.getCharSequence(Notification.EXTRA_BIG_TEXT));
        if (big.length() > text.length()) text = big;

        // ── 去重（5 秒内同键丢弃）──
        String key = title + "|" + text + "|" + sbn.getId();
        Long last = SEEN.get(key);
        long now = System.currentTimeMillis();
        if (last != null && now - last < 5000) return;
        SEEN.put(key, now);

        Log.i(TAG, "┌── 多闪通知 ──");
        Log.i(TAG, "│ from = " + title);
        Log.i(TAG, "│ text = " + text);
        Log.i(TAG, "└──────────────");
        Bus.log("收到  " + title + ": " + text);

        // ── 过滤自己发的 / 复读 ──
        if (text.isEmpty()) {
            Bus.log("通知无正文，转无障碍兜底");
            ReplyAccessibility.arm(title);
            return;
        }
        if (text.startsWith(MY_NAME) || text.equals(REPLY)) {
            Bus.log("是自己发的，跳过");
            return;
        }
        if (!ENABLED) {
            Bus.log("开关关着，只监听不回");
            return;
        }

        // ── ① 通知内联回复（不开界面，最稳）──
        RemoteInput ri = findRemoteInput(n);
        if (ri != null && n.actions != null) {
            for (Notification.Action a : n.actions) {
                if (a.getRemoteInputs() == null || a.actionIntent == null) continue;
                try {
                    long d = 3000 + (long) (Math.random() * 5000);
                    Thread.sleep(d);
                    Intent data = new Intent();
                    Bundle out = new Bundle();
                    out.putCharSequence(ri.getResultKey(), REPLY);
                    RemoteInput.addResultsToIntent(a.getRemoteInputs(), data, out);
                    a.actionIntent.send(this, 0, data);
                    Log.i(TAG, "✉ 内联回复已发 (" + d + "ms) -> " + title);
                    Bus.log("已回(内联) " + REPLY + " -> " + title);
                    return;
                } catch (Exception e) {
                    Log.e(TAG, "内联炸了: " + e);
                }
            }
        }

        // ── ② 没 RemoteInput → 无障碍去点 ──
        Bus.log("无 RemoteInput，转无障碍");
        ReplyAccessibility.arm(title);
    }

    static RemoteInput findRemoteInput(Notification n) {
        if (n.actions == null) return null;
        for (Notification.Action a : n.actions) {
            if (a.getRemoteInputs() == null) continue;
            for (RemoteInput r : a.getRemoteInputs()) {
                if (r.getAllowFreeFormInput()) return r;
            }
        }
        return null;
    }

    static String str(CharSequence c) {
        return c == null ? "" : c.toString().trim();
    }
}
