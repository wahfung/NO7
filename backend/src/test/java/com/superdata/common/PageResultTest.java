package com.superdata.common;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.assertj.core.api.Assertions.*;

@DisplayName("分页结果类测试")
class PageResultTest {

    @Nested
    @DisplayName("静态工厂方法测试")
    class OfTests {

        @Test
        @DisplayName("of方法 - 正常分页数据")
        void of_WithNormalPage_ShouldReturnPageResult() {
            Page<String> page = new Page<>(1, 10);
            page.setRecords(Arrays.asList("a", "b", "c"));
            page.setTotal(3L);
            page.setPages(1L);

            PageResult<String> result = PageResult.of(page);

            assertThat(result.getRecords()).hasSize(3);
            assertThat(result.getTotal()).isEqualTo(3L);
            assertThat(result.getCurrent()).isEqualTo(1L);
            assertThat(result.getPages()).isEqualTo(1L);
            assertThat(result.getSize()).isEqualTo(10L);
        }

        @Test
        @DisplayName("of方法 - 空数据")
        void of_WithEmptyPage_ShouldReturnEmptyPageResult() {
            Page<String> page = new Page<>(1, 10);
            page.setRecords(Collections.emptyList());
            page.setTotal(0L);
            page.setPages(0L);

            PageResult<String> result = PageResult.of(page);

            assertThat(result.getRecords()).isEmpty();
            assertThat(result.getTotal()).isEqualTo(0L);
            assertThat(result.getCurrent()).isEqualTo(1L);
        }

        @Test
        @DisplayName("of方法 - 多页数据")
        void of_WithMultiPage_ShouldReturnCorrectPageInfo() {
            Page<String> page = new Page<>(3, 10);
            page.setRecords(Arrays.asList("record1", "record2"));
            page.setTotal(25L);
            page.setPages(3L);

            PageResult<String> result = PageResult.of(page);

            assertThat(result.getRecords()).hasSize(2);
            assertThat(result.getTotal()).isEqualTo(25L);
            assertThat(result.getCurrent()).isEqualTo(3L);
            assertThat(result.getPages()).isEqualTo(3L);
            assertThat(result.getSize()).isEqualTo(10L);
        }

        @Test
        @DisplayName("of方法 - 泛型测试")
        void of_WithGenericType_ShouldWorkCorrectly() {
            Page<Integer> intPage = new Page<>(1, 20);
            intPage.setRecords(Arrays.asList(1, 2, 3));
            intPage.setTotal(3L);

            PageResult<Integer> intResult = PageResult.of(intPage);
            assertThat(intResult.getRecords()).containsExactly(1, 2, 3);

            Page<User> userPage = new Page<>(1, 10);
            User user = new User();
            user.setId(1L);
            user.setUsername("test");
            userPage.setRecords(Collections.singletonList(user));
            userPage.setTotal(1L);

            PageResult<User> userResult = PageResult.of(userPage);
            assertThat(userResult.getRecords()).hasSize(1);
            assertThat(userResult.getRecords().get(0).getUsername()).isEqualTo("test");
        }
    }

    static class User {
        private Long id;
        private String username;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }
    }
}
