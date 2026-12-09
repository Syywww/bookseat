-- 批量锁座：所有 key 都空闲才上锁，任何一个被占则整体失败
-- KEYS[1..n] : 座位时段 key，例如 seat:lock:1:2026-12-10#14:00
-- ARGV[1]    : 请求 ID，作为锁的持有者标识，释放时用它校验
-- ARGV[2]    : 过期时间，单位毫秒
-- 返回          1 成功 / 0 已被占用 / -1 参数为空

if #KEYS == 0 then
    return -1
end

-- 第一步：检查全部
for i = 1, #KEYS do
    if redis.call('EXISTS', KEYS[i]) == 1 then
        return 0
    end
end

-- 第二步：全部写入
for i = 1, #KEYS do
    redis.call('SET', KEYS[i], ARGV[1], 'PX', tonumber(ARGV[2]))
end

return 1
