package com.antdigital.todoapp.todo.api.response;

/**
 * 新增待办事项响应数据（W01 出参 data）
 *
 * @author AiWork
 * @date 2026/12/15
 */
public class TodoItemCreateVO {

    /** 新建待办事项主键 ID */
    private Long id;

    /** 创建时间，格式 yyyy-MM-dd HH:mm:ss */
    private String gmtCreate;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(String gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    @Override
    public String toString() {
        return "TodoItemCreateVO{id=" + id + ", gmtCreate='" + gmtCreate + "'}";
    }
}
