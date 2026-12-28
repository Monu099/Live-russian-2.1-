package com.multirium.mobile.launcher.util;

import android.content.Context;
import android.content.SharedPreferences;

/** Display-only snapshot for HUD. Never used to determine the connection endpoint. */
public final class SelectedGameServer {
    public final String name, color, bonus, ip;
    public final int port;

    private SelectedGameServer(String name, String color, String bonus, String ip, int port) {
        this.name = name;
        this.color = color;
        this.bonus = bonus;
        this.ip = ip;
        this.port = port;
    }

    private static String value(SharedPreferences prefs, String key) {
        String s = prefs.getString(key, "");
        return s == null ? "" : s.trim();
    }

    public static SelectedGameServer read(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("server_prefs", Context.MODE_PRIVATE);
        String name = value(prefs, "serverName");
        String ip = value(prefs, "ip");
        int port;
        try {
            port = Integer.parseInt(value(prefs, "port"));
        } catch (NumberFormatException e) {
            port = 2924;
        }
        if (port < 1 || port > 65535) port = 2924;
        return new SelectedGameServer(name.isEmpty() ? "Brevo Mobile #1" : name,
                value(prefs, "serverColor"), value(prefs, "bonusLabel"),
                ip.isEmpty() ? "188.127.241.74" : ip, port);
    }
}
