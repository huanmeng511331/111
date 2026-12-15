package com.antdigital.todoapp.todo.service.impl;

import com.antdigital.todoapp.common.constant.CommonResultCodeEnum;
import com.antdigital.todoapp.common.exception.BusinessException;
import com.antdigital.todoapp.todo.api.request.TodoItemCreateRequest;
import com.antdigital.todoapp.todo.constant.TodoConstants;
import com.antdigital.todoapp.todo.constant.TodoResultCodeEnum;
import com.antdigital.todoapp.todo.dao.entity.TodoItemDO;
import com.antdigital.todoapp.todo.dao.mapper.TodoItemMapper;
import com.antdigital.todoapp.todo.service.dto.TodoItemCreateResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowableOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * {@link TodoItemServiceImpl} 单元测试
 *
 * <p>覆盖场景：正常路径、边界值（长度上限/选填为空）、参数校验（R01~R04）、异常路径（数据库异常、影响行数异常）。</p>
 *
 * @author AiWork
 * @date 2026/12/15
 */
@ExtendWith(MockitoExtension.class)
class TodoItemServiceImplTest {

    @Mock
    private TodoItemMapper todoItemMapper;

    @InjectMocks
    private TodoItemServiceImpl todoItemService;

    // ==================== createTodoItem 测试 ====================

    @Test
    void should_returnResult_when_requestIsValid() {
        // Arrange (Given)
        TodoItemCreateRequest request = buildRequest("写周报", "本周五 18:00 前提交");
        doAnswer(invocation -> {
            TodoItemDO itemDO = invocation.getArgument(0);
            itemDO.setId(10001L);
            return 1;
        }).when(todoItemMapper).insert(any(TodoItemDO.class));

        // Act (When)
        TodoItemCreateResult result = todoItemService.createTodoItem(request, "u0001");

        // Assert (Then)
        assertThat(result).isNotNull();
        assertThat(result.getId()).isEqualTo(10001L);
        assertThat(result.getGmtCreate()).isNotNull();
        ArgumentCaptor<TodoItemDO> todoItemCaptor = ArgumentCaptor.forClass(TodoItemDO.class);
        verify(todoItemMapper, times(1)).insert(todoItemCaptor.capture());
        TodoItemDO inserted = todoItemCaptor.getValue();
        assertThat(inserted.getName()).isEqualTo("写周报");
        assertThat(inserted.getDescription()).isEqualTo("本周五 18:00 前提交");
        assertThat(inserted.getUserId()).isEqualTo("u0001");
        assertThat(inserted.getDeleted()).isFalse();
        assertThat(inserted.getGmtCreate()).isNotNull();
        assertThat(inserted.getGmtModified()).isEqualTo(inserted.getGmtCreate());
    }

    @Test
    void should_returnResult_when_nameIsExactly64AndDescriptionIsNull() {
        // Arrange
        TodoItemCreateRequest request = buildRequest("a".repeat(TodoConstants.NAME_MAX_LENGTH), null);
        doAnswer(invocation -> {
            TodoItemDO itemDO = invocation.getArgument(0);
            itemDO.setId(10002L);
            return 1;
        }).when(todoItemMapper).insert(any(TodoItemDO.class));

        // Act
        TodoItemCreateResult result = todoItemService.createTodoItem(request, "u0001");

        // Assert
        assertThat(result.getId()).isEqualTo(10002L);
        ArgumentCaptor<TodoItemDO> todoItemCaptor = ArgumentCaptor.forClass(TodoItemDO.class);
        verify(todoItemMapper).insert(todoItemCaptor.capture());
        assertThat(todoItemCaptor.getValue().getDescription()).isNull();
        assertThat(todoItemCaptor.getValue().getDeleted()).isFalse();
    }

    @Test
    void should_returnResult_when_descriptionIsExactly512() {
        // Arrange
        TodoItemCreateRequest request = buildRequest("写周报", "a".repeat(TodoConstants.DESCRIPTION_MAX_LENGTH));
        doAnswer(invocation -> {
            TodoItemDO itemDO = invocation.getArgument(0);
            itemDO.setId(10003L);
            return 1;
        }).when(todoItemMapper).insert(any(TodoItemDO.class));

        // Act
        TodoItemCreateResult result = todoItemService.createTodoItem(request, "u0001");

        // Assert
        assertThat(result.getId()).isEqualTo(10003L);
        ArgumentCaptor<TodoItemDO> todoItemCaptor = ArgumentCaptor.forClass(TodoItemDO.class);
        verify(todoItemMapper).insert(todoItemCaptor.capture());
        assertThat(todoItemCaptor.getValue().getDescription())
                .hasSize(TodoConstants.DESCRIPTION_MAX_LENGTH);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t\n"})
    void should_throwTodo001_when_nameIsBlank(String invalidName) {
        // Arrange
        TodoItemCreateRequest request = buildRequest(invalidName, null);

        // Act
        BusinessException exception = catchThrowableOfType(
                () -> todoItemService.createTodoItem(request, "u0001"), BusinessException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getCode()).isEqualTo(TodoResultCodeEnum.NAME_BLANK.getCode());
        assertThat(exception.getMsg()).isEqualTo(TodoResultCodeEnum.NAME_BLANK.getMsg());
        verifyNoInteractions(todoItemMapper);
    }

    @Test
    void should_throwTodo002_when_nameExceeds64() {
        // Arrange
        TodoItemCreateRequest request = buildRequest("a".repeat(TodoConstants.NAME_MAX_LENGTH + 1), null);

        // Act
        BusinessException exception = catchThrowableOfType(
                () -> todoItemService.createTodoItem(request, "u0001"), BusinessException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getCode()).isEqualTo(TodoResultCodeEnum.NAME_TOO_LONG.getCode());
        verifyNoInteractions(todoItemMapper);
    }

    @Test
    void should_throwTodo003_when_descriptionExceeds512() {
        // Arrange
        TodoItemCreateRequest request = buildRequest("写周报", "a".repeat(TodoConstants.DESCRIPTION_MAX_LENGTH + 1));

        // Act
        BusinessException exception = catchThrowableOfType(
                () -> todoItemService.createTodoItem(request, "u0001"), BusinessException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getCode()).isEqualTo(TodoResultCodeEnum.DESCRIPTION_TOO_LONG.getCode());
        verifyNoInteractions(todoItemMapper);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {" "})
    void should_throwParamError_when_userIdIsBlank(String invalidUserId) {
        // Arrange
        TodoItemCreateRequest request = buildRequest("写周报", null);

        // Act
        BusinessException exception = catchThrowableOfType(
                () -> todoItemService.createTodoItem(request, invalidUserId), BusinessException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getCode()).isEqualTo(CommonResultCodeEnum.PARAM_ERROR.getCode());
        verifyNoInteractions(todoItemMapper);
    }

    @Test
    void should_throwTodo999_when_insertThrowsDataAccessException() {
        // Arrange
        TodoItemCreateRequest request = buildRequest("写周报", null);
        doThrow(new DataAccessResourceFailureException("db unavailable"))
                .when(todoItemMapper).insert(any(TodoItemDO.class));

        // Act
        BusinessException exception = catchThrowableOfType(
                () -> todoItemService.createTodoItem(request, "u0001"), BusinessException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getCode()).isEqualTo(TodoResultCodeEnum.SYSTEM_ERROR.getCode());
        verify(todoItemMapper, times(1)).insert(any(TodoItemDO.class));
    }

    @Test
    void should_throwTodo999_when_insertAffectsNoRow() {
        // Arrange
        TodoItemCreateRequest request = buildRequest("写周报", null);
        doReturn(0).when(todoItemMapper).insert(any(TodoItemDO.class));

        // Act
        BusinessException exception = catchThrowableOfType(
                () -> todoItemService.createTodoItem(request, "u0001"), BusinessException.class);

        // Assert
        assertThat(exception).isNotNull();
        assertThat(exception.getCode()).isEqualTo(TodoResultCodeEnum.SYSTEM_ERROR.getCode());
        verify(todoItemMapper, times(1)).insert(any(TodoItemDO.class));
    }

    /**
     * 构造创建请求
     *
     * @param name        事项名称
     * @param description 事项描述
     * @return 创建请求对象
     */
    private TodoItemCreateRequest buildRequest(String name, String description) {
        TodoItemCreateRequest request = new TodoItemCreateRequest();
        request.setName(name);
        request.setDescription(description);
        return request;
    }
}
