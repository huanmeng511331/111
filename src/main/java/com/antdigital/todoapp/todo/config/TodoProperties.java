package com.antdigital.todoapp.todo.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * todo 模块配置项
 *
 * @author AiWork
 * @date 2026/12/15
 */
@ConfigurationProperties(prefix = "todo")
public class TodoProperties {

    /** 是否启用待办创建功能（应急止损开关，对应配置项 todo.create.enabled；变更需重启/滚动发布生效，当前未接入配置中心动态刷新） */
    private boolean createEnabled = true;

    public boolean isCreateEnabled() {
        return createEnabled;
    }

    public void setCreateEnabled(boolean createEnabled) {
        this.createEnabled = createEnabled;
    }
}
