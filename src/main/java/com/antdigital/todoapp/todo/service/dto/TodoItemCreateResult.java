package com.antdigital.todoapp.todo.service.dto;

import java.time.LocalDateTime;

/**
 * 新增待办事项 Service 层结果（S01 出参）
 *
 * @author AiWork
 * @date 2026/12/15
 */
public class TodoItemCreateResult {

    /** 新建待办事项主键 ID */
    private Long id;

    /** 创建时间 */
    private LocalDateTime gmtCreate;

    public TodoItemCreateResult() {
    }

    public TodoItemCreateResult(Long id, LocalDateTime gmtCreate) {
        this.id = id;
        this.gmtCreate = gmtCreate;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    @Override
    public String toString() {
        return "TodoItemCreateResult{id=" + id + ", gmtCreate=" + gmtCreate + "}";
    }
}
