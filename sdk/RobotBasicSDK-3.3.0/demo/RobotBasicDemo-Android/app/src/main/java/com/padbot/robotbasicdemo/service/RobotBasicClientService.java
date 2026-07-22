package com.padbot.robotbasicdemo.service;

import android.content.Context;
import com.padbot.robotbasicdemo.util.LogUtils;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import cn.inbot.basiclib.RobotBasicClient;
import cn.inbot.basiclib.event.OnRobotBasicClientConnectedEvent;
import cn.inbot.basiclib.event.OnRobotBasicClientDisconnectedEvent;
import cn.inbot.basiclib.util.EventBusUtils;

public class RobotBasicClientService {

    private RobotBasicClient robotBasicClient;

    private static RobotBasicClientService instance;
    private RobotBasicClientService() {
    }

    /**
     * Get the singleton instance of RobotBasicClientService.
     * 使用双重检查锁定模式确保线程安全获取单例实例。
     *
     * @return The singleton instance of RobotBasicClientService
     */
    public static RobotBasicClientService getInstance() {
        if (instance == null) {
            synchronized (RobotBasicClientService.class) {
                if (instance == null) {
                    instance = new RobotBasicClientService();
                }
            }
        }
        return instance;
    }

    /**
     * Initialize the RobotBasicClient.
     * 初始化机器人基础客户端服务。
     *
     * @param context Context object used to connect to robot service
     */
    public void init(Context context) {
        EventBusUtils.register(this);
        RobotBasicClient.getInstance().connect(context.getApplicationContext(), "RobotBasicDemo");
    }

    /**
     * Handle robot basic client connection success event.
     * 处理机器人基础客户端连接成功事件（运行在主线程）。
     *
     * @param event Connection success event object
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(OnRobotBasicClientConnectedEvent event) {
        try {
            robotBasicClient = RobotBasicClient.getInstance();
        } catch (Exception e) {
            LogUtils.e("Failed to set push configuration: " + e);
            e.printStackTrace();
        }
    }

    /**
     * Handle robot basic client disconnection event.
     * 处理机器人基础客户端断开连接事件（运行在主线程）。
     *
     * @param event Disconnection event object
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(OnRobotBasicClientDisconnectedEvent event) {
        LogUtils.e("Disconnected from robotbasic");
    }

}