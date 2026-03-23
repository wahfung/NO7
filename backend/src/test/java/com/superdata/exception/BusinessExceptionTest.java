package com.superdata.exception;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("业务异常测试")
class BusinessExceptionTest {

    @Nested
    @DisplayName("构造方法测试")
    class ConstructorTests {

        @Test
        @DisplayName("带消息构造函数 - 默认错误码500")
        void constructor_WithMessage_ShouldSetDefaultCode() {
            BusinessException exception = new BusinessException("测试异常");

            assertThat(exception.getMessage()).isEqualTo("测试异常");
            assertThat(exception.getCode()).isEqualTo(500);
        }

        @Test
        @DisplayName("带错误码和消息构造函数")
        void constructor_WithCodeAndMessage_ShouldSetCodeAndMessage() {
            BusinessException exception = new BusinessException(401, "未授权");

            assertThat(exception.getMessage()).isEqualTo("未授权");
            assertThat(exception.getCode()).isEqualTo(401);
        }

        @Test
        @DisplayName("不同错误码测试")
        void constructor_WithDifferentCodes_ShouldSetCorrectCode() {
            BusinessException notFound = new BusinessException(404, "资源不存在");
            assertThat(notFound.getCode()).isEqualTo(404);

            BusinessException badRequest = new BusinessException(400, "请求错误");
            assertThat(badRequest.getCode()).isEqualTo(400);

            BusinessException serverError = new BusinessException(500, "服务器错误");
            assertThat(serverError.getCode()).isEqualTo(500);
        }
    }
}
