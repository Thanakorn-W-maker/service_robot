package com.padbot.robotbasicdemo;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.padbot.robotbasicdemo.service.RobotBasicClientService;
import com.padbot.robotbasicdemo.util.LogUtils;
import org.greenrobot.eventbus.EventBus;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.Timer;
import java.util.TimerTask;
import cn.inbot.basiclib.RobotControlManager;
import cn.inbot.basiclib.RobotQueryManager;
import cn.inbot.basiclib.event.ReceiveBatteryInfoEvent;
import cn.inbot.basiclib.event.ReceiveSerialNumberEvent;

/**
 * Main activity class for robot control interface
 * 机器人控制界面的主活动类
 */
public class MainActivity extends AppCompatActivity {

    // Button for stopping the robot
    // 停止机器人的按钮
    private Button btnStop;
    
    // Button for continuous forward movement
    // 持续前进的按钮
    private Button btnForwardContinuous;
    
    // Button for moving forward a specified distance
    // 前进指定距离的按钮
    private Button btnForwardDistance;
    
    // Button for rotating a specified angle
    // 旋转指定角度的按钮
    private Button btnRotateAngle;
    
    // Button for querying battery information
    // 查询电池信息的按钮
    private Button btnQueryBattery;
    
    // Button for querying serial number
    // 查询序列号的按钮
    private Button btnQuerySerialNumber;

    private Timer timer;
    private TimerTask timerTask;

    /**
     * Called when the activity is first created
     * 当活动首次创建时调用
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Register EventBus
        // 注册EventBus
        EventBus.getDefault().register(this);
        timer = new Timer();
        
        // Must initialize and connect successfully to control the robot
        // 必须初始化并连接成功以后才可以控制机器人
        RobotBasicClientService.getInstance().init(getApplicationContext());

        initViews();
    }

    /**
     * Initialize views and set click listeners
     * 初始化视图和设置点击事件
     */
    private void initViews() {
        // Get button references
        // 获取按钮引用
        btnStop = findViewById(R.id.btnStop);
        btnForwardContinuous = findViewById(R.id.btnForwardContinuous);
        btnForwardDistance = findViewById(R.id.btnForwardDistance);
        btnRotateAngle = findViewById(R.id.btnRotateAngle);
        btnQueryBattery = findViewById(R.id.btnQueryBattery);
        btnQuerySerialNumber = findViewById(R.id.btnQuerySerialNumber);

        // Set click event listeners
        // 设置点击事件监听器
        btnStop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopContinuousMovementTask();

                // Send stop command
                // 发送停止指令
                RobotControlManager.getInstance().stop();
            }
        });

        btnForwardContinuous.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopContinuousMovementTask();

                timerTask = new TimerTask() {
                    @Override
                    public void run() {
                        // Move forward continuously at 300 mm/s
                        // This command needs to be sent repeatedly, otherwise the robot will stop moving after 3 seconds
                        // 以 300 mm/s 的速度，持续前进，该指令需要重复发送，否则3秒后停止移动
                        RobotControlManager.getInstance().move(300, 0);
                    }
                };
                
                // Schedule the task to run immediately (0ms delay) and repeat every 1000ms (1 second)
                // 安排任务立即运行（0毫秒延迟），并每1000毫秒（1秒）重复一次
                timer.schedule(timerTask, 0, 1000);
            }
        });

        btnForwardDistance.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopContinuousMovementTask();

                // Move forward 100mm at 300 mm/s
                // 以 300 mm/s 的速度，前进100mm
                RobotControlManager.getInstance().moveSpecifiedDistance(100, 300);
            }
        });

        btnRotateAngle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopContinuousMovementTask();

                // Rotate 360 degrees at 30 deg/s
                // 以 30 deg/s 的速度，旋转360度
                RobotControlManager.getInstance().moveSpecifiedAngle(360, 30);
            }
        });
        
        btnQueryBattery.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Send request to query battery information
                // 发送查询电池信息的请求
                RobotQueryManager.getInstance().queryBattery();
            }
        });
        
        btnQuerySerialNumber.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Send request to query serial number
                // 发送查询序列号的请求
                RobotQueryManager.getInstance().querySerialNumber();
            }
        });
    }

    /**
     * Stop the continuous movement timer task
     * 停止持续移动定时任务
     */
     private void stopContinuousMovementTask() {
        if (null != timerTask) {
            timerTask.cancel();
            timerTask = null;
        }
    }

    /**
     * Handle the event of receiving a serial number
     * 处理接收序列号事件
     * @param event The event containing the serial number
     * @param event 包含序列号的事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(ReceiveSerialNumberEvent event) {
        String serialNumber = event.getSerialNumber();
        LogUtils.d("onEvent, robot serial number:" + serialNumber);
        Toast.makeText(this, "Serial Number: " + serialNumber, Toast.LENGTH_LONG).show();
    }

    /**
     * Handle the event of receiving battery information
     * 处理接收电池信息事件
     * @param event The event containing battery information
     * @param event 包含电池信息的事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(ReceiveBatteryInfoEvent event) {
        int percentage = event.getPercentage();
        LogUtils.d("onEvent, robot power:" + percentage);
        Toast.makeText(this, "Battery Level: " + percentage + "%", Toast.LENGTH_LONG).show();
    }

    /**
     * Called when the activity is destroyed
     * 当活动被销毁时调用
     */
    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Unregister EventBus
        // 解注册EventBus
        EventBus.getDefault().unregister(this);

        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
}