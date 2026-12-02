package com.liy.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liy.common.RedisConstants;
import com.liy.exception.BusinessException;
import com.liy.mapper.MenuMapper;
import com.liy.utils.PageUtil;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.data.redis.core.RedisTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class CacheControllerTest {
    @Test
    void requiresMonitorMenuAndLimitsResultsToStatistics() {
        MenuMapper menus = mock(MenuMapper.class);
        @SuppressWarnings("unchecked")
        RedisTemplate<String, Object> redis = mock(RedisTemplate.class);
        CacheController monitor = new CacheController(redis, menus);
        try (MockedStatic<StpUtil> session = mockStatic(StpUtil.class)) {
            session.when(StpUtil::getLoginIdAsString).thenReturn("operator");
            assertThatThrownBy(monitor::selectCacheKeysPage).isInstanceOf(BusinessException.class);
            when(menus.hasAssignedComponent("operator", "/monitor/cache")).thenReturn(true);
            assertThatThrownBy(() -> monitor.getValue("unlisted")).isInstanceOf(BusinessException.class);
            assertThatThrownBy(() -> monitor.deleteCache("unlisted")).isInstanceOf(BusinessException.class);
            verifyNoInteractions(redis);

            when(redis.hasKey(RedisConstants.BLOG_VIEWS_COUNT)).thenReturn(true);
            PageUtil.setCurrentPage(new Page<>(Long.MAX_VALUE, 10));
            Page<?> page = (Page<?>) monitor.selectCacheKeysPage().getData();
            assertThat(page.getRecords()).isEmpty();
            assertThat(page.getTotal()).isEqualTo(1);
            verify(redis, never()).keys(any());
        } finally {
            PageUtil.remove();
        }
    }
}
