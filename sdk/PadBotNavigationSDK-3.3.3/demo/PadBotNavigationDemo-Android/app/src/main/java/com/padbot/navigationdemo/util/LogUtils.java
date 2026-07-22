package com.padbot.navigationdemo.util;

import android.util.Log;

public class LogUtils {
    private static String logTag = "#robot-navigation-demo";

    public static void d(String msg) {
        d(logTag, msg);
    }

    public static void d(String tag, String msg) {
        Log.d(tag, msg);
    }

    public static void i(String msg) {
        i(logTag, msg);
    }

    public static void i(String tag, String msg) {
        Log.i(tag, msg);
    }

    public static void w(String msg) {
        w(logTag, msg);
    }

    public static void w(String tag, String msg) {
        Log.w(tag, msg);
    }

    public static void e(String msg) {
        e(logTag, msg);
    }

    public static void e(String tag, String msg) {
        Log.e(tag, msg);
    }

}
