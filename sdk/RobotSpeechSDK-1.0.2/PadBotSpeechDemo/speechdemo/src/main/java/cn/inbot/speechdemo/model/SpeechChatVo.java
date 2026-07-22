package cn.inbot.speechdemo.model;

/**
 * Created by yangws on 2018/12/6.
 */

public class SpeechChatVo {

    //语音聊天创建时间
    private String createTimer;

    //语音聊天类型
    private String speechChatType;

    private int messageCode;

    public int getMessageCode() {
        return messageCode;
    }

    public void setMessageCode(int messageCode) {
        this.messageCode = messageCode;
    }

    public String getCreateTimer() {
        return createTimer;
    }

    public void setCreateTimer(String createTimer) {
        this.createTimer = createTimer;
    }

    public String getSpeechChatType() {
        return speechChatType;
    }

    public void setSpeechChatType(String speechChatType) {
        this.speechChatType = speechChatType;
    }
}
