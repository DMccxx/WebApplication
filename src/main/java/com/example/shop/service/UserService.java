package com.example.shop.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.shop.entity.User;
import com.example.shop.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;

/** 用户服务：注册、登录、查询、状态管理 */
@Service
@RequiredArgsConstructor
public class UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final LogService logService;

    /** 注册，返回 null 表示成功，否则返回错误信息 */
    public String register(User user) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.eq(User::getUsername, user.getUsername());
        if (userMapper.selectCount(qw) > 0) {
            return "用户名已存在";
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setRole("USER");
        user.setStatus(1);
        userMapper.insert(user);
        logService.record(user.getId(), user.getUsername(), "USER", "REGISTER", "用户注册");
        return null;
    }

    /** 登录校验，成功返回 User，失败返回 null */
    public User login(String username, String password) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.eq(User::getUsername, username).eq(User::getStatus, 1);
        User user = userMapper.selectOne(qw);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            return null;
        }
        logService.record(user.getId(), user.getUsername(), "USER", "LOGIN", "用户登录");
        return user;
    }

    /** 判断用户名是否存在，用于区分"账号不存在"与"密码错误"提示 */
    public boolean existsByUsername(String username) {
        LambdaQueryWrapper<User> qw = new LambdaQueryWrapper<>();
        qw.eq(User::getUsername, username);
        return userMapper.selectCount(qw) > 0;
    }

    public List<User> listAll() {
        return userMapper.selectList(null);
    }

    public void updateStatus(Long id, Integer status) {
        User user = new User();
        user.setId(id);
        user.setStatus(status);
        userMapper.updateById(user);
    }

    /** 管理员重置指定用户密码（BCrypt 加密后覆盖，不暴露原密码） */
    public void resetPassword(Long id, String newPassword) {
        User user = new User();
        user.setId(id);
        user.setPassword(passwordEncoder.encode(newPassword));
        userMapper.updateById(user);
    }
}
