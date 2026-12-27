package com.daworld.hollowvoid.client.menu;

import java.util.List;

/** Takes the place of Hollow Void's own PackUpdates in the combined mod: the launcher updates this mod, so it looks for nothing, opens no connection and links nowhere. */
public final class PackUpdates {
    public record Release(String tag, String name, String date, String url, List<String> lines) {}
    public static final boolean ON = false;
    static final boolean checked = true, offline = false;
    static String guide() { return ""; }
    public static void start() {}
    static int compare(String a, String b) { return a.compareTo(b); }
    public static String installed() { return ""; }
    public static String latest() { return null; }
    public static boolean outdated() { return false; }
    public static List<Release> releases() { return List.of(); }
    public static String downloadUrl() { return ""; }
    public static int behind() { return 0; }
}
