package com.liy.im;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SocketTickets {
    private static final String PREFIX = "liy:im:ticket:";
    // 兼容 Redis 6.0，读取与删除必须原子完成。
    private static final DefaultRedisScript<String> CONSUME = new DefaultRedisScript<>(
            "local v = redis.call('GET', KEYS[1]); redis.call('DEL', KEYS[1]); return v", String.class);
    private final StringRedisTemplate redis;

    public String issue(String userId) {
        String ticket = UUID.randomUUID().toString();
        redis.opsForValue().set(PREFIX + ticket, userId, Duration.ofSeconds(30));
        return ticket;
    }

    public String consume(String ticket) {
        if (ticket == null || ticket.length() != 36) return null;
        return redis.execute(CONSUME, List.of(PREFIX + ticket));
    }
}
