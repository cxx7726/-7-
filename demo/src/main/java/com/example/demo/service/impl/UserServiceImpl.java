package com.example.demo.service.impl;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.common.Result;
import com.example.demo.entity.UserInfo;
import com.example.demo.mapper.UserInfoMapper;
import com.example.demo.service.UserService;
import com.example.demo.vo.UserDetailVO;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;

@Service
public class UserServiceImpl extends ServiceImpl<UserInfoMapper, UserInfo> implements UserService {

    // 注入通用的 RedisTemplate（解决类型不匹配报错）
    @Resource
    private RedisTemplate<Object, Object> redisTemplate;

    @Resource
    private UserInfoMapper userInfoMapper;

    private static final String CACHE_KEY_PREFIX = "user:detail:";

    @Override
    public Result<UserDetailVO> getUserDetail(Long userId) {
        String key = CACHE_KEY_PREFIX + userId;

        // 1. 先查 Redis
        Object jsonObj = redisTemplate.opsForValue().get(key);
        if (jsonObj != null) {
            String json = jsonObj.toString();
            if (!json.trim().isEmpty()) {
                try {
                    UserDetailVO cacheVO = JSONUtil.toBean(json, UserDetailVO.class);
                    return Result.success(cacheVO);
                } catch (Exception e) {
                    redisTemplate.delete(key);
                }
            }
        }

        // 2. 查数据库
        UserDetailVO detail = userInfoMapper.getUserDetail(userId);
        if (detail == null) {
            return Result.error("用户不存在");
        }

        // 3. 写入缓存（直接存对象，RedisTemplate会自动序列化）
        redisTemplate.opsForValue().set(
                key,
                JSONUtil.toJsonStr(detail),
                java.util.concurrent.TimeUnit.MINUTES.toMillis(10) // 10分钟过期
        );

        return Result.success(detail);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> updateUserInfo(UserInfo userInfo) {
        if (userInfo == null || userInfo.getUserId() == null) {
            return Result.error("参数不能为空");
        }

        boolean success = updateById(userInfo);
        if (!success) {
            return Result.error("更新失败");
        }

        // 删除缓存
        String key = CACHE_KEY_PREFIX + userInfo.getUserId();
        redisTemplate.delete(key);

        return Result.success("更新成功");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Result<String> deleteUser(Long userId) {
        boolean success = removeById(userId);
        if (!success) {
            return Result.error("删除失败");
        }
        redisTemplate.delete(CACHE_KEY_PREFIX + userId);
        return Result.success("删除成功");
    }
}