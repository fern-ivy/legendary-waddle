-- =====================================================
-- lock_stock.lua — 号源原子扣减
-- KEYS[1] = stock:schedule:{scheduleId}
-- ARGV[1] = 扣减数量（通常为 1）
-- 返回值：
--   >= 0    扣减成功后的剩余量
--   -1      库存不足（已约满）
--   -2      库存未预热（key 不存在）
-- 整个脚本在 Redis 单线程内执行，天然原子，无需额外分布式锁。
-- =====================================================
local stock = tonumber(redis.call('GET', KEYS[1]))
if stock == nil then
    return -2
end
local need = tonumber(ARGV[1])
if stock < need then
    return -1
end
return redis.call('DECRBY', KEYS[1], need)
