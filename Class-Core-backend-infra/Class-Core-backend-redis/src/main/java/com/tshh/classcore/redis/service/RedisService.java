package com.tshh.classcore.redis.service;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * Redis 工具类，封装 Redis 五大基本数据类型及通用 Key 操作。
 */
@Component
public class RedisService {

    private final RedisTemplate<String, Object> redisTemplate;

    public RedisService(RedisTemplate<String, Object> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    /* ====================== Key 相关操作 ====================== */

    /** 判断 key 是否存在 */
    public Boolean hasKey(String key) {
        return redisTemplate.hasKey(key);
    }

    /** 删除单个或多个 key */
    public Long delete(String... keys) {
        if (keys == null || keys.length == 0) {
            return 0L;
        }
        if (keys.length == 1) {
            Boolean result = redisTemplate.delete(keys[0]);
            return Boolean.TRUE.equals(result) ? 1L : 0L;
        }
        return redisTemplate.delete(List.of(keys));
    }

    /** 设置 key 的过期时间（秒） */
    public Boolean expire(String key, long seconds) {
        return redisTemplate.expire(key, seconds, TimeUnit.SECONDS);
    }

    /** 获取 key 的过期时间（秒），-1 表示永不过期，-2 表示不存在 */
    public Long getExpire(String key) {
        return redisTemplate.getExpire(key, TimeUnit.SECONDS);
    }

    /** 查询所有 key */
    public Set<String> keys(String pattern) {
        return redisTemplate.keys(pattern);
    }

    /* ====================== String 相关操作 ====================== */

    /** 设置字符串值 */
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
    }

    /** 设置字符串值并指定过期时间（秒） */
    public void set(String key, Object value, long seconds) {
        redisTemplate.opsForValue().set(key, value, seconds, TimeUnit.SECONDS);
    }

    /** 仅当 key 不存在时设置值 */
    public Boolean setIfAbsent(String key, Object value) {
        return redisTemplate.opsForValue().setIfAbsent(key, value);
    }

    /** 仅当 key 存在时设置值 */
    public Boolean setIfPresent(String key, Object value) {
        return redisTemplate.opsForValue().setIfPresent(key, value);
    }

    /** 获取字符串值 */
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /** 自增 1 */
    public Long increment(String key) {
        return redisTemplate.opsForValue().increment(key);
    }

    /** 按指定步长自增 */
    public Long increment(String key, long delta) {
        return redisTemplate.opsForValue().increment(key, delta);
    }

    /* ====================== Hash 相关操作 ====================== */

    /** 向 Hash 中设置一个 field-value */
    public void hSet(String key, String field, Object value) {
        redisTemplate.opsForHash().put(key, field, value);
    }

    /** 批量向 Hash 中设置 field-value */
    public void hSetAll(String key, Map<String, Object> map) {
        redisTemplate.opsForHash().putAll(key, map);
    }

    /** 获取 Hash 中指定 field 的值 */
    public Object hGet(String key, String field) {
        return redisTemplate.opsForHash().get(key, field);
    }

    /** 获取 Hash 中所有 field-value */
    public Map<Object, Object> hGetAll(String key) {
        return redisTemplate.opsForHash().entries(key);
    }

    /** 删除 Hash 中指定的 field，可删除多个 */
    public Long hDelete(String key, Object... fields) {
        return redisTemplate.opsForHash().delete(key, fields);
    }

    /** 判断 Hash 中是否存在指定 field */
    public Boolean hHasKey(String key, String field) {
        return redisTemplate.opsForHash().hasKey(key, field);
    }

    /* ====================== List 相关操作 ====================== */

    /** 从左侧插入一个元素 */
    public Long lPush(String key, Object value) {
        return redisTemplate.opsForList().leftPush(key, value);
    }

    /** 从左侧批量插入元素 */
    public Long lPushAll(String key, Object... values) {
        return redisTemplate.opsForList().leftPushAll(key, values);
    }

    /** 从右侧插入一个元素 */
    public Long rPush(String key, Object value) {
        return redisTemplate.opsForList().rightPush(key, value);
    }

    /** 从右侧批量插入元素 */
    public Long rPushAll(String key, Object... values) {
        return redisTemplate.opsForList().rightPushAll(key, values);
    }

    /** 获取 List 指定范围元素，start=0, end=-1 表示全部 */
    public List<Object> lRange(String key, long start, long end) {
        return redisTemplate.opsForList().range(key, start, end);
    }

    /** 从左侧弹出一个元素 */
    public Object lPop(String key) {
        return redisTemplate.opsForList().leftPop(key);
    }

    /** 从右侧弹出一个元素 */
    public Object rPop(String key) {
        return redisTemplate.opsForList().rightPop(key);
    }

    /** 获取 List 的长度 */
    public Long lSize(String key) {
        return redisTemplate.opsForList().size(key);
    }

    /* ====================== Set 相关操作 ====================== */

    /** 向 Set 中添加元素 */
    public Long sAdd(String key, Object... values) {
        return redisTemplate.opsForSet().add(key, values);
    }

    /** 获取 Set 中所有元素 */
    public Set<Object> sMembers(String key) {
        return redisTemplate.opsForSet().members(key);
    }

    /** 判断元素是否在 Set 中 */
    public Boolean sIsMember(String key, Object value) {
        return redisTemplate.opsForSet().isMember(key, value);
    }

    /** 获取 Set 的大小 */
    public Long sSize(String key) {
        return redisTemplate.opsForSet().size(key);
    }

    /** 求交集 */
    public Set<Object> sIntersect(String... keys) {
        if (keys == null || keys.length == 0) {
            return Set.of();
        }
        return redisTemplate.opsForSet().intersect(keys[0], List.of(keys).subList(1, keys.length));
    }

    /** 求并集 */
    public Set<Object> sUnion(String... keys) {
        if (keys == null || keys.length == 0) {
            return Set.of();
        }
        return redisTemplate.opsForSet().union(keys[0], List.of(keys).subList(1, keys.length));
    }

    /** 求差集 */
    public Set<Object> sDifference(String... keys) {
        if (keys == null || keys.length == 0) {
            return Set.of();
        }
        return redisTemplate.opsForSet().difference(keys[0], List.of(keys).subList(1, keys.length));
    }

    /** 随机返回一个元素 */
    public Object sRandomMember(String key) {
        return redisTemplate.opsForSet().randomMember(key);
    }

    /* ====================== ZSet 相关操作 ====================== */

    /** 向 ZSet 中添加元素及分数 */
    public Boolean zAdd(String key, Object value, double score) {
        return redisTemplate.opsForZSet().add(key, value, score);
    }

    /** 批量向 ZSet 中添加元素 */
    public Long zAdd(String key, Set<ZSetOperations.TypedTuple<Object>> tuples) {
        return redisTemplate.opsForZSet().add(key, tuples);
    }

    /** 按索引范围获取元素（升序） */
    public Set<Object> zRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().range(key, start, end);
    }

    /** 按分数范围获取元素，带分数 */
    public Set<ZSetOperations.TypedTuple<Object>> zRangeByScoreWithScores(
            String key, double min, double max) {
        return redisTemplate.opsForZSet().rangeByScoreWithScores(key, min, max);
    }

    /** 增加元素的分数 */
    public Double zIncrementScore(String key, Object value, double delta) {
        return redisTemplate.opsForZSet().incrementScore(key, value, delta);
    }

    /** 获取元素的分数 */
    public Double zScore(String key, Object value) {
        return redisTemplate.opsForZSet().score(key, value);
    }

    /** 获取 ZSet 的大小 */
    public Long zSize(String key) {
        return redisTemplate.opsForZSet().size(key);
    }

    /** 删除 ZSet 中的元素 */
    public Long zRemove(String key, Object... values) {
        return redisTemplate.opsForZSet().remove(key, (Object[]) values);
    }

    /** 删除 ZSet 中指定索引范围的元素 */
    public Long zRemoveRange(String key, long start, long end) {
        return redisTemplate.opsForZSet().removeRange(key, start, end);
    }
}
