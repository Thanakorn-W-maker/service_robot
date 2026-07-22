package cn.inbot.speechdemo.model;

import com.google.gson.annotations.SerializedName;

/**
 * Created by yangws on 2018/12/6.
 */

public class SpeechResponseVo {

    @SerializedName("from")
    private String from;

    @SerializedName("padbot")
    private SpeechAppVo appVo;

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public SpeechAppVo getAppVo() {
        return appVo;
    }

    public void setAppVo(SpeechAppVo appVo) {
        this.appVo = appVo;
    }


}
