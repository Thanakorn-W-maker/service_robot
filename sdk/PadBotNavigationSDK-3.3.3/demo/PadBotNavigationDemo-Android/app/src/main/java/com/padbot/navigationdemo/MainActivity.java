package com.padbot.navigationdemo;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.padbot.navigationdemo.service.RobotNavigationService;

import java.util.List;

import cn.inbot.componentnavigation.domain.IndoorMapVo;
import cn.inbot.componentnavigation.domain.RobotTargetPointVo;


/**
 * MainActivity
 * 主活动类
 */
public class MainActivity extends AppCompatActivity {

    /**
     * Target point name edit text
     * 目标点名称输入框
     */
    private EditText etTargetName;

    /**
     * Stop navigation button
     * 停止导航按钮
     */
    private Button btnStopNavigation;

    /**
     * Navigate to target button
     * 导航去目标点按钮
     */
    private Button btnNavigateToTarget;

    /**
     * Open navigation component button
     * 打开导航组件按钮
     */
    private Button btnOpenNavigationComponent;

    /**
     * Activity onCreate lifecycle method
     * 活动创建生命周期方法
     * @param savedInstanceState Saved instance state bundle
     *                           保存的实例状态包
     */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // Initialize navigation service
        // 初始化导航服务
        RobotNavigationService.getInstance().init(getApplicationContext());

        // Initialize UI components
        // 初始化UI组件
        initUI();

        // Set button click listeners
        // 设置按钮点击监听器
        setButtonListeners();

        // Handle window insets for edge-to-edge display
        // 处理窗口边缘以实现边缘到边缘显示
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    /**
     * Initialize UI components
     * 初始化UI组件
     */
    private void initUI() {
        etTargetName = findViewById(R.id.et_target_name);
        btnStopNavigation = findViewById(R.id.btn_stop_navigation);
        btnNavigateToTarget = findViewById(R.id.btn_navigate_to_target);
        btnOpenNavigationComponent = findViewById(R.id.btn_open_navigation_component);
    }

    /**
     * Set button click listeners
     * 设置按钮点击监听器
     */
    private void setButtonListeners() {
        // Stop navigation button click event
        // 停止导航按钮点击事件
        btnStopNavigation.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                stopNavigation();
            }
        });

        // Navigate to target button click event
        // 导航去目标点按钮点击事件
        btnNavigateToTarget.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                navigateToTarget();
            }
        });

        // Open navigation component button click event
        // 打开导航组件按钮点击事件
        btnOpenNavigationComponent.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                RobotNavigationService.getInstance().startNavigationApp();
            }
        });
    }

    /**
     * Stop navigation function
     * 停止导航功能
     */
    private void stopNavigation() {
        // Show toast message
        // 显示提示信息
        Toast.makeText(this, R.string.navigation_stopped, Toast.LENGTH_SHORT).show();
        // Call navigation service to stop navigation
        // 调用导航服务停止导航
        RobotNavigationService.getInstance().stopNavigation();
    }

    /**
     * Navigate to target point function
     * 导航去目标点功能
     */
    private void navigateToTarget() {
        // Get target point name from edit text
        // 从输入框获取目标点名称
        String pointName = etTargetName.getText().toString().trim();

        // Check if target point name is empty
        // 检查目标点名称是否为空
        if (pointName.isEmpty()) {
            Toast.makeText(this, R.string.error_empty_target, Toast.LENGTH_SHORT).show();
            return;
        }

        // Show navigation started message
        // 显示导航开始消息
        String message = String.format(getString(R.string.navigation_started), pointName);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();

        // Get current indoor map
        // 获取当前室内地图
        IndoorMapVo currentIndoorMap = RobotNavigationService.getInstance().getCurrentIndoorMapVo();
        if (null == currentIndoorMap) {
            Toast.makeText(this, R.string.error_no_indoor_map, Toast.LENGTH_SHORT).show();
            return;
        }

        // Find target point by name
        // 通过名称查找目标点
        RobotTargetPointVo targetPointVo = null;
        List<RobotTargetPointVo> targetPointVoList = currentIndoorMap.getTargetPointList();
        if (null != targetPointVoList && !targetPointVoList.isEmpty()) {
            for (RobotTargetPointVo pointVo : targetPointVoList) {
                if (pointName.equals(pointVo.getName())) {
                    targetPointVo = pointVo;
                    break;
                }
            }
        }

        // Check if target point exists
        // 检查目标点是否存在
        if (null == targetPointVo) {
            Toast.makeText(this, R.string.error_invalid_target_name, Toast.LENGTH_SHORT).show();
            return;
        }

        // Call navigation service to navigate to target
        // 调用导航服务导航到目标点
        RobotNavigationService.getInstance().navigateToTarget(targetPointVo.getId());
    }
}