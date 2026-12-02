-- =====================================================
-- release_stock.lua — 号源回滚/释放（幂等，用 Lua 保证不回扣成负数、不超 total）
-- KEYS[1] = stock:schedule:{scheduleId}
-- KEYS[2] = stock:schedule:{scheduleId}:max   （预热时写入 total_num）
-- ARGV[1] = 释放数量（通常为 1）
-- =====================================================
local stock = tonumber(redis.call('GET', KEYS[1]))
if stock == nil then
    return 0
end
local max = tonumber(redis.call('GET', KEYS[2]))
local n = tonumber(ARGV[1])
if max and stock + n > max then
    -- 防止重复释放导致超过总号源
    return redis.call('SET', KEYS[1], max)
end
return redis.call('INCRBY', KEYS[1], n)
