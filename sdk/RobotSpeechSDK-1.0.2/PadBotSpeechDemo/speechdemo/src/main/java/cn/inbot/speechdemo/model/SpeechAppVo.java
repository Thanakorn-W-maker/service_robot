package cn.inbot.speechdemo.model;

import com.google.gson.annotations.SerializedName;

/**
 * Created by yangws on 2018/12/6.
 */

public class SpeechAppVo {

    @SerializedName("answer")
    private SpeechAnswerVo speechAnswerVo;

    @SerializedName("service")
    private String serviceType;

    @SerializedName("action")
    private String action;

    @SerializedName("text")
    private String speechContext;

    @SerializedName("code")
    private String messageCode;

    @SerializedName("msg")
    private String messageStr;

    //2015-11-21 bw
    @SerializedName("speech_param")
    private String speech_param;

    @SerializedName("compound_action")
    private String compound_action;

    @SerializedName("sensor_type")
    private String sensor_type;


    @SerializedName("face")
    private String face;

    @SerializedName("emotion")
    private int emotion;

    @SerializedName("score")
    private float score;

    @SerializedName("actionCode")
    private int actionCode;

    @SerializedName("priority")
    private int priority;


    public String getSpeech_param() {
        return speech_param;
    }

    public void setSpeech_param(String speech_param) {
        this.speech_param = speech_param;
    }

    public String getCompound_action() {
        return compound_action;
    }

    public void setCompound_action(String compound_action) {
        this.compound_action = compound_action;
    }

    public String getSensor_type() {
        return sensor_type;
    }

    public void setSensor_type(String sensor_type) {
        this.sensor_type = sensor_type;
    }

    public String getMessageCode() {
        return messageCode;
    }

    public void setMessageCode(String messageCode) {
        this.messageCode = messageCode;
    }

    public String getMessageStr() {
        return messageStr;
    }

    public void setMessageStr(String messageStr) {
        this.messageStr = messageStr;
    }

    public SpeechAnswerVo getSpeechAnswerVo() {
        return speechAnswerVo;
    }

    public void setSpeechAnswerVo(SpeechAnswerVo speechAnswerVo) {
        this.speechAnswerVo = speechAnswerVo;
    }

    public String getServiceType() {
        return serviceType;
    }

    public void setServiceType(String serviceType) {
        this.serviceType = serviceType;
    }

    public String getAction() {
        return action;
    }

    public void setAction(String action) {
        this.action = action;
    }

    public String getSpeechContext() {
        return speechContext;
    }

    public void setSpeechContext(String speechContext) {
        this.speechContext = speechContext;
    }

    public String getFace() {
        return face;
    }

    public void setFace(String face) {
        this.face = face;
    }

    public int getEmotion() {
        return emotion;
    }

    public void setEmotion(int emotion) {
        this.emotion = emotion;
    }

    public int getActionCode() {
        return actionCode;
    }

    public void setActionCode(int actionCode) {
        this.actionCode = actionCode;
    }

    public int getPriority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = priority;
    }

    public float getScore() {
        return score;
    }

    public void setScore(float score) {
        this.score = score;
    }
}
