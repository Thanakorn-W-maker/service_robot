package cn.inbot.speechdemo.view;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import org.w3c.dom.Text;

import java.util.ArrayList;
import java.util.List;

import cn.inbot.speechdemo.R;
import cn.inbot.speechdemo.model.ChatModel;


public class ChatAdapter extends BaseAdapter {

    private LayoutInflater mInflater;
    private List<ChatModel> chatModeList;

    public void setChatModeList(List<ChatModel> chatModeList) {

        if (chatModeList == null){
            chatModeList = new ArrayList<>();
        }
        this.chatModeList = chatModeList;

    }
    public ChatAdapter(Context context) {
        this.mInflater = LayoutInflater.from(context);
    }

    @Override
    public int getCount() {
        return chatModeList.size();
    }

    @Override
    public Object getItem(int position) {
        return chatModeList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View view, ViewGroup parent) {

        ChatModel chatMode  = chatModeList.get(position);
        ChatViewHolder viewHolder;

        if (view == null) {
            viewHolder = new ChatViewHolder();

            view = mInflater.inflate(R.layout.item_chat, null);

            viewHolder.leftLayout = (RelativeLayout)view.findViewById(R.id.chat_left_layout);
            viewHolder.padbotTextView = (TextView)view.findViewById(R.id.padbot_chat_text_view);

            viewHolder.rightLayout = (RelativeLayout)view.findViewById(R.id.chat_right_layout);
            viewHolder.meTextView = (TextView)view.findViewById(R.id.me_chat_text_view);
            view.setTag(viewHolder);
        } else {
            viewHolder = (ChatViewHolder) view.getTag();
        }

        boolean isMe = chatMode.isMe();

        if (isMe){
            viewHolder.leftLayout.setVisibility(View.GONE);
            viewHolder.rightLayout.setVisibility(View.VISIBLE);

            viewHolder.meTextView.setText(chatMode.getContent());
        }else {

            viewHolder.leftLayout.setVisibility(View.VISIBLE);
            viewHolder.rightLayout.setVisibility(View.GONE);
            viewHolder.padbotTextView.setText(chatMode.getContent());
        }

        return view;
    }


    private class ChatViewHolder {

        public RelativeLayout leftLayout;
        public TextView padbotTextView;

        public RelativeLayout rightLayout;
        public TextView meTextView;

    }
}
