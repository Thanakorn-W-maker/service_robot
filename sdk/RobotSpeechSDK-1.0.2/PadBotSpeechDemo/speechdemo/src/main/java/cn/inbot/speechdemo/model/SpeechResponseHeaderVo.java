package cn.inbot.speechdemo.model;

import com.google.gson.annotations.SerializedName;

/**
 * Created by yangws on 2018/12/6.
 */

public class SpeechResponseHeaderVo {

    @SerializedName("QTime")
    private int qTime;
    private int status;


    public int getqTime() {
        return qTime;
    }
    public void setqTime(int qTime) {
        this.qTime = qTime;
    }
    public int getStatus() {
        return status;
    }
    public void setStatus(int status) {
        this.status = status;
    }

}
