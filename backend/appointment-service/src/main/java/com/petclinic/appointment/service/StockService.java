package com.petclinic.appointment.service;

import com.petclinic.common.error.BizException;
import com.petclinic.common.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.scripting.support.ResourceScriptSource;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.util.List;

/**
 * 号源库存服务 —— 防超卖第 1 层：Redis Lua 原子扣减。
 *
 * <p>关键点（对齐落地方案 4.4）：整个 Lua 脚本在 Redis 单线程内执行，天然原子，
 * 无需额外分布式锁。返回值约定：</p>
 * <ul>
 *   <li>&gt;= 0：扣减成功后的剩余量</li>
 *   <li>-1：库存不足（约满）</li>
 *   <li>-2：库存未预热（key 不存在）</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {

    private static final String STOCK_KEY_PREFIX = "stock:schedule:";
    private static final String STOCK_MAX_KEY_SUFFIX = ":max";

    private final StringRedisTemplate redisTemplate;

    private DefaultRedisScript<Long> lockStockScript;
    private DefaultRedisScript<Long> releaseStockScript;

    @PostConstruct
    public void init() {
        lockStockScript = new DefaultRedisScript<>();
        lockStockScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/lock_stock.lua")));
        lockStockScript.setResultType(Long.class);

        releaseStockScript = new DefaultRedisScript<>();
        releaseStockScript.setScriptSource(new ResourceScriptSource(new ClassPathResource("lua/release_stock.lua")));
        releaseStockScript.setResultType(Long.class);
    }

    /**
     * 预热库存：排班生成时写入 stock:schedule:{id} = total_num。
     * TTL 设为排班结束时间 + 1 天。
     */
    public void warmUp(Long scheduleId, int totalNum, Duration ttl) {
        String key = STOCK_KEY_PREFIX + scheduleId;
        redisTemplate.opsForValue().set(key, String.valueOf(totalNum), ttl);
        redisTemplate.opsForValue().set(key + STOCK_MAX_KEY_SUFFIX, String.valueOf(totalNum), ttl);
        log.info("号源预热 scheduleId={} total={}", scheduleId, totalNum);
    }

    /**
     * 原子扣减号源。返回扣减后的剩余量；库存不足或未预热时抛业务异常。
     */
    public long tryDeduct(Long scheduleId, int count) {
        String key = STOCK_KEY_PREFIX + scheduleId;
        Long result = redisTemplate.execute(lockStockScript, List.of(key), String.valueOf(count));
        if (result == null || result == -2L) {
            // 未预热：此处仅抛异常，实际重建逻辑由排班事件消费者负责（warmUp）
            throw new BizException(ErrorCode.STOCK_NOT_READY);
        }
        if (result == -1L) {
            throw new BizException(ErrorCode.SOLD_OUT);
        }
        return result;
    }

    /**
     * 释放号源（DB 落库失败回滚 / 超时未支付释放）。幂等，用 Lua 防止回超。
     */
    public void release(Long scheduleId, int count) {
        String key = STOCK_KEY_PREFIX + scheduleId;
        redisTemplate.execute(releaseStockScript,
                List.of(key, key + STOCK_MAX_KEY_SUFFIX),
                String.valueOf(count));
    }
}
