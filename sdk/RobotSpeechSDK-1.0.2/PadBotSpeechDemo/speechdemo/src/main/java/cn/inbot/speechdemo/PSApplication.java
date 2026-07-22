package cn.inbot.speechdemo;

import android.app.Application;
import android.util.Log;

import cn.inbot.padbotspeechlib.PadBotSpeechService;
import cn.inbot.padbotspeechlib.listener.IPadbotSpeechListener;

/**
 * Created by yangws on 2018/12/7.
 */

public class PSApplication extends Application {



    @Override
    public void onCreate() {
        super.onCreate();


        PadBotSpeechService.initSpeechSDK(getApplicationContext(), "10000001","3399B747A1C4418AE28BAC2EA8EDF50D",new IPadbotSpeechListener() {

            @Override
            public void onInit() {

                ToastUtils.show(getApplicationContext(),"onInit");
            }

            @Override
            public void onDestroy() {

            }

            @Override
            public void onError() {

            }
        });


    }



}
