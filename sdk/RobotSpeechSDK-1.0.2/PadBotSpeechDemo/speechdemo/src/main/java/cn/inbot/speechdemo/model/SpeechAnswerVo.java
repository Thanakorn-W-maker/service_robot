package cn.inbot.speechdemo.model;

import com.google.gson.annotations.SerializedName;

/**
 * Created by yangws on 2018/12/6.
 */

public class SpeechAnswerVo extends SpeechChatVo {


    @SerializedName("rtype")
    private String contextType;


    @SerializedName("pic_url")
    private String picUrl;

    @SerializedName("video_url")
    private String videoUrl;

    @SerializedName("content")
    private String textContent;


    @SerializedName("translation")
    private String translation;


    public String getContextType() {
        return contextType;
    }

    public void setContextType(String contextType) {
        this.contextType = contextType;
    }

    public String getPicUrl() {
        return picUrl;
    }

    public void setPicUrl(String picUrl) {
        this.picUrl = picUrl;
    }

    public String getVideoUrl() {
        return videoUrl;
    }

    public void setVideoUrl(String videoUrl) {
        this.videoUrl = videoUrl;
    }

    public String getTextContent() {
        return textContent;
    }

    public void setTextContent(String textContent) {
        this.textContent = textContent;
    }

    public String getTranslation() {
        return translation;
    }

    public void setTranslation(String translation) {
        this.translation = translation;
    }
}
