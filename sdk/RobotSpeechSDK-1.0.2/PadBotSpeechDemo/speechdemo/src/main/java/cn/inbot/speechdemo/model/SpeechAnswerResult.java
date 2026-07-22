package cn.inbot.speechdemo.model;

import com.google.gson.annotations.SerializedName;

/**
 * Created by yangws on 2018/12/6.
 */

public class SpeechAnswerResult extends SpeechChatVo {

    @SerializedName("responseHeader")
    private SpeechResponseHeaderVo speechResponseHeaderVo;

    @SerializedName("response")
    private SpeechResponseVo speechResponseVo;

    public SpeechAnswerResult() {
    }

    public SpeechAnswerResult(SpeechResponseHeaderVo speechResponseHeaderVo,SpeechResponseVo speechResponseVo) {
        this.speechResponseHeaderVo = speechResponseHeaderVo;
        this.speechResponseVo = speechResponseVo;
    }



    public SpeechResponseHeaderVo getSpeechResponseHeaderVo() {
        return speechResponseHeaderVo;
    }

    public void setSpeechResponseHeaderVo(
            SpeechResponseHeaderVo speechResponseHeaderVo) {
        this.speechResponseHeaderVo = speechResponseHeaderVo;
    }

    public SpeechResponseVo getSpeechResponseVo() {
        return speechResponseVo;
    }

    public void setSpeechResponseVo(SpeechResponseVo speechResponseVo) {
        this.speechResponseVo = speechResponseVo;
    }

}