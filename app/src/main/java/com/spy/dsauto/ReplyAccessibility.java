package com.spy.dsauto;

import android.accessibilityservice.AccessibilityService;
import android.os.Bundle;
import android.util.Log;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;

/** 无障碍：通知内联回复不可用时，进聊天窗填字 + 点发送 */
public class ReplyAccessibility extends AccessibilityService {

    static final String TAG = "DS_AUTO";

    static volatile ReplyAccessibility SELF;
    static volatile boolean armed = false;
    static volatile String  who   = "";
    static volatile long    armAt = 0L;

    /** 被通知监听喊一声：该去窗口里回一条 */
    static void arm(String title) {
        armed = true;
        who = title == null ? "" : title;
        armAt = System.currentTimeMillis();
    }

    @Override
    protected void onServiceConnected() {
        SELF = this;
        Log.i(TAG, "无障碍已连接");
        Bus.log("无障碍服务已连接");
    }

    @Override
    public void onInterrupt() {
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {
        if (!armed || !AutoReplyService.ENABLED) return;
        // 8 秒内没等到窗口就算了，防止误触
        if (System.currentTimeMillis() - armAt > 8000) {
            armed = false;
            return;
        }

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        // ① 找输入框
        AccessibilityNodeInfo input = find(root, "android.widget.EditText");
        if (input == null) {
            // 不在聊天页 → 点一下会话条目把页面打开
            AccessibilityNodeInfo item = findText(root, who);
            if (item != null) {
                item.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                Bus.log("点开会话 " + who);
                item.recycle();
            } else {
                Bus.log("没找到输入框，也没找到会话 " + who);
            }
            root.recycle();
            return;
        }

        // ② 填字
        Bundle args = new Bundle();
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,
                AutoReplyService.REPLY);
        boolean ok = input.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
        input.recycle();
        Bus.log(ok ? "已填输入框" : "填输入框失败");

        // ③ 点发送
        AccessibilityNodeInfo send = findText(root, "发送");
        if (send != null) {
            try {
                Thread.sleep(600);
            } catch (InterruptedException ignored) {
            }
            send.performAction(AccessibilityNodeInfo.ACTION_CLICK);
            send.recycle();
            Log.i(TAG, "✉ 无障碍已发 -> " + who);
            Bus.log("已发(无障碍) " + AutoReplyService.REPLY + " -> " + who);
            armed = false;
        } else {
            Bus.log("没找到「发送」按钮，字已填好，手点一下");
            // 无障碍没有公开注入按键的 API（那要 root/IME），所以到此为止
            armed = false;
        }
        root.recycle();
    }

    static AccessibilityNodeInfo find(AccessibilityNodeInfo root, String cls) {
        if (root == null) return null;
        if (cls.equals(root.getClassName())) return AccessibilityNodeInfo.obtain(root);
        for (int i = 0; i < root.getChildCount(); i++) {
            AccessibilityNodeInfo r = find(root.getChild(i), cls);
            if (r != null) return r;
        }
        return null;
    }

    static AccessibilityNodeInfo findText(AccessibilityNodeInfo root, String t) {
        if (root == null || t == null || t.isEmpty()) return null;
        CharSequence c = root.getText();
        if (c != null && c.toString().contains(t)) return AccessibilityNodeInfo.obtain(root);
        CharSequence d = root.getContentDescription();
        if (d != null && d.toString().contains(t)) return AccessibilityNodeInfo.obtain(root);
        for (int i = 0; i < root.getChildCount(); i++) {
            AccessibilityNodeInfo r = findText(root.getChild(i), t);
            if (r != null) return r;
        }
        return null;
    }
}
