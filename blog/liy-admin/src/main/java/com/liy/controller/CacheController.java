package com.liy.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.liy.common.Constants;
import com.liy.common.RedisConstants;
import com.liy.common.ResponseResult;
import com.liy.common.ResultCode;
import com.liy.exception.BusinessException;
import com.liy.mapper.MenuMapper;
import com.liy.utils.PageUtil;
import com.liy.vo.cache.CacheVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.connection.RedisServerCommands;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/system/cache")
@RequiredArgsConstructor
@Tag(name = "后台缓存监控")
public class CacheController {
    private static final List<String> COUNTERS = List.of(RedisConstants.BLOG_VIEWS_COUNT, RedisConstants.UNIQUE_VISITOR_COUNT);
    private static final List<String> HASHES = List.of(RedisConstants.ARTICLE_LIKE_COUNT, RedisConstants.TAG_CLICK_VOLUME);
    private static final List<String> SERVER_FIELDS = List.of("redis_version", "redis_mode", "tcp_port", "connected_clients",
            "uptime_in_days", "used_memory_human", "used_cpu_user_children", "maxmemory_human", "aof_enabled",
            "rdb_last_bgsave_status", "instantaneous_input_kbps", "instantaneous_output_kbps");

    private final RedisTemplate<String, Object> redisTemplate;
    private final MenuMapper menuMapper;

    private void checkMonitorAccess() {
        String userId = StpUtil.getLoginIdAsString();
        if (!StpUtil.hasRole(Constants.ADMIN_CODE) && !menuMapper.hasAssignedComponent(userId, "/monitor/cache")) {
            throw new BusinessException(ResultCode.NO_PERMISSION);
        }
    }

    private void checkMetricKey(String key) {
        if (!COUNTERS.contains(key) && !HASHES.contains(key)) {
            throw new BusinessException("该缓存不属于可监控的统计项目");
        }
    }

    @GetMapping("/getCacheInfo")
    @Operation(summary = "缓存信息")
    public ResponseResult getCacheInfo() {
        checkMonitorAccess();
        Properties info = redisTemplate.execute((RedisCallback<Properties>) RedisServerCommands::info);
        Properties commandStats = redisTemplate.execute((RedisCallback<Properties>) connection -> connection.info("commandstats"));
        Long dbSize = redisTemplate.execute((RedisCallback<Long>) RedisServerCommands::dbSize);

        Map<String, String> fields = new HashMap<>();
        if (info != null) {
            for (String field : SERVER_FIELDS) {
                if (info.containsKey(field)) {
                    fields.put(field, info.getProperty(field));
                }
            }
        }
        List<Map<String, String>> commands = new ArrayList<>();
        if (commandStats != null) {
            for (String name : commandStats.stringPropertyNames()) {
                String calls = StringUtils.substringBetween(commandStats.getProperty(name), "calls=", ",usec");
                if (calls != null) {
                    commands.add(Map.of("name", StringUtils.removeStart(name, "cmdstat_"), "value", calls));
                }
            }
        }
        return ResponseResult.success(Map.of("info", fields, "dbSize", dbSize == null ? 0 : dbSize, "commandStats", commands));
    }

    @GetMapping("/list")
    @Operation(summary = "可监控的缓存统计项")
    public ResponseResult selectCacheKeysPage() {
        checkMonitorAccess();
        List<String> monitored = new ArrayList<>(COUNTERS);
        monitored.addAll(HASHES);
        monitored.removeIf(key -> !Boolean.TRUE.equals(redisTemplate.hasKey(key)));
        Collections.sort(monitored);
        long current = Math.max(1L, PageUtil.getPageNo());
        long size = Math.max(1L, PageUtil.getPageSize());
        Page<CacheVO> page = new Page<>(current, size, monitored.size());
        long offset = Math.min(current - 1, monitored.size()) * Math.min(size, monitored.size());
        page.setRecords(monitored.stream().skip(offset).limit(size).map(key -> {
            CacheVO item = new CacheVO();
            item.setKey(key);
            return item;
        }).toList());
        return ResponseResult.success(page);
    }

    @GetMapping("/getValue/{key}")
    @Operation(summary = "读取缓存统计值")
    public ResponseResult getValue(@PathVariable String key) {
        checkMonitorAccess();
        checkMetricKey(key);
        Object data = COUNTERS.contains(key) ? redisTemplate.opsForValue().get(key) : redisTemplate.opsForHash().entries(key);
        return ResponseResult.success(data);
    }

    @SaCheckPermission("system:cache:delete")
    @DeleteMapping("/delete/{key}")
    @Operation(summary = "删除缓存统计项")
    public ResponseResult deleteCache(@PathVariable String key) {
        checkMonitorAccess();
        checkMetricKey(key);
        return ResponseResult.success(redisTemplate.delete(key));
    }
}
