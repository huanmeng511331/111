package com.antdigital.todoapp.todo.service;

import com.antdigital.todoapp.todo.api.request.TodoItemCreateRequest;
import com.antdigital.todoapp.todo.service.dto.TodoItemCreateResult;

/**
 * 待办事项业务服务
 *
 * @author AiWork
 * @date 2026/12/15
 */
public interface TodoItemService {

    /**
     * 创建待办事项（S01）
     *
     * <p>业务规则：R01 名称必填且去首尾空白后长度 ≥ 1；R02 名称长度 ≤ 64；
     * R03 描述长度 ≤ 512（选填）；R04 归属用户取服务端登录态，禁止取请求体。</p>
     *
     * @param request 创建请求（事项名称与描述）
     * @param userId  归属用户标识，来自服务端登录态
     * @return 创建结果，含新事项主键 ID 与创建时间
     * @throws com.antdigital.todoapp.common.exception.BusinessException
     *         名称缺失（TODO_001）、名称超长（TODO_002）、描述超长（TODO_003）、
     *         数据库异常或系统错误（TODO_999）、登录用户缺失（PARAM_ERROR）时抛出
     */
    TodoItemCreateResult createTodoItem(TodoItemCreateRequest request, String userId);
}
