package com.antdigital.todoapp.todo.dao.mapper;

import com.antdigital.todoapp.todo.dao.entity.TodoItemDO;
import org.apache.ibatis.annotations.Mapper;

/**
 * 待办事项数据访问接口（表 todo_item）
 *
 * @author AiWork
 * @date 2026/12/15
 */
@Mapper
public interface TodoItemMapper {

    /**
     * 新增待办事项（INSERT INTO todo_item），自增主键回填至入参对象的 id 字段
     *
     * @param todoItemDO 待办事项数据对象
     * @return 影响行数，正常为 1
     */
    int insert(TodoItemDO todoItemDO);
}
