package com.spy.dsauto;

import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private Switch sw;
    private EditText etName;
    private EditText etReply;
    private TextView tvState;
    private TextView tvLog;
    private ScrollView sc;
    private final StringBuilder sb = new StringBuilder();

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(48, 60, 48, 40);

        tvState = new TextView(this);
        tvState.setTextSize(15);
        root.addView(tvState);

        sw = new Switch(this);
        sw.setText("自动回复总开关");
        sw.setTextSize(16);
        sw.setPadding(0, 24, 0, 24);
        sw.setOnCheckedChangeListener((v, on) -> {
            AutoReplyService.ENABLED = on;
            append(on ? "[开关] 已开 —— 收到消息会回\n" : "[开关] 已关 —— 只监听不回\n");
            if (on && !(notifOn() && accOn())) {
                Toast.makeText(this, "还有权限没开，看上面红叉", Toast.LENGTH_LONG).show();
            }
        });
        root.addView(sw);

        etName = new EditText(this);
        etName.setHint("你自己的多闪昵称（滤掉自己发的，防死循环）");
        etName.setText(AutoReplyService.MY_NAME);
        etName.addTextChangedListener(simple(s -> AutoReplyService.MY_NAME = s.trim()));
        root.addView(etName);

        etReply = new EditText(this);
        etReply.setHint("回复内容");
        etReply.setText(AutoReplyService.REPLY);
        etReply.addTextChangedListener(simple(s -> {
            if (!s.trim().isEmpty()) AutoReplyService.REPLY = s.trim();
        }));
        root.addView(etReply);

        Button b1 = new Button(this);
        b1.setText("① 开通知使用权");
        b1.setOnClickListener(v -> {
            Intent i = new Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS");
            try {
                startActivity(i);
            } catch (Exception e) {
                startActivity(new Intent(Settings.ACTION_SETTINGS));
            }
        });
        root.addView(b1);

        Button b2 = new Button(this);
        b2.setText("② 开无障碍服务");
        b2.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(b2);

        Button b3 = new Button(this);
        b3.setText("清空日志");
        b3.setOnClickListener(v -> {
            sb.setLength(0);
            tvLog.setText("");
        });
        root.addView(b3);

        tvLog = new TextView(this);
        tvLog.setTextSize(13);
        tvLog.setTextIsSelectable(true);
        tvLog.setPadding(0, 24, 0, 0);
        sc = new ScrollView(this);
        sc.addView(tvLog);
        root.addView(sc, new LinearLayout.LayoutParams(-1, -1, 1f));

        setContentView(root);

        Bus.reg(this::append);
    }

    private void append(String line) {
        runOnUiThread(() -> {
            sb.append(line).append('\n');
            if (sb.length() > 4000) sb.delete(0, sb.length() - 4000);
            tvLog.setText(sb);
            sc.post(() -> sc.fullScroll(android.view.View.FOCUS_DOWN));
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        boolean n = notifOn();
        boolean a = accOn();
        tvState.setText("通知监听 " + mark(n) + "    无障碍 " + mark(a));
        tvState.setTextColor(n && a ? 0xFF2E7D32 : 0xFFC62828);
        tvState.setGravity(Gravity.CENTER_HORIZONTAL);
    }

    private static String mark(boolean ok) {
        return ok ? "✅" : "❌";
    }

    private boolean notifOn() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_notification_listeners");
        return !TextUtils.isEmpty(flat) && flat.contains(getPackageName());
    }

    private boolean accOn() {
        String flat = Settings.Secure.getString(getContentResolver(), "enabled_accessibility_services");
        return !TextUtils.isEmpty(flat) && flat.contains(getPackageName());
    }

    /** 免写三方法的 TextWatcher 适配 */
    private static android.text.TextWatcher simple(final OnText cb) {
        return new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int c, int d) {
            }

            public void onTextChanged(CharSequence s, int a, int c, int d) {
            }

            public void afterTextChanged(android.text.Editable s) {
                cb.on(s.toString());
            }
        };
    }

    interface OnText {
        void on(String s);
    }
}
