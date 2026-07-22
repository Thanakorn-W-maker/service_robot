package cn.inbot.speechdemo.view;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.AttributeSet;
import android.util.Log;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;
import android.view.View;
import android.graphics.PorterDuff.Mode;

import cn.inbot.speechdemo.R;



public class SineWaveView extends SurfaceView implements SurfaceHolder.Callback {

    private final static String TAG = "SineWaveView";

    private final static float MAX_AMPLIFIER = 20.0f;

    private final static float MIN_AMPLIFIER = 3.0f;
    private final static float MIN_FREQUENCY = 1.0f;

    //频率衰减
    private final static int FREQUENCY_PHASE = 5;
    //当前衰减经过的次数
    private int decayCount = 0;

    private Context context;

    private SurfaceHolder holder;
    private DrawThread drawThread;
    private boolean isShow = true;

    private Paint mPaint = null;

    //初始值为没有声音的波形
    private float amplifier = MIN_AMPLIFIER;//振幅
    private float frequency = MIN_FREQUENCY; // 2Hz
    private float phase = 0.0f; // 相位
    private float phaseStep = 70.0f;

    private float newAmplifier = amplifier;
    private float newFrequency = frequency;
    private float newPhaseStep = phaseStep;

    private int height = 0;
    private int width = 0;

    private static float px = -1, py = -1;
    private boolean sp = false;

    private int blankWidth;

    public void show() {
        this.isShow = true;
        this.setVisibility(View.VISIBLE);
    }

    public boolean isShow() {
        return this.isShow;
    }

    public void hide() {
        this.isShow = false;
        this.setVisibility(View.INVISIBLE);
    }

    public SineWaveView(Context context) {

        super(context);

        this.context = context;

        initView(context);
    }

    // 如果不写下面的构造函数，则会报错：custom view SineWave is not using the 2- or 3-argument
    // View constructors

    public SineWaveView(Context context, AttributeSet attrs) {

        super(context, attrs);

        this.context = context;

        initView(context);
    }

    public SineWaveView(Context context, float amplifier, float frequency, float phase) {

        super(context);

        this.context = context;

        this.frequency = frequency;
        this.amplifier = amplifier;
        this.phase = phase;

        initView(context);
    }

    public void initView(Context context) {

        mPaint = new Paint();
        mPaint.setAntiAlias(true);
        mPaint.setColor(context.getResources().getColor(R.color.blue_bg_color) );
        mPaint.setAlpha(200);

        mPaint.setStrokeWidth(2);

        holder = this.getHolder();
        holder.addCallback(this);


        blankWidth = 0;
    }

    /**
     * 设置空白区域宽度
     */
    public void setBlankWidth(int dbBlackWidth) {
        blankWidth = dbBlackWidth;
    }

    /**
     * 设置波浪条粗细
     */
    public void setLineStroke(int dpStroke) {

        mPaint.setStrokeWidth(dpStroke);
    }

    public float getAmplifier() {
        return amplifier;
    }

    public float getFrequency() {
        return frequency;
    }

    public float getPhase() {
        return phase;
    }

    public void setData(float volume) {

        volume += 5;
        decayCount = 0;

        //if (volume <= 5) {

        //this.newAmplifier = 3.0f;
        //this.newFrequency = 1.0f;
        //this.newPhaseStep = 70.0f;

        //}
        //else {
        this.newAmplifier = MAX_AMPLIFIER * volume / 20.0f;
        this.newFrequency = volume * 5 / 25 > 1 ? volume * 5 / 25 : 1;
        this.newPhaseStep = volume * 4;
        //}
    }


    public void setData(float amplifier, float frequency, float phase) {
        this.frequency = frequency;
        this.amplifier = amplifier;
        this.phase = phase;
    }

    public void SetXY(float px, float py) {
        this.px = px;
        this.py = py;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {

        // TODO Auto-generated method stub

        float px = event.getX();

        float py = event.getY();

        this.SetXY(px, py);

        return super.onTouchEvent(event);

    }


    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {

    }

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        drawThread = new DrawThread(holder);
        drawThread.isRun = true;
        drawThread.start();

        Canvas mCanvas = holder.lockCanvas();
        holder.unlockCanvasAndPost(mCanvas);
        // 重新锁一次
        holder.lockCanvas(new Rect(0, 0, 0, 0));
        holder.unlockCanvasAndPost(mCanvas);

//        setZOrderOnTop(true);
//        holder.setFormat(PixelFormat.TRANSLUCENT);
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        drawThread.isRun = false;
    }

    // 线程内部类
    private class DrawThread extends Thread {
        private SurfaceHolder holder;
        public boolean isRun;

        public DrawThread(SurfaceHolder holder) {
            this.holder = holder;
            isRun = false;

//            holder.setFormat(PixelFormat.TRANSLUCENT);
        }

        @Override
        public void run() {
            while (isRun) {

                synchronized (holder) {

                    try {

                        this.draw();

                        //防止最后接收到的音量很大
                        if (decayCount < FREQUENCY_PHASE) {
                            decayCount ++;
                        }
                        if (decayCount >= FREQUENCY_PHASE) {
                            if (newAmplifier > MIN_AMPLIFIER) {
                                newAmplifier --;
                            }
                            if (newFrequency > MIN_FREQUENCY) {
                                newFrequency --;
                            }

                            decayCount = 0;
                        }
                        Thread.sleep(80);
                    } catch (InterruptedException e) {
                        e.printStackTrace();
                    }
                }
            }
        }

        public void draw() {

            Canvas canvas = null;
            try {

                synchronized (holder){

                    // 锁定画布，一般在锁定后就可以通过其返回的画布对象Canvas，在其上面画图等操作了。
                    canvas = holder.lockCanvas();

                    if (null != canvas) {
                        // 设置画布背景透明
                        canvas.drawColor(Color.WHITE);

                        if (isShow) {
                            paintSineWave(canvas);
                        }
                    }

                }

            } catch (Exception e) {
                Log.d(TAG, "SineWaveView : " + e.getMessage());
            } finally {
                try {
                    if (canvas != null) {
                        holder.unlockCanvasAndPost(canvas);
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }

        public void paintSineWave(Canvas canvas) {
            //canvas.drawColor(Color.WHITE);

            height = SineWaveView.this.getHeight();
            width = SineWaveView.this.getWidth();

            amplifier = (amplifier * 2 > height) ? (height / 2) : amplifier;

            //找到view的中心点
            float cy = height / 2;

            for (int i = 0; i < width - 1; i++)
            {
                if (i == width / 2 - blankWidth / 2) {
                    i = width / 2 + blankWidth / 2;
                    continue;
                }
                float startX = (float) i;
                float startY = cy - amplifier * (float) (Math.sin(phase * 2 * (float) Math.PI / 360.0f + 2 * Math.PI * frequency * i / width));
                float stopX = (float) (i + 1);
                float stopY = cy - amplifier * (float) (Math.sin(phase * 2 * (float) Math.PI / 360.0f + 2 * Math.PI * frequency * (i + 1) / width));
                canvas.drawLine(startX, startY,stopX ,stopY , mPaint);

                //float point = cy - amplifier * (float) (Math.sin(phase * 2 * (float) Math.PI / 360.0f + 2 * Math.PI * frequency * i / width));

                /**
                 if ((py >= (point - 2.5f)) && (py <= (point + 2.5f)) && (px >= i - 2.5f) && (px <= i + 2.5f)){
                 sp = true;
                 }
                 */
            }

            phase += phaseStep;
            amplifier = newAmplifier;
            frequency = newFrequency;
            phaseStep = newPhaseStep;

            /**
             if (sp)
             {
             mPaint.setColor(Color.RED);
             mPaint.setTextSize(20);
             canvas.drawText("(x=" + Float.toString(px) + ",y=" + Float.toString(py) + ")", 20, 20, mPaint);
             sp = false;
             }

             mPaint.setColor(Color.BLUE);
             mPaint.setTextSize(20);
             canvas.drawText("(x=" + Float.toString(px) + ",y=" + Float.toString(py) + ")", 20, height - 20, mPaint);
             */
        }
    }

}