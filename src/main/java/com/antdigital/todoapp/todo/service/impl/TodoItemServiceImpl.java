package com.antdigital.todoapp.todo.service.impl;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.constant.DateConstants;
import com.antdigital.todoapp.common.exception.BusinessException;
import com.antdigital.todoapp.todo.api.request.TodoItemCreateRequest;
import com.antdigital.todoapp.todo.constant.TodoConstants;
import com.antdigital.todoapp.todo.constant.TodoResultCodeEnum;
import com.antdigital.todoapp.todo.dao.entity.TodoItemDO;
import com.antdigital.todoapp.todo.dao.mapper.TodoItemMapper;
import com.antdigital.todoapp.todo.service.TodoItemService;
import com.antdigital.todoapp.todo.service.dto.TodoItemCreateResult;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;

/**
 * 待办事项业务服务实现
 *
 * <p>创建为单条 INSERT（同步直插 MySQL），无共享资源竞争，不引入显式事务与锁；
 * 数据库异常统一转 TODO_999，不向前端暴露 SQL 细节。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@Service
public class TodoItemServiceImpl implements TodoItemService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TodoItemServiceImpl.class);

    /** 登录用户标识缺失提示（应用侧兜底，正常由登录态拦截器前置拦截） */
    private static final String USER_ID_MISSING_MSG = "登录用户身份缺失";

    private final TodoItemMapper todoItemMapper;

    public TodoItemServiceImpl(TodoItemMapper todoItemMapper) {
        this.todoItemMapper = todoItemMapper;
    }

    @Override
    public TodoItemCreateResult createTodoItem(TodoItemCreateRequest request, String userId) {
        validateCreateParams(request, userId);
        logCreateRequest(request, userId);

        TodoItemDO todoItemDO = buildTodoItemDO(request, userId);
        try {
            int affectedRows = todoItemMapper.insert(todoItemDO);
            if (affectedRows != TodoConstants.INSERT_SUCCESS_ROWS) {
                LOGGER.error("插入待办事项影响行数异常, affectedRows: {}, userId: {}", affectedRows, userId);
                throw new BusinessException(TodoResultCodeEnum.SYSTEM_ERROR.getCode(),
                        TodoResultCodeEnum.SYSTEM_ERROR.getMsg());
            }
        } catch (DataAccessException e) {
            // 数据库连接失败/超时等统一转 TODO_999，记录 ERROR 堆栈（不含 SQL 明文参数）
            LOGGER.error("插入待办事项失败, userId: {}, nameLength: {}, errorMessage: {}",
                    userId, request.getName().length(), e.getMessage(), e);
            throw new BusinessException(TodoResultCodeEnum.SYSTEM_ERROR.getCode(),
                    TodoResultCodeEnum.SYSTEM_ERROR.getMsg());
        }

        if (LOGGER.isInfoEnabled()) {
            LOGGER.info("创建待办事项成功, todoItemId: {}, userId: {}", todoItemDO.getId(), userId);
        }
        return new TodoItemCreateResult(todoItemDO.getId(), todoItemDO.getGmtCreate());
    }

    /**
     * 业务规则校验（Service 层兜底；Controller 层已有 JSR-303 前置校验）
     *
     * @param request 创建请求
     * @param userId  归属用户标识
     */
    private void validateCreateParams(TodoItemCreateRequest request, String userId) {
        // R01：名称必填，去首尾空白后长度 ≥ 1
        if (request == null || request.getName() == null || request.getName().isBlank()) {
            throw new BusinessException(TodoResultCodeEnum.NAME_BLANK.getCode(),
                    TodoResultCodeEnum.NAME_BLANK.getMsg());
        }
        // R02：名称长度 ≤ 64
        if (request.getName().length() > TodoConstants.NAME_MAX_LENGTH) {
            throw new BusinessException(TodoResultCodeEnum.NAME_TOO_LONG.getCode(),
                    TodoResultCodeEnum.NAME_TOO_LONG.getMsg());
        }
        // R03：描述选填，长度 ≤ 512
        if (request.getDescription() != null
                && request.getDescription().length() > TodoConstants.DESCRIPTION_MAX_LENGTH) {
            throw new BusinessException(TodoResultCodeEnum.DESCRIPTION_TOO_LONG.getCode(),
                    TodoResultCodeEnum.DESCRIPTION_TOO_LONG.getMsg());
        }
        // R04 应用侧兜底：归属用户标识必须来自登录态
        if (userId == null || userId.isBlank()) {
            throw new BusinessException(CommonResultCodeEnum.PARAM_ERROR.getCode(), USER_ID_MISSING_MSG);
        }
    }

    private void logCreateRequest(TodoItemCreateRequest request, String userId) {
        if (LOGGER.isInfoEnabled()) {
            // 日志脱敏：不落 description 全文，仅输出长度与前 16 字符摘要（系分 6.4.3.2）
            LOGGER.info("创建待办事项入参, userId: {}, nameLength: {}, descriptionLength: {}, descriptionSummary: {}",
                    userId,
                    request.getName().length(),
                    request.getDescription() == null ? 0 : request.getDescription().length(),
                    buildDescriptionSummary(request.getDescription()));
        }
    }

    private TodoItemDO buildTodoItemDO(TodoItemCreateRequest request, String userId) {
        // 显式固定业务时区，与 JDBC serverTimezone=Asia/Shanghai 对齐，避免容器 JVM 默认时区（如 UTC）导致落库时间偏移
        LocalDateTime now = LocalDateTime.now(DateConstants.DEFAULT_ZONE_ID);
        TodoItemDO todoItemDO = new TodoItemDO();
        todoItemDO.setName(request.getName());
        todoItemDO.setDescription(request.getDescription());
        todoItemDO.setUserId(userId);
        // 本期仅创建，逻辑删除标记恒为 false（is_deleted 为后续删除功能预留语义位）
        todoItemDO.setDeleted(Boolean.FALSE);
        todoItemDO.setGmtCreate(now);
        todoItemDO.setGmtModified(now);
        return todoItemDO;
    }

    /**
     * 构建事项描述日志摘要（前 16 字符）
     *
     * @param description 事项描述
     * @return 摘要；描述为 null 时返回 null
     */
    private static String buildDescriptionSummary(String description) {
        if (description == null) {
            return null;
        }
        if (description.length() <= TodoConstants.DESCRIPTION_LOG_SUMMARY_LENGTH) {
            return description;
        }
        return description.substring(0, TodoConstants.DESCRIPTION_LOG_SUMMARY_LENGTH);
    }
}
