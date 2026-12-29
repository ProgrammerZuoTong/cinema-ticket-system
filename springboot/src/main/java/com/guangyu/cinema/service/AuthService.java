package com.guangyu.cinema.service;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.common.constant.CommonConstant;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.auth.LoginDTO;
import com.guangyu.cinema.dto.auth.RegisterDTO;
import com.guangyu.cinema.entity.User;
import com.guangyu.cinema.mapper.UserMapper;
import com.guangyu.cinema.security.JwtUtils;
import com.guangyu.cinema.vo.LoginVO;
import com.guangyu.cinema.vo.UserVO;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * 认证服务：登录 / 注册（JWT 签发、BCrypt 密码校验）
 */
@Service
public class AuthService {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,20}$");
    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[\\w.-]+@[\\w-]+(\\.[\\w-]+)+$");

    private final UserMapper userMapper;
    private final JwtUtils jwtUtils;

    public AuthService(UserMapper userMapper, JwtUtils jwtUtils) {
        this.userMapper = userMapper;
        this.jwtUtils = jwtUtils;
    }

    public LoginVO login(LoginDTO dto) {
        if (dto == null || isBlank(dto.getUsername()) || isBlank(dto.getPassword())) {
            throw new BusinessException("请输入用户名和密码");
        }
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, dto.getUsername().trim()));
        if (user == null || !BCrypt.checkpw(dto.getPassword(), user.getPassword())) {
            throw new BusinessException("用户名或密码错误");
        }
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new BusinessException("账号已被禁用，请联系管理员");
        }
        boolean adminLogin = "admin".equalsIgnoreCase(dto.getLoginType());
        if (adminLogin && !CommonConstant.ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException("该账号不是管理员账号，请使用用户登录");
        }
        if (!adminLogin && CommonConstant.ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException("管理员账号请使用管理员登录入口");
        }
        return buildLoginVO(user);
    }

    public LoginVO register(RegisterDTO dto) {
        if (dto == null) {
            throw new BusinessException("请求参数不能为空");
        }
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        String password = dto.getPassword() == null ? "" : dto.getPassword();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException("用户名需为 3-20 位字母、数字或下划线");
        }
        if (password.length() < 6 || password.length() > 20) {
            throw new BusinessException("密码长度需为 6-20 位");
        }
        String phone = dto.getPhone() == null ? "" : dto.getPhone().trim();
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("手机号格式不正确");
        }
        String email = dto.getEmail() == null ? "" : dto.getEmail().trim();
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }
        Long count = userMapper.selectCount(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (count != null && count > 0) {
            throw new BusinessException("用户名已存在，请更换一个");
        }
        String nickname = dto.getNickname() == null ? "" : dto.getNickname().trim();
        if (nickname.isEmpty()) {
            nickname = username;
        }
        if (nickname.length() > 20) {
            throw new BusinessException("昵称不能超过 20 个字符");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
        user.setNickname(nickname);
        user.setPhone(phone);
        user.setEmail(email);
        user.setAvatar("/uploads/demo/avatar1.svg");
        user.setRole(CommonConstant.ROLE_USER);
        user.setStatus(1);
        userMapper.insert(user);
        return buildLoginVO(user);
    }

    private LoginVO buildLoginVO(User user) {
        LoginVO vo = new LoginVO();
        vo.setToken(jwtUtils.generateToken(user.getId(), user.getRole(), user.getUsername()));
        vo.setUser(toUserVO(user));
        return vo;
    }

    public UserVO toUserVO(User user) {
        UserVO vo = new UserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setPhone(user.getPhone());
        vo.setEmail(user.getEmail());
        vo.setAvatar(user.getAvatar());
        vo.setRole(user.getRole());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
