package cn.inbot.speechdemo.util;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Created by yangws on 2018/11/30.
 */

public class StringUtils {


    /**
     * 判断字符串是否为空
     *
     * @param arg
     * @return
     */
    public static boolean isEmpty(String arg) {
        return (null == arg || arg.trim().length() < 1);
    }

    /**
     * 判断字符串是否为非空
     *
     * @param arg
     * @return
     */
    public static boolean isNotEmpty(String arg) {
        return !isEmpty(arg);
    }

    /**
     * 去掉前后空格
     *
     * @param source
     * @return
     */
    public static String getTrimedString(String source) {
        String rtn = null;
        if (source != null && !"".equals(source.trim())) {
            rtn = source.trim();
        }
        return rtn;
    }

    /**
     * 获取字符串的长度
     *
     * @param str
     * @return
     */
    public static int getWordCount(String str) {
        int length = 0;

        for (int i = 0; i < str.length(); i++) {
            //获取字符的 Ascii码
            int ascii = Character.codePointAt(str, i);
            if (ascii >= 0 && ascii <= 255) {
                length++;
            } else {
                length += 2;
            }
        }
        return length;
    }

    /**
     * 获取uuid
     */
    public static String getUUID() {
        String uuid = UUID.randomUUID().toString();
        uuid = uuid.replaceAll("-", "");
        return uuid;
    }

    /**
     * 版本号比较
     *
     * @param newVersion
     * @param oldVersion
     * @return
     */
    public static boolean versionCompare(String newVersion, String oldVersion) {

        try {

            if (null == newVersion) {
                return false;
            }
            newVersion = newVersion.replace(" ", "");
            if ("".equals(newVersion)) {
                return false;
            }

            if (null == oldVersion) {
                return true;
            }
            oldVersion = oldVersion.replace(" ", "");
            if ("".equals(oldVersion)) {
                return true;
            }

            if (newVersion.equals(oldVersion)) {
                return true;
            }

            String[] oldVersionSplits = oldVersion.split("\\.");
            String[] newVersionSplits = newVersion.split("\\.");

            int splitsLength = oldVersionSplits.length < newVersionSplits.length ? oldVersionSplits.length : newVersionSplits.length;

            for (int i = 0; i < splitsLength; i++) {

                int oldVersionSplit = Integer.parseInt(oldVersionSplits[i]);
                int newVersionSplit = Integer.parseInt(newVersionSplits[i]);

                if (newVersionSplit > oldVersionSplit) {
                    return true;
                } else if (newVersionSplit < oldVersionSplit) {
                    return false;
                }
            }

            if (newVersionSplits.length > oldVersionSplits.length) {
                return true;
            }
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }

        return false;
    }

    /**
     * 提取字符串中的数字部分
     */
    public static String getNumericFromString(String sourceStr) {
        Pattern pattern = Pattern.compile("-?[0-9]*");
        Matcher matcher = pattern.matcher(sourceStr);
        while (matcher.find()) {
            return matcher.group(0);
        }
        return "";
    }
}