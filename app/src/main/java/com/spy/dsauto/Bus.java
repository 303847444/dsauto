package com.spy.dsauto;

import java.util.concurrent.CopyOnWriteArrayList;

/** 极简日志总线：把后台服务里的事件推给界面 */
public class Bus {
    public interface Listener { void on(String line); }

    static final CopyOnWriteArrayList<Listener> LS = new CopyOnWriteArrayList<>();

    public static void log(String s) {
        for (Listener l : LS) l.on(s);
    }

    public static void reg(Listener l) { LS.add(l); }

    public static void unreg(Listener l) { LS.remove(l); }
}
