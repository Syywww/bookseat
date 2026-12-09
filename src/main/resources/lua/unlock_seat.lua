-- 释放锁：只有持有者本人才能删，避免误删别人后来加的锁
-- KEYS[1] : 单个座位时段 key
-- ARGV[1] : 请求 ID
-- 返回     1 已删除 / 0 不是自己的锁或 key 不存在

local owner = redis.call('GET', KEYS[1])

if owner and owner == ARGV[1] then
    return redis.call('DEL', KEYS[1])
end

return 0
