package com.superdata.common;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

@DisplayName("统一响应结果类测试")
class ResultTest {

    @Nested
    @DisplayName("成功响应测试")
    class SuccessTests {

        @Test
        @DisplayName("无参success方法")
        void success_WithoutData_ShouldReturnSuccessResult() {
            Result<String> result = Result.success();

            assertThat(result.isSuccess()).isTrue();
            assertThat(result.getCode()).isEqualTo(200);
            assertThat(result.getMessage()).isEqualTo("操作成功");
            assertThat(result.getData()).isNull();
        }

        @Test
        @DisplayName("带数据success方法")
        void success_WithData_ShouldReturnSuccessResultWithData() {
            Result<String> result = Result.success("test data");

            assertThat(result.isSuccess()).isTrue();
            assertThat(result.getCode()).isEqualTo(200);
            assertThat(result.getMessage()).isEqualTo("操作成功");
            assertThat(result.getData()).isEqualTo("test data");
        }

        @Test
        @DisplayName("带数据和消息success方法")
        void success_WithDataAndMessage_ShouldReturnSuccessResult() {
            Result<String> result = Result.success("test data", "自定义成功消息");

            assertThat(result.isSuccess()).isTrue();
            assertThat(result.getCode()).isEqualTo(200);
            assertThat(result.getMessage()).isEqualTo("自定义成功消息");
            assertThat(result.getData()).isEqualTo("test data");
        }

        @Test
        @DisplayName("success方法支持泛型")
        void success_WithGenericType_ShouldWorkCorrectly() {
            Result<Integer> intResult = Result.success(123);
            assertThat(intResult.getData()).isEqualTo(123);

            Result<Object> objResult = Result.success(new Object());
            assertThat(objResult.getData()).isNotNull();
        }
    }

    @Nested
    @DisplayName("错误响应测试")
    class ErrorTests {

        @Test
        @DisplayName("带消息error方法 - 默认错误码500")
        void error_WithMessage_ShouldReturnErrorResult() {
            Result<String> result = Result.error("错误消息");

            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getCode()).isEqualTo(500);
            assertThat(result.getMessage()).isEqualTo("错误消息");
            assertThat(result.getData()).isNull();
        }

        @Test
        @DisplayName("带错误码和消息error方法")
        void error_WithCodeAndMessage_ShouldReturnErrorResult() {
            Result<String> result = Result.error(404, "资源不存在");

            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getCode()).isEqualTo(404);
            assertThat(result.getMessage()).isEqualTo("资源不存在");
        }

        @Test
        @DisplayName("unauthorized方法")
        void unauthorized_ShouldReturn401Result() {
            Result<String> result = Result.unauthorized("未授权访问");

            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getCode()).isEqualTo(401);
            assertThat(result.getMessage()).isEqualTo("未授权访问");
        }

        @Test
        @DisplayName("forbidden方法")
        void forbidden_ShouldReturn403Result() {
            Result<String> result = Result.forbidden("禁止访问");

            assertThat(result.isSuccess()).isFalse();
            assertThat(result.getCode()).isEqualTo(403);
            assertThat(result.getMessage()).isEqualTo("禁止访问");
        }

        @Test
        @DisplayName("不同错误码测试")
        void error_WithDifferentCodes_ShouldReturnCorrectCode() {
            Result<?> badRequest = Result.error(400, "请求错误");
            assertThat(badRequest.getCode()).isEqualTo(400);

            Result<?> notFound = Result.error(404, "未找到");
            assertThat(notFound.getCode()).isEqualTo(404);

            Result<?> serverError = Result.error(500, "服务器错误");
            assertThat(serverError.getCode()).isEqualTo(500);
        }
    }
}
