package com.antdigital.todoapp.todo.api.controller;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.constant.DateConstants;
import com.antdigital.todoapp.common.context.LoginUserContext;
import com.antdigital.todoapp.common.exception.BusinessException;
import com.antdigital.todoapp.common.model.ApiResponse;
import com.antdigital.todoapp.todo.api.request.TodoItemCreateRequest;
import com.antdigital.todoapp.todo.api.response.TodoItemCreateVO;
import com.antdigital.todoapp.todo.config.TodoProperties;
import com.antdigital.todoapp.todo.constant.TodoConstants;
import com.antdigital.todoapp.todo.constant.TodoResultCodeEnum;
import com.antdigital.todoapp.todo.service.TodoItemService;
import com.antdigital.todoapp.todo.service.dto.TodoItemCreateResult;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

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

    private final MeterRegistry meterRegistry;

    public TodoItemController(TodoItemService todoItemService, TodoProperties todoProperties,
            MeterRegistry meterRegistry) {
        this.todoItemService = todoItemService;
        this.todoProperties = todoProperties;
        this.meterRegistry = meterRegistry;
    }

    /**
     * W01 新增待办事项
     *
     * <p>入参校验由 JSR-303 注解完成（校验失败统一 PARAM_ERROR）；
     * 归属用户取登录态上下文（R04），请求体中的 userId 字段一律忽略；
     * 入口记录调用量/结果码/耗时指标（系分 6.5/7.1）。</p>
     *
     * @param request 创建请求（name 必填 1~64 字符，description 选填 ≤512 字符）
     * @return 创建结果（data.id 新事项主键，data.gmtCreate 创建时间）
     */
    @PostMapping("/items")
    public ApiResponse<TodoItemCreateVO> createTodoItem(@Valid @RequestBody TodoItemCreateRequest request) {
        long startNanos = System.nanoTime();
        try {
            ApiResponse<TodoItemCreateVO> response = doCreateTodoItem(request);
            recordCreateMetric(CommonResultCodeEnum.OK.getCode(), startNanos);
            return response;
        } catch (BusinessException e) { // 仅指标埋点不改写异常，原样 throw e（业务异常 WARN 日志由公共异常处理器统一记录）
            recordCreateMetric(e.getCode(), startNanos);
            throw e;
        }
    }

    /**
     * 创建业务处理（不含指标埋点）
     *
     * @param request 创建请求
     * @return 创建结果响应
     */
    private ApiResponse<TodoItemCreateVO> doCreateTodoItem(TodoItemCreateRequest request) {
        String userId = LoginUserContext.getCurrentUserId();
        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("收到新增待办事项请求, userId: {}, nameLength: {}",
                    userId, request.getName() == null ? 0 : request.getName().length());
        }
        if (!todoProperties.isCreateEnabled()) {
            // 应急止损：开关关闭后创建入口快速拒绝（开关变更需重启/滚动发布生效，系分 7.3）
            throw new BusinessException(TodoResultCodeEnum.SYSTEM_ERROR.getCode(), CREATE_DISABLED_MSG);
        }
        TodoItemCreateResult result = todoItemService.createTodoItem(request, userId);
        return ApiResponse.success(convertToCreateVO(result));
    }

    /**
     * 记录创建接口指标：调用量（按结果码计数）与处理耗时（系分 6.5/7.1）
     *
     * @param code 处理结果码（成功为 OK，失败为业务错误码）
     * @param startNanos 处理起始时间（纳秒）
     */
    private void recordCreateMetric(String code, long startNanos) {
        meterRegistry.counter(TodoConstants.METRIC_CREATE_REQUEST, TodoConstants.METRIC_TAG_CODE, code)
                .increment();
        meterRegistry.timer(TodoConstants.METRIC_CREATE_REQUEST_DURATION)
                .record(Duration.ofNanos(System.nanoTime() - startNanos));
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
