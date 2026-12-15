package com.antdigital.todoapp.todo.dao.entity;

import java.time.LocalDateTime;

/**
 * 待办事项数据对象，对应表 todo_item
 *
 * <p>布尔属性不加 is 前缀（对应表字段 is_deleted）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
public class TodoItemDO {

    /** 主键 ID（自增） */
    private Long id;

    /** 事项名称 */
    private String name;

    /** 事项描述（选填） */
    private String description;

    /** 归属用户标识（来自登录态） */
    private String userId;

    /** 逻辑删除标记：false-未删除，true-已删除（对应表字段 is_deleted，本期仅创建恒为 false） */
    private Boolean deleted;

    /** 创建时间 */
    private LocalDateTime gmtCreate;

    /** 修改时间 */
    private LocalDateTime gmtModified;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public Boolean getDeleted() {
        return deleted;
    }

    public void setDeleted(Boolean deleted) {
        this.deleted = deleted;
    }

    public LocalDateTime getGmtCreate() {
        return gmtCreate;
    }

    public void setGmtCreate(LocalDateTime gmtCreate) {
        this.gmtCreate = gmtCreate;
    }

    public LocalDateTime getGmtModified() {
        return gmtModified;
    }

    public void setGmtModified(LocalDateTime gmtModified) {
        this.gmtModified = gmtModified;
    }

    @Override
    public String toString() {
        // 日志脱敏：description 仅输出长度，不落全文（系分 6.4.3.2）
        return "TodoItemDO{id=" + id + ", name='" + name + "', descriptionLength="
                + (description == null ? 0 : description.length()) + ", userId='" + userId
                + "', deleted=" + deleted + ", gmtCreate=" + gmtCreate + ", gmtModified=" + gmtModified + "}";
    }
}
