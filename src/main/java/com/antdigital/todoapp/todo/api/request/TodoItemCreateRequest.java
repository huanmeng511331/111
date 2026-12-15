package com.antdigital.todoapp.todo.api.request;

import com.antdigital.todoapp.todo.constant.TodoConstants;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 新增待办事项请求对象（W01 入参）
 *
 * <p>归属用户标识由登录态注入，请求体中的 userId 字段一律忽略（R04）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class TodoItemCreateRequest {

    /** 事项名称，1~64 字符，不允许纯空白 */
    @NotBlank(message = "事项名称不能为空")
    @Size(max = TodoConstants.NAME_MAX_LENGTH, message = "事项名称不能超过64字符")
    private String name;

    /** 事项描述，选填，0~512 字符 */
    @Size(max = TodoConstants.DESCRIPTION_MAX_LENGTH, message = "事项描述不能超过512字符")
    private String description;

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

    @Override
    public String toString() {
        // 日志脱敏：description 仅输出长度与前 16 字符摘要，不落全文（系分 6.4.3.2）
        String descriptionSummary = description == null ? null
                : (description.length() <= TodoConstants.DESCRIPTION_LOG_SUMMARY_LENGTH
                ? description : description.substring(0, TodoConstants.DESCRIPTION_LOG_SUMMARY_LENGTH));
        return "TodoItemCreateRequest{name='" + name + "', descriptionLength="
                + (description == null ? 0 : description.length())
                + ", descriptionSummary='" + descriptionSummary + "'}";
    }
}
