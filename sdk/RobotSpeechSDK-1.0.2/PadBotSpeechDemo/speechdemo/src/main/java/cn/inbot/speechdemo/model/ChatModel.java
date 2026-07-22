package cn.inbot.speechdemo.model;

/**
 * Created by yangws on 2018/12/5.
 */

public class ChatModel {

    public ChatModel(boolean isMe,String content){
        this.isMe = isMe;
        this.content = content;
    }

    private boolean isMe;
    private String content;
    private String jsonString;

    public boolean isMe() {
        return isMe;
    }

    public void setMe(boolean me) {
        isMe = me;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getJsonString() {
        return jsonString;
    }

    public void setJsonString(String jsonString) {
        this.jsonString = jsonString;
    }
}
