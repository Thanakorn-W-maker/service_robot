package cn.inbot.speechdemo;

import android.content.Context;
import android.os.Looper;

/**
 * Created by yangws on 2018/11/23.
 */

public class ToastUtils {

    private static ToastUtils mToastUtils;
    private CustomToast mCustomToast;

    private ToastUtils() {
    }

    private static ToastUtils getInstance() {
        if (mToastUtils == null) {
            mToastUtils = new ToastUtils();
        }
        return mToastUtils;
    }

    public static void show(Context context, String message) {
        getInstance().showNoRepeat(context, message);
    }

    public static void show(Context context, int resId) {
        getInstance().showNoRepeat(context, resId);
    }

    /**
     * 解决toast  一直重复显示不消失的问题
     */
    private void showNoRepeat(Context context, String message) {
        if (null != context) {
            if (mCustomToast == null) {
                mCustomToast = new CustomToast(context, message, false);
            } else {
                mCustomToast.setText(message);
            }
            mCustomToast.show();
        }
    }

    private void showNoRepeat(Context context, int resId) {
        if (null != context) {
            if (mCustomToast == null) {
                mCustomToast = new CustomToast(context, resId, false);
            } else {
                mCustomToast.setText(resId);
            }
            mCustomToast.show();
        }
    }

    /**
     * Show toast in new thread.
     */
    public static void showToast(final Context context, final String message) {
        new Thread() {
            @Override
            public void run() {
                Looper.prepare();
                new CustomToast(context, message, false).show();
                Looper.loop();
            }
        }.start();
    }
}
