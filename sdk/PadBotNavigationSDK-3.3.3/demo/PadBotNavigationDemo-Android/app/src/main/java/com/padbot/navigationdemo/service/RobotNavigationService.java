package com.padbot.navigationdemo.service;

import android.content.Context;
import com.padbot.navigationdemo.util.LogUtils;
import org.greenrobot.eventbus.Subscribe;
import org.greenrobot.eventbus.ThreadMode;
import java.util.ArrayList;
import java.util.List;
import cn.inbot.componentnavigation.domain.IndoorMapVo;
import cn.inbot.componentnavigation.domain.NavigateInfo;
import cn.inbot.componentnavigation.domain.NavigateStatus;
import cn.inbot.componentnavigation.domain.RobotMapInfo;
import cn.inbot.navigationlib.PadBotNavigationClient;
import cn.inbot.navigationlib.event.OnNavigateInfoChangedEvent;
import cn.inbot.navigationlib.event.OnNavigationClientConnectedEvent;
import cn.inbot.navigationlib.event.OnNavigationClientDisconnectedEvent;
import cn.inbot.navigationlib.event.OnNavigationInitedEvent;
import cn.inbot.navigationlib.util.EventBusUtils;

/**
 * RobotNavigationService
 * 机器人导航服务类
 * @description: 提供机器人导航相关功能的服务类，使用单例模式
 * @author: likang
 * @date: 2025/11/14
 */
public class RobotNavigationService {

    /**
     * Service instance
     * 服务实例
     */
    private static RobotNavigationService instance;
    
    /**
     * Application context
     * 应用上下文
     */
    private Context mContext;

    /**
     * Private constructor
     * 私有构造函数
     */
    private RobotNavigationService() {
        // Register EventBus
        // 注册EventBus
        EventBusUtils.register(this);
    }

    /**
     * Get service instance (Singleton pattern)
     * 获取服务实例（单例模式）
     * @return RobotNavigationService instance
     *         机器人导航服务实例
     */
    public static RobotNavigationService getInstance() {
        if (instance == null) {
            synchronized (RobotNavigationService.class) {
                if (instance == null) {
                    instance = new RobotNavigationService();
                }
            }
        }
        return instance;
    }


    /**
     * Initialize navigation service
     * 初始化导航服务
     * @param context Application context
     *                应用上下文
     */
    public void init(Context context) {
        this.mContext = context;
        // Connect to PadBot navigation client
        // 连接到PadBot导航客户端
        PadBotNavigationClient.getInstance().connect(context);
    }

    /**
     * Handle navigation client connected event
     * 处理导航客户端连接事件
     * @param event Navigation client connected event
     *              导航客户端连接事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(OnNavigationClientConnectedEvent event) {
        // Initialize navigation when connected
        // 连接成功后初始化导航
        PadBotNavigationClient.getInstance().initNavigation();
    }

    /**
     * Handle navigation client disconnected event
     * 处理导航客户端断开连接事件
     * @param event Navigation client disconnected event
     *              导航客户端断开连接事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(OnNavigationClientDisconnectedEvent event) {
        // Log disconnect message
        // 记录断开连接消息
        LogUtils.w("Navigation disconnect");
    }

    /**
     * Get current indoor map
     * 获取当前室内地图
     * @return Current indoor map
     *         当前室内地图
     */
    public IndoorMapVo getCurrentIndoorMapVo() {
        // Get map info from navigation client
        // 从导航客户端获取地图信息
        RobotMapInfo robotMapInfo = PadBotNavigationClient.getInstance().getMapInfo();
        // Return map list or empty list if null
        // 返回地图列表，如果为空则返回空列表
        IndoorMapVo currentMap = null != robotMapInfo ? robotMapInfo.getFirmwareMap() : null;
        return currentMap;
    }

    /**
     * Navigate to target point
     * 导航到目标点
     * @param pointId Target point ID
     *                目标点ID
     */
    public void navigateToTarget(String pointId) {
        // Start navigation by point ID
        // 通过点ID开始导航
        PadBotNavigationClient.getInstance().startNavigateByPointId(pointId);
    }

    /**
     * Stop current navigation
     * 停止当前导航
     */
    public void stopNavigation() {
        // Stop navigation or auto charge
        // 停止导航或自动充电
        PadBotNavigationClient.getInstance().stop();
    }

    /**
     * Start navigation application
     * 启动导航应用
     */
    public void startNavigationApp() {
        // Start navigation app with context
        // 使用上下文启动导航应用
        PadBotNavigationClient.getInstance().startNavigationApp(this.mContext);
    }
    /**
     * Handle navigation initialized event
     * 处理导航初始化事件
     * @param event Navigation initialized event
     *              导航初始化事件
     */
    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onEvent(OnNavigationInitedEvent event) {
        // Log initialization message
        // 记录初始化消息
        LogUtils.d("Navigation inited");
    }

    /**
     * Handle navigation information changed event
     * 处理导航信息变更事件
     * @param event Navigation information changed event
     *              导航信息变更事件
     */
    @Subscribe(threadMode = ThreadMode.POSTING)
    public void onEvent(OnNavigateInfoChangedEvent event) {
        // Get navigate info from event
        // 从事件中获取导航信息
        NavigateInfo navigateInfo = event.getNavigateInfo();
        NavigateStatus navigateStatus = navigateInfo.getNavigateStatus();

        // Handle different navigation statuses
        // 处理不同的导航状态
        if (NavigateStatus.NEW_TARGET == navigateStatus) {
            // Log new target navigation
            // 记录新目标导航
            LogUtils.d("Navigating to: " + navigateInfo.getTargetPoint().getName());
        }
        else if (NavigateStatus.FINISHED == navigateStatus) {
            // Log navigation finished
            // 记录导航完成
            LogUtils.d("Navigating arrived: " + navigateInfo.getTargetPoint().getName());
        }
    }

}
