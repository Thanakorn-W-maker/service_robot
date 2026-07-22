package cn.inbot.speechdemo;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RelativeLayout;
import android.widget.TextView;

import com.google.gson.Gson;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import cn.inbot.padbotspeech.service.ISpeechInterface;
import cn.inbot.padbotspeechlib.PadBotSpeechConstant;
import cn.inbot.padbotspeechlib.PadbotSpeechUnderstander;
import cn.inbot.padbotspeechlib.listener.IPadBotRecognizerListener;
import cn.inbot.padbotspeechlib.listener.IPadBotSynthesizerListener;
import cn.inbot.padbotspeechlib.listener.IPadBotWakeuperListener;
import cn.inbot.padbotspeechlib.PadBotSpeechRecognizer;
import cn.inbot.padbotspeechlib.PadBotSpeechSynthesizer;
import cn.inbot.padbotspeechlib.PadBotSpeechWakeuper;
import cn.inbot.padbotspeechlib.listener.IPadbotUnderstanderListener;
import cn.inbot.speechdemo.model.ChatModel;
import cn.inbot.speechdemo.model.SpeechAnswerResult;
import cn.inbot.speechdemo.model.SpeechAnswerVo;
import cn.inbot.speechdemo.model.SpeechAppVo;
import cn.inbot.speechdemo.util.StringUtils;
import cn.inbot.speechdemo.view.ChatAdapter;
import cn.inbot.speechdemo.view.MessageHintDialog;
import cn.inbot.speechdemo.view.SineWaveView;


public class MainActivity extends Activity {

    private static String TAG = "DEMOMainActivity";
    private Context mContext;
    private ISpeechInterface mIRemoteService;

    private static final int CODE_NO_PERMISSTION = -300; //没有权限(no permission)
    private static final int CODE_NO_SERIAL = -400;  //没有获取序列号(no serial number)
    private static final int CODE_NOT_PADBOT = -500;  //不是R610或R320头部(not PadBot Pad )

    private PadBotSpeechRecognizer padBotSpeechRecognizer;
    private PadBotSpeechSynthesizer padBotSpeechSynthesizer;
    private PadBotSpeechWakeuper padBotSpeechWakeuper;
    private PadbotSpeechUnderstander padbotSpeechUnderstander;

    private boolean isContinuousDialog = true;

    private ListView mChatListView;
    private ChatAdapter mChatAdapter;
    private List<ChatModel> mChatModelList;

    private RelativeLayout buttonLayout;
    private TextView beginButton;
    private TextView stopButton;

    private RelativeLayout wakeupTipLayout;
    private LinearLayout continuesDialogueLayout;
    private ImageView continuesDialogueImageView;
    private LinearLayout onceDialogueLayout;
    private ImageView onceDialogueImageView;

    private boolean isNeedNextTimeRecognize = false;

    private RelativeLayout listeningLayout;
    private RelativeLayout requestingLayout;

    private RelativeLayout switchLanguageLayout;
    private TextView cnTv;
    private TextView enTv;

    private boolean isDialogueLanguageCn = false;
    private TextView cleanTextView;

    private int wakeupState = 0 ;

    /**
     * Speech recognition parameter.
     */
    private Map<String, String> recogParams;

    /**
     * Speech synthesis parameter.
     */
    private  Map<String, String> syntheziseParams;

    /**
     * Speech understanding parameter.
     */
    private  Map<String, String> understanderParams;

    private SineWaveView sineWaveView;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        mContext = this;

        //Initialize sdk in application fist.
        padBotSpeechRecognizer = PadBotSpeechRecognizer.getRecognizer(iPadBotRecognizerListener);
        padBotSpeechSynthesizer = PadBotSpeechSynthesizer.getSynthesizer(iPadBotSynthesizerListener);
        padBotSpeechWakeuper = PadBotSpeechWakeuper.getWakeuper(iPadBotWakeuperListener);
        padbotSpeechUnderstander = PadbotSpeechUnderstander.getUnderstander( iPadbotUnderstanderListener);

        setupWakeupParams();

        cleanTextView = (TextView)findViewById(R.id.clean_TextView);
        cleanTextView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                if (mChatModelList != null &&mChatAdapter != null ){
                    mChatModelList.clear();
                    mChatAdapter.notifyDataSetChanged();
                }
            }
        });

        wakeupTipLayout = (RelativeLayout)findViewById(R.id.wakeup_layout);
        buttonLayout = (RelativeLayout)findViewById(R.id.button_layout);
        beginButton = (TextView) findViewById(R.id.begin_textView);
        beginButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                padBotSpeechRecognizer.setRecognizeParams(recogParams);

                if (padBotSpeechSynthesizer.isSpeacking()){
                    padBotSpeechSynthesizer.stopSynthesize();
                }

                int result = padBotSpeechRecognizer.startRecognize();

                if (result != 0){
                    Log.d(TAG,"识别失败-----" );
                    String error = "permission denied";
                    if (result == CODE_NO_PERMISSTION) {
                        error = "permission denied";
                    }else if (result ==CODE_NO_SERIAL){
                        error = "no serial number";
                    }else if (result == CODE_NOT_PADBOT){
                        error = "not PadBot Pad";
                    }else if (result == -1){
                        error = "remote service disconnected ";
                    }
                    ToastUtils.show(mContext,"error Code:"+result + error);
                }
            }
        });
        stopButton = (TextView ) findViewById(R.id.stop_textView);
        stopButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                listeningLayout.setVisibility(View.GONE);
                int result = padBotSpeechRecognizer.stopRecognize();
                if (result != 0){
                    Log.d(TAG,"停止失败-----" );
                }

                padBotSpeechSynthesizer.stopSynthesize();
            }
        });

        listeningLayout = (RelativeLayout) findViewById(R.id.listening_layout);
        listeningLayout.setVisibility(View.GONE);

        requestingLayout = (RelativeLayout)findViewById(R.id.requesting_layout);

        sineWaveView = (SineWaveView)findViewById(R.id.sineWaveView);
        sineWaveView.show();

        continuesDialogueLayout = (LinearLayout)findViewById(R.id.continuous_layout);
        continuesDialogueLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                switchDialogue(true);
            }
        });
        continuesDialogueImageView =(ImageView)findViewById(R.id.continuous_imageView);

        onceDialogueLayout = (LinearLayout)findViewById(R.id.once_layout);
        onceDialogueLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {
                switchDialogue(false);
            }
        });
        onceDialogueImageView = (ImageView)findViewById(R.id.once_imageView);

        switchDialogue(true);

        cnTv = (TextView)findViewById(R.id.cn_TextView);
        enTv = (TextView)findViewById(R.id.en_TextView);
        switchLanguageLayout = (RelativeLayout)findViewById(R.id.language_layout) ;
        switchLanguageLayout.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {

                changeLanguage();
            }
        });

        changeLanguage();

        mChatModelList = new ArrayList<>();

        mChatListView = (ListView)findViewById(R.id.chat_listView);
        mChatAdapter = new ChatAdapter(this);
        mChatAdapter.setChatModeList(mChatModelList);
        mChatListView.setAdapter(mChatAdapter);

        mChatListView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> adapterView, View view, int i, long l) {

                ChatModel model = mChatModelList.get(i);
                if (StringUtils.isNotEmpty(model.getJsonString())){
                    MessageHintDialog dialog =  new MessageHintDialog(mContext,model.getJsonString(),false);
                    dialog.show();

                }
            }
        });
    }


    @Override
    protected void onPause() {
        super.onPause();

        padBotSpeechRecognizer.stopRecognize();
        padBotSpeechSynthesizer.stopSynthesize();
        stopWakeup();
    }

    private void setupWakeupParams(){
        Map<String, String> wakeupParams = new HashMap<>();
        wakeupParams.put(PadBotSpeechConstant.WAKEUP_FILENAME_KEY,"WakeUp_XiaoOu.bin");
        padBotSpeechWakeuper.setWakeupParams(wakeupParams);
    }

    /**
     * Switch dalogue mode
     * @param isContinues  whether continuous dialogue mode.
     */
    private void switchDialogue(boolean isContinues){
        listeningLayout.setVisibility(View.GONE);
        isContinuousDialog = isContinues;
        if (isContinues){
            buttonLayout.setVisibility(View.VISIBLE);
            wakeupTipLayout.setVisibility(View.GONE);
            continuesDialogueImageView.setBackground(getResources().getDrawable(R.drawable.selected_button_bg));
            onceDialogueImageView.setBackground(getResources().getDrawable(R.drawable.unselected_button_bg));

        }else {
            buttonLayout.setVisibility(View.GONE);
            wakeupTipLayout.setVisibility(View.VISIBLE);
            continuesDialogueImageView.setBackground(getResources().getDrawable(R.drawable.unselected_button_bg));
            onceDialogueImageView.setBackground(getResources().getDrawable(R.drawable.selected_button_bg));

            padBotSpeechRecognizer.stopRecognize();

            if(wakeupState == 0){

                startWakeup();
            }else {
                stopWakeup();
            }
        }
    }

    /**
     * Switch language.
     */
    private void changeLanguage(){

        listeningLayout.setVisibility(View.GONE);
        isDialogueLanguageCn = !isDialogueLanguageCn;

        if (isDialogueLanguageCn){

            cnTv.setTextColor(getResources().getColor(R.color.blue_bg_color));
            cnTv.setBackground(getResources().getDrawable(R.drawable.listening_main_bg));

            enTv.setTextColor(getResources().getColor(R.color.white_color));
            enTv.setBackground(null);

        }else {
            cnTv.setTextColor(getResources().getColor(R.color.white_color));
            cnTv.setBackground(null);

            enTv.setTextColor(getResources().getColor(R.color.blue_bg_color));
            enTv.setBackground(getResources().getDrawable(R.drawable.listening_main_bg));

        }


        recogParams = new HashMap<>();
        if (isDialogueLanguageCn){
            recogParams.put(PadBotSpeechConstant.LANGUAGE,PadBotSpeechConstant.LANGUAGE_MODE_CN);
        }else {
            recogParams.put(PadBotSpeechConstant.LANGUAGE,PadBotSpeechConstant.LANGUAGE_MODE_EN);
        }
        recogParams.put(PadBotSpeechConstant.ASR_PTT,"0");
        recogParams.put(PadBotSpeechConstant.VAD_BOS,"3000");
        recogParams.put(PadBotSpeechConstant.VAD_EOS,"2000");
        padBotSpeechRecognizer.setRecognizeParams(recogParams);


        syntheziseParams = new HashMap<>();
        if (isDialogueLanguageCn){
            syntheziseParams.put(PadBotSpeechConstant.VOICE_NAME,PadBotSpeechConstant.VOICE_NAME_NANNAN);
            syntheziseParams.put(PadBotSpeechConstant.SYNTHESIZE_ENGINE_TYPE,PadBotSpeechConstant.TYPE_LOCAL);

            syntheziseParams.put(PadBotSpeechConstant.SPEECH_SPEED,"60");
            syntheziseParams.put(PadBotSpeechConstant.SPEECH_PITCH,"65");
            syntheziseParams.put(PadBotSpeechConstant.SPEECH_VOLUME,"60");

        }else {
            syntheziseParams.put(PadBotSpeechConstant.VOICE_NAME,PadBotSpeechConstant.VOICE_NAME_MARRY);
            syntheziseParams.put(PadBotSpeechConstant.SYNTHESIZE_ENGINE_TYPE,PadBotSpeechConstant.TYPE_CLOUD);

            syntheziseParams.put(PadBotSpeechConstant.SPEECH_SPEED,"30");
            syntheziseParams.put(PadBotSpeechConstant.SPEECH_PITCH,"50");
            syntheziseParams.put(PadBotSpeechConstant.SPEECH_VOLUME,"50");
        }


        padBotSpeechSynthesizer.setSynthesizeParams(syntheziseParams);


        understanderParams = new HashMap<>();
        if (isDialogueLanguageCn){
            understanderParams.put(PadBotSpeechConstant.UNDERSTANDER_MODE_KEY,PadBotSpeechConstant.UNDERSTANDER_MODE_CN);
        }else {
            understanderParams.put(PadBotSpeechConstant.UNDERSTANDER_MODE_KEY,PadBotSpeechConstant.UNDERSTANDER_MODE_EN);
        }

        understanderParams.put(PadBotSpeechConstant.USERID_KEY,"35869791");
        understanderParams.put(PadBotSpeechConstant.ROBOTSN_KEY,"PX1227");

        padbotSpeechUnderstander.setUnderstanderParams(understanderParams);
    }

    private void addChatContent(boolean isMe, String content){

        mChatModelList.add(new ChatModel(isMe,content));
        mChatAdapter.setChatModeList(mChatModelList);
        mChatAdapter.notifyDataSetChanged();
        mChatListView.smoothScrollToPosition(mChatListView.getCount() - 1);

        if (!isMe){
            int resultCode = padBotSpeechSynthesizer.synthesizeText(content);

            if (resultCode != 0){
                String error = "permission denied";
                if (resultCode == CODE_NO_PERMISSTION) {
                    error = "permission denied";
                }else if (resultCode ==CODE_NO_SERIAL){
                    error = "no serial number";
                }else if (resultCode == CODE_NOT_PADBOT){
                    error = "not PadBot Pad";
                }else if (resultCode == -1){
                    error = "remote service disconnected ";
                }
                ToastUtils.show(mContext,"Synthesizer error Code:"+resultCode + error);
            }
        }
    }

    private IPadBotRecognizerListener iPadBotRecognizerListener = new IPadBotRecognizerListener() {
        @Override
        public void onResult(long sttTime, String content, byte[] audioBuffer) {

//            ToastUtils.show(mContext,"识别结果:"+ content);

            if (StringUtils.isNotEmpty(content)){

                addChatContent(true,content);
                int resultCode = padbotSpeechUnderstander.requestUnderstanderServer(content,null);

                if (resultCode == 0){
                    requestingLayout.setVisibility(View.VISIBLE);
                }else {
    
                    String error = "permission denied";
                    if (resultCode == CODE_NO_PERMISSTION) {
                        error = "permission denied";
                    }else if (resultCode ==CODE_NO_SERIAL){
                        error = "no serial number";
                    }else if (resultCode == CODE_NOT_PADBOT){
                        error = "not PadBot Pad";
                    }else if (resultCode == -1){
                        error = "remote service disconnected ";
                    }
                    ToastUtils.show(mContext,"Understander error Code:"+resultCode + error);
                }
                
        
            }else {

                if(isContinuousDialog){

                    padBotSpeechRecognizer.startRecognize();
                }else {

                    if(wakeupState == 0){
                        startWakeup();
                    }else {
                        stopWakeup();
                    }
                }
            }
        }

        @Override
        public void onError(int errorCode, String des) {

            listeningLayout.setVisibility(View.GONE);
            ToastUtils.show(mContext,"识别错误:"+errorCode+ des);
            if (isContinuousDialog){
                padBotSpeechRecognizer.startRecognize();
            }else {
                startWakeup();
            }
        }

        @Override
        public void onVolumeChanged(int volume) {

            sineWaveView.setData(volume);
        }

        @Override
        public void onRecognizeBegin() {

            listeningLayout.setVisibility(View.VISIBLE);
        }

        @Override
        public void onEndOfSpeech() {
//            ToastUtils.show(mContext,"结束识别:");
            listeningLayout.setVisibility(View.GONE);
        }
    };


    private IPadBotSynthesizerListener iPadBotSynthesizerListener = new IPadBotSynthesizerListener() {
        @Override
        public void onSynthesizeBegin(String content) {
//            ToastUtils.show(mContext, content+"  合成开始");
        }

        @Override
        public void onSynthesizeCompleted(String content) {

            if (isContinuousDialog){
                //继续识别
                padBotSpeechRecognizer.startRecognize();
            }else {

                if (isNeedNextTimeRecognize){
                    isNeedNextTimeRecognize = false;
                    padBotSpeechRecognizer.setRecognizeParams(recogParams);
                    padBotSpeechRecognizer.startRecognize();
                }else {
                   startWakeup();
                }
            }
        }

        @Override
        public void onSpeakResumed() {
            Log.d(TAG,"onSpeakResumed");
        }

        @Override
        public void onSpeakPaused() {
            Log.d(TAG,"onSpeakPaused");
        }

        @Override
        public void onError(int errorCode,String des) {
            ToastUtils.show(mContext,"合成错误:"+errorCode+ des);
        }
    };

    private IPadBotWakeuperListener iPadBotWakeuperListener = new IPadBotWakeuperListener() {
        @Override
        public void onVoiceWakeupTrigger(String word) {
//            ToastUtils.show(mContext,"唤醒成功" + word);

            if(!isContinuousDialog){
                isNeedNextTimeRecognize = true;
            }

            if (isDialogueLanguageCn){
                addChatContent(false,"谁在呼唤我");
            }else {
                addChatContent(false,"hi,i am listening");
            }


            stopWakeup();

//            padBotSpeechRecognizer.startRecognize();

        }

        @Override
        public void onVoiceWakeupError(int code,String des) {
            ToastUtils.show(mContext,"唤醒错误:"+code+ des);
        }
    };


    private IPadbotUnderstanderListener iPadbotUnderstanderListener = new IPadbotUnderstanderListener() {
        @Override
        public void onUnderstanderResult(String contentJson) {

            requestingLayout.setVisibility(View.GONE);

            SpeechAnswerVo answerVo = null;
            try {
                SpeechAnswerResult answerResult = new Gson().fromJson(contentJson, SpeechAnswerResult.class);
                SpeechAppVo appVo = answerResult.getSpeechResponseVo().getAppVo();

                if (appVo != null){
                    answerVo = appVo.getSpeechAnswerVo();
                }
            }catch (Exception e){
                e.printStackTrace();
            }

            if (answerVo != null){
                String answerString = answerVo.getTextContent();
                if (StringUtils.isNotEmpty(answerString)){
                    answerString = clearAnswerSymbol(answerString);
                    addChatContent(false,answerString);
                }else {
                    addChatContent(false,getResources().getString(R.string.no_answer));
                }
                ChatModel model = mChatModelList.get(mChatModelList.size() - 1);
                model.setJsonString(contentJson);
            }else {
                addChatContent(false,getResources().getString(R.string.no_answer));
                if (isContinuousDialog){
                    padBotSpeechRecognizer.startRecognize();
                }else {
                    startWakeup();
                }
            }
        }

        @Override
        public void onError(int code, String errorDsc) {
//            ToastUtils.show(mContext,"语义出错"+errorDsc);

            requestingLayout.setVisibility(View.GONE);
            addChatContent(false,getResources().getString(R.string.network_error));

        }
    };


    private  String clearAnswerSymbol(String answerString){

        if (answerString.contains("[")&&answerString.contains("]")){

            int startIndex = answerString.indexOf("[");
            int endIndex = answerString.indexOf("]");
            String first= answerString.substring(0,startIndex);

            if (endIndex == answerString.length() -1){
                answerString = first;
            }else {
                String end = answerString.substring(endIndex+1,answerString.length());
                answerString = first+end;
            }

           return  clearAnswerSymbol(answerString);
        }else {
            return answerString;
        }

    }

    private void startWakeup (){
        int resultCode = padBotSpeechWakeuper.startListening();
        wakeupState = 1;

        if (resultCode != 0){
            String error = "permission denied";
            if (resultCode == CODE_NO_PERMISSTION) {
                error = "permission denied ";
            }else if (resultCode ==CODE_NO_SERIAL){
                error = "no serial number";
            }else if (resultCode == CODE_NOT_PADBOT){
                error = "not PadBot Pad";
            }else if (resultCode == -1){
                error = "remote service disconnected ";
            }
            ToastUtils.show(mContext,"Wakeuper error Code:"+resultCode + error);
        }

    }

    private void stopWakeup(){
        padBotSpeechWakeuper.stopListening();
        wakeupState = 0;
    }

}
