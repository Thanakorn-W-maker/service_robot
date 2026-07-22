package cn.inbot.speechdemo;

import android.content.Context;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Created by yangws on 2018/11/23.
 */

public class CustomToast {
    private TextView mTextView;
    private Toast mToast;
    private Context mContext;

    public CustomToast(Context context,String msg,boolean showLong) {
        mContext = context;
        LayoutInflater inflater = (LayoutInflater)context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        //自定义布局
        View view = inflater.inflate(R.layout.layout_custom_toast, null);
        //自定义toast文本
        mTextView = (TextView)view.findViewById(R.id.tv_msg);
        mTextView.setText(msg);
        if (mToast == null) {
            mToast = new Toast(context);
        }
        //设置toast居中显示
        mToast.setGravity(Gravity.CENTER, 0, 0);
        mToast.setDuration(Toast.LENGTH_SHORT);
        mToast.setView(view);
    }

    public CustomToast(Context context,int resId,boolean showLong) {
        mContext = context;
        LayoutInflater inflater = (LayoutInflater)context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        //自定义布局
        View view = inflater.inflate(R.layout.layout_custom_toast, null);
        //自定义toast文本
        mTextView = (TextView)view.findViewById(R.id.tv_msg);
        mTextView.setText(context.getString(resId));
        if (mToast == null) {
            mToast = new Toast(context);
        }
        //设置toast居中显示
        mToast.setGravity(Gravity.CENTER, 0, 0);
        mToast.setDuration(Toast.LENGTH_SHORT);
        mToast.setView(view);
    }

    //显示吐司
    public  void show(){
        mToast.show();
    }

    //隐藏吐司
    public void cancel() {
        mToast.cancel();
    }

    //设置吐司文本
    public void setText(String text){
        mTextView.setText(text);
    }
    //设置吐司文本
    public void setTextContent( String text){
        mTextView.setText(text);
    }

    //设置吐司文本
    public void setText(int resId){
        mTextView.setText(mContext.getString(resId));
    }
}