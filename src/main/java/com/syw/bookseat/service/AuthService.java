package com.syw.bookseat.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.syw.bookseat.dto.LoginRequest;
import com.syw.bookseat.dto.RegisterRequest;
import com.syw.bookseat.entity.SysUser;
import com.syw.bookseat.mapper.SysUserMapper;
import com.syw.bookseat.security.JwtUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AuthService {

    private final SysUserMapper userMapper;
    private final JdbcTemplate jdbcTemplate;
    private final JwtUtil jwtUtil;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    public AuthService(SysUserMapper userMapper, JdbcTemplate jdbcTemplate, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.jdbcTemplate = jdbcTemplate;
        this.jwtUtil = jwtUtil;
    }

    @Transactional
    public void register(RegisterRequest req) {
        if (req.getUsername() == null || req.getUsername().isBlank()) {
            throw new IllegalArgumentException("用户名不能为空");
        }
        if (req.getPassword() == null || req.getPassword().length() < 6) {
            throw new IllegalArgumentException("密码至少 6 位");
        }

        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername().trim()));
        if (count != null && count > 0) {
            throw new IllegalArgumentException("用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(req.getUsername().trim());
        user.setPassword(encoder.encode(req.getPassword()));
        user.setNickname(req.getNickname() == null || req.getNickname().isBlank()
                ? req.getUsername() : req.getNickname());
        user.setPhone(req.getPhone());
        user.setCreditScore(100);
        user.setStatus(1);
        userMapper.insert(user);

        Long roleId = jdbcTemplate.queryForObject(
                "select id from sys_role where code = 'USER'", Long.class);
        jdbcTemplate.update("insert into sys_user_role(user_id, role_id) values (?, ?)",
                user.getId(), roleId);
    }

    public Map<String, Object> login(LoginRequest req) {
        if (req.getUsername() == null || req.getPassword() == null) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, req.getUsername().trim()));
        if (user == null || !encoder.matches(req.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("用户名或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new IllegalArgumentException("账号已被禁用");
        }

        List<String> roles = jdbcTemplate.queryForList(
                "select r.code from sys_role r join sys_user_role ur on r.id = ur.role_id where ur.user_id = ?",
                String.class, user.getId());

        String token = jwtUtil.generate(user.getId(), user.getUsername(), roles);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("username", user.getUsername());
        result.put("roles", roles);
        return result;
    }
}
