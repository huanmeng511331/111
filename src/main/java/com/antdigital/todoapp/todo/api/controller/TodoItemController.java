package com.antdigital.todoapp.todo.api.controller;

import com.antdigital.todoapp.common.constant.DateConstants;
import com.antdigital.todoapp.common.context.LoginUserContext;
import com.antdigital.todoapp.common.exception.BusinessException;
import com.antdigital.todoapp.common.model.ApiResponse;
import com.antdigital.todoapp.todo.api.request.TodoItemCreateRequest;
import com.antdigital.todoapp.todo.api.response.TodoItemCreateVO;
import com.antdigital.todoapp.todo.config.TodoProperties;
import com.antdigital.todoapp.todo.constant.TodoResultCodeEnum;
import com.antdigital.todoapp.todo.service.TodoItemService;
import com.antdigital.todoapp.todo.service.dto.TodoItemCreateResult;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.format.DateTimeFormatter;

/**
 * 待办事项控制器（Web 层，oneapi：/api 前缀）
 *
 * @author AiWork
 * @date 2026/12/15
 */
@RestController
@RequestMapping("/api/todo")
public class TodoItemController {

    private static final Logger LOGGER = LoggerFactory.getLogger(TodoItemController.class);

    /** 创建时间出参格式化器（yyyy-MM-dd HH:mm:ss） */
    private static final DateTimeFormatter GMT_CREATE_FORMATTER =
            DateTimeFormatter.ofPattern(DateConstants.DEFAULT_DATETIME_PATTERN);

    /** 创建功能下线提示（应急止损开关触发） */
    private static final String CREATE_DISABLED_MSG = "待办创建功能已临时下线";

    private final TodoItemService todoItemService;

    private final TodoProperties todoProperties;

    public TodoItemController(TodoItemService todoItemService, TodoProperties todoProperties) {
        this.todoItemService = todoItemService;
        this.todoProperties = todoProperties;
    }

    /**
     * W01 新增待办事项
     *
     * <p>入参校验由 JSR-303 注解完成（校验失败统一 PARAM_ERROR）；
     * 归属用户取登录态上下文（R04），请求体中的 userId 字段一律忽略。</p>
     *
     * @param request 创建请求（name 必填 1~64 字符，description 选填 ≤512 字符）
     * @return 创建结果（data.id 新事项主键，data.gmtCreate 创建时间）
     */
    @PostMapping("/items")
    public ApiResponse<TodoItemCreateVO> createTodoItem(@Valid @RequestBody TodoItemCreateRequest request) {
        String userId = LoginUserContext.getCurrentUserId();
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("收到新增待办事项请求, userId: {}, nameLength: {}",
                    userId, request.getName() == null ? 0 : request.getName().length());
        }
        if (!todoProperties.isCreateEnabled()) {
            // 应急止损：配置中心动态下线 /api/todo/items（系分 7.3）
            throw new BusinessException(TodoResultCodeEnum.SYSTEM_ERROR.getCode(), CREATE_DISABLED_MSG);
        }
        TodoItemCreateResult result = todoItemService.createTodoItem(request, userId);
        return convertToCreateVO(result);
    }

    /**
     * Service 结果转接口出参（gmtCreate 格式化为 yyyy-MM-dd HH:mm:ss）
     *
     * @param result Service 创建结果
     * @return 接口出参 data
     */
    private TodoItemCreateVO convertToCreateVO(TodoItemCreateResult result) {
        TodoItemCreateVO createVO = new TodoItemCreateVO();
        createVO.setId(result.getId());
        createVO.setGmtCreate(result.getGmtCreate() == null
                ? null : result.getGmtCreate().format(GMT_CREATE_FORMATTER));
        return createVO;
    }
}
