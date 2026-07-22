package cn.inbot.speechdemo;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;

import java.util.HashMap;
import java.util.Map;

import cn.inbot.padbotspeech.service.ISpeechInterface;
import cn.inbot.padbotspeechlib.PadBotSpeechConstant;
import cn.inbot.padbotspeechlib.PadBotSpeechRecognizer;
import cn.inbot.padbotspeechlib.PadBotSpeechSynthesizer;
import cn.inbot.padbotspeechlib.PadBotSpeechWakeuper;
import cn.inbot.padbotspeechlib.PadbotSpeechUnderstander;
import cn.inbot.padbotspeechlib.listener.IPadBotRecognizerListener;
import cn.inbot.padbotspeechlib.listener.IPadBotSynthesizerListener;
import cn.inbot.padbotspeechlib.listener.IPadBotWakeuperListener;
import cn.inbot.padbotspeechlib.listener.IPadbotUnderstanderListener;
import cn.inbot.speechdemo.util.StringUtils;

/**
 * Created by yangws on 2018/12/5.
 */

public class DemoActivity extends Activity {

    private static String TAG = "DemoMainActivity";
    private Context mContext;


    private PadBotSpeechRecognizer padBotSpeechRecognizer;
    private PadBotSpeechSynthesizer padBotSpeechSynthesizer;
    private PadBotSpeechWakeuper padBotSpeechWakeuper;
    private PadbotSpeechUnderstander padbotSpeechUnderstander;

    private Button recognizeButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_demo);
        mContext = this;
        padBotSpeechRecognizer = PadBotSpeechRecognizer.getRecognizer(iPadBotRecognizerListener);
        padBotSpeechSynthesizer = PadBotSpeechSynthesizer.getSynthesizer(iPadBotSynthesizerListener);
        padBotSpeechWakeuper = PadBotSpeechWakeuper.getWakeuper(iPadBotWakeuperListener);
        padbotSpeechUnderstander = PadbotSpeechUnderstander.getUnderstander(iPadbotUnderstanderListener);

        recognizeButton = (Button)findViewById(R.id.recognize_button);
        recognizeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                Map<String, String> params = new HashMap<>();
                params.put(PadBotSpeechConstant.LANGUAGE,PadBotSpeechConstant.LANGUAGE_MODE_CN);
                params.put(PadBotSpeechConstant.ASR_PTT,"1");
                params.put(PadBotSpeechConstant.VAD_BOS,"4000");
                params.put(PadBotSpeechConstant.VAD_EOS,"3000");

                padBotSpeechRecognizer.setRecognizeParams(params);
                int result = padBotSpeechRecognizer.startRecognize();

                if (result != 0){
                    Log.d(TAG,"识别失败-----" );
                }
            }
        });

        Button stopRecognizeButton = (Button)findViewById(R.id.stop_recognize_button);
        stopRecognizeButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int result = padBotSpeechRecognizer.stopRecognize();
                if (result != 0){
                    Log.d(TAG,"识别失败-----" );
                }
            }
        });

        Button synthesizerButton = (Button)findViewById(R.id.synthesizer_button);
        synthesizerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {

                Map<String, String> params = new HashMap<>();
//                params.put(PadBotSpeechConstant.VOICE_NAME,PadBotSpeechConstant.VOICE_NAME_MARRY);
//                params.put(PadBotSpeechConstant.SYNTHESIZE_ENGINE_TYPE,PadBotSpeechConstant.TYPE_CLOUD);
//                params.put(PadBotSpeechConstant.VOICE_NAME,PadBotSpeechConstant.VOICE_NAME_XIAOYAN);
//                params.put(PadBotSpeechConstant.SYNTHESIZE_ENGINE_TYPE,PadBotSpeechConstant.TYPE_LOCAL);
                padBotSpeechSynthesizer.setSynthesizeParams(params);
                padBotSpeechSynthesizer.synthesizeText("今天天气真好");

            }
        });

        Button stopSynthesizerButton = (Button)findViewById(R.id.stop_synthesizer_button);
        stopSynthesizerButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                padBotSpeechSynthesizer.stopSynthesize();

            }
        });

        Button wakeup_button = (Button)findViewById(R.id.wakeup_button);
        wakeup_button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                padBotSpeechWakeuper.startListening();

            }
        });

        Button stop_wakeup_button = (Button)findViewById(R.id.stop_wakeup_button);
        stop_wakeup_button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                padBotSpeechWakeuper.stopListening();

            }
        });


    }


    private IPadBotRecognizerListener iPadBotRecognizerListener = new IPadBotRecognizerListener() {
        @Override
        public void onResult(long sttTime, String content, byte[] audioBuffer) {

            ToastUtils.show(mContext,"识别结果:"+ content);

            if (StringUtils.isNotEmpty(content)){
                padbotSpeechUnderstander.requestUnderstanderServer(content,null);
            }
        }


        @Override
        public void onError(int errorCode, String des) {

            ToastUtils.show(mContext,"识别错误:"+errorCode+ des);
        }

        @Override
        public void onVolumeChanged(int volume) {

        }

        @Override
        public void onRecognizeBegin() {

            ToastUtils.show(mContext,"开始识别:");
        }

        @Override
        public void onEndOfSpeech() {
            ToastUtils.show(mContext,"结束识别:");
        }
    };


    private IPadBotSynthesizerListener iPadBotSynthesizerListener = new IPadBotSynthesizerListener() {
        @Override
        public void onSynthesizeBegin(String content) {
            ToastUtils.show(mContext, content+"  合成开始");
        }

        @Override
        public void onSynthesizeCompleted(String content) {
            ToastUtils.show(mContext, content+"  合成结束");
        }

        @Override
        public void onError(int errorCode,String des) {
            ToastUtils.show(mContext,"合成错误:"+errorCode+ des);
        }

        @Override
        public void onSpeakResumed() {

        }

        @Override
        public void onSpeakPaused() {

        }
    };

    private IPadBotWakeuperListener iPadBotWakeuperListener = new IPadBotWakeuperListener() {
        @Override
        public void onVoiceWakeupTrigger(String word) {
            ToastUtils.show(mContext,"唤醒成功" + word);
        }

        @Override
        public void onVoiceWakeupError(int code,String des) {
            ToastUtils.show(mContext,"唤醒错误:"+code+ des);
        }
    };


    private IPadbotUnderstanderListener iPadbotUnderstanderListener = new IPadbotUnderstanderListener() {
        @Override
        public void onUnderstanderResult(String contentJson) {
            ToastUtils.show(mContext,"语义结果"+contentJson);
        }

        @Override
        public void onError(int code, String errorDsc) {
            ToastUtils.show(mContext,"语义出错"+errorDsc);
        }
    };
}
