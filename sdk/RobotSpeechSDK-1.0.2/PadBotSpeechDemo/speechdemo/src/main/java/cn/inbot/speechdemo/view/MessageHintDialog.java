package cn.inbot.speechdemo.view;

import android.content.Context;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import com.flyco.dialog.utils.CornerUtils;
import com.flyco.dialog.widget.base.BaseDialog;

import cn.inbot.speechdemo.R;



public class MessageHintDialog  extends BaseDialog<MessageHintDialog> {

    private Context mContext;

    private boolean isShowCancelButton;
    private String title;
    private String content;
    private TextView contentView;

    private TextView confirmButton;
    private TextView cancelButton;

    private View buttonSeparatorView;


    public MessageHintDialog(Context context,String content,boolean isShowCancelButton){

        super(context);
        mContext = context;
        this.content = content;
        this.isShowCancelButton = isShowCancelButton;

    }


    @Override
    public View onCreateView() {

        widthScale(0.6f);

        View view = View.inflate(mContext, R.layout.dialog_common_message_hint,null);

        view.setBackgroundDrawable(
                CornerUtils.cornerDrawable(Color.parseColor("#ffffff"), dp2px(13)));

        confirmButton = (TextView)view.findViewById(R.id.popup_positiveButton);
        confirmButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                if (mListener != null){
                    mListener.click(1);
                }
                dismiss();
            }
        });
        cancelButton = (TextView)view.findViewById(R.id.popup_negativeButton);
        cancelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (mListener != null){
                    mListener.click(0);
                }
                dismiss();
            }
        });

        contentView = (TextView)view.findViewById(R.id.popup_content_message);
        buttonSeparatorView = view.findViewById(R.id.button_separator_view);

        return view;

    }


    @Override
    public void setUiBeforShow() {

        contentView.setText(content);

        if (isShowCancelButton){
            cancelButton.setVisibility(View.VISIBLE);
            buttonSeparatorView.setVisibility(View.VISIBLE);
        }else {
            cancelButton.setVisibility(View.GONE);
            buttonSeparatorView.setVisibility(View.GONE);
        }

    }



    private OnMessageDialogItemClickListener mListener;

    public   void  setItemClickListener(OnMessageDialogItemClickListener listener){
        mListener=listener;
    }
    public  interface  OnMessageDialogItemClickListener{
        void  click(int position);
    }
}
