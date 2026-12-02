package com.liy.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liy.config.satoken.OnlineUser;
import com.liy.service.RedisService;
import com.liy.utils.PageUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import com.liy.config.FileConfig;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OnlineUsersTest {
    private final RedisService redis = mock(RedisService.class);
    private final UserServiceImpl users = new UserServiceImpl(null, redis, mock(FileConfig.class));

    @AfterEach
    void clearPage() {
        PageUtil.remove();
    }

    @Test
    void filtersActiveUsersBeforePaginatingAndAcceptsAnExpiredKey() {
        List<String> keys = List.of("key1", "key2", "expired", "key3");
        when(redis.keys(anyString())).thenReturn(keys);
        when(redis.getCacheObjects(keys)).thenReturn(Arrays.asList(
                "{\"nickname\":\"Alice\",\"tokenValue\":\"a\"}",
                "{\"nickname\":\"Bob\",\"tokenValue\":\"b\"}", null,
                "{\"nickname\":\"Alison\",\"tokenValue\":\"c\"}"));

        PageUtil.setCurrentPage(new Page<>(2, 1));
        Map<?, ?> page = (Map<?, ?>) users.listOnlineUsers(" ALI ").getData();
        assertThat(page.get("total")).isEqualTo(2);
        List<?> records = (List<?>) page.get("records");
        assertThat(records).hasSize(1);
        assertThat(((OnlineUser) records.get(0)).getNickname()).isEqualTo("Alison");

        assertThat(((OnlineUser) records.get(0)).getTokenValue()).hasSize(64);

        PageUtil.setCurrentPage(new Page<>(Long.MAX_VALUE, Long.MAX_VALUE));
        page = (Map<?, ?>) users.listOnlineUsers("").getData();
        assertThat(page.get("total")).isEqualTo(3);
        assertThat((List<?>) page.get("records")).isEmpty();
    }
}
