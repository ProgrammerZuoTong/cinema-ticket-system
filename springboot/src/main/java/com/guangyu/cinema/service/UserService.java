package com.guangyu.cinema.service;

import cn.hutool.crypto.digest.BCrypt;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.constant.CommonConstant;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.common.exception.ErrorCode;
import com.guangyu.cinema.dto.user.PasswordUpdateDTO;
import com.guangyu.cinema.dto.user.AdminUserUpdateDTO;
import com.guangyu.cinema.dto.user.UserUpdateDTO;
import com.guangyu.cinema.entity.Comment;
import com.guangyu.cinema.entity.GyWatchlist;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.User;
import com.guangyu.cinema.mapper.CommentMapper;
import com.guangyu.cinema.mapper.GyWatchlistMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.UserMapper;
import com.guangyu.cinema.vo.UserOverviewVO;
import com.guangyu.cinema.vo.UserVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 用户服务：个人资料、修改密码、后台用户管理
 */
@Service
public class UserService {

    private static final Pattern PHONE_PATTERN = Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[\\w.-]+@[\\w-]+(\\.[\\w-]+)+$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,20}$");

    private final UserMapper userMapper;
    private final OrderMapper orderMapper;
    private final GyWatchlistMapper gyWatchlistMapper;
    private final CommentMapper commentMapper;

    public UserService(UserMapper userMapper, OrderMapper orderMapper,
                       GyWatchlistMapper gyWatchlistMapper, CommentMapper commentMapper) {
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
        this.gyWatchlistMapper = gyWatchlistMapper;
        this.commentMapper = commentMapper;
    }

    public User getUser(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED.getCode(), "登录状态已失效，请重新登录");
        }
        return user;
    }

    public UserVO getProfile(Long userId) {
        return toUserVO(getUser(userId));
    }

    public UserVO updateProfile(Long userId, UserUpdateDTO dto) {
        User user = getUser(userId);
        if (dto == null) {
            throw new BusinessException("请求参数不能为空");
        }
        String nickname = dto.getNickname() == null ? "" : dto.getNickname().trim();
        if (nickname.isEmpty()) {
            throw new BusinessException("昵称不能为空");
        }
        if (nickname.length() > 20) {
            throw new BusinessException("昵称不能超过 20 个字符");
        }
        String phone = dto.getPhone() == null ? "" : dto.getPhone().trim();
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("手机号格式不正确");
        }
        String email = dto.getEmail() == null ? "" : dto.getEmail().trim();
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }
        user.setNickname(nickname);
        user.setPhone(phone);
        user.setEmail(email);
        if (dto.getAvatar() != null && !dto.getAvatar().trim().isEmpty()) {
            user.setAvatar(dto.getAvatar().trim());
        }
        userMapper.updateById(user);
        return toUserVO(userMapper.selectById(userId));
    }

    public void updatePassword(Long userId, PasswordUpdateDTO dto) {
        if (dto == null || isBlank(dto.getOldPassword()) || isBlank(dto.getNewPassword())) {
            throw new BusinessException("请输入原密码和新密码");
        }
        User user = getUser(userId);
        if (!BCrypt.checkpw(dto.getOldPassword(), user.getPassword())) {
            throw new BusinessException("原密码不正确");
        }
        if (dto.getNewPassword().length() < 6 || dto.getNewPassword().length() > 20) {
            throw new BusinessException("新密码长度需为 6-20 位");
        }
        if (dto.getNewPassword().equals(dto.getOldPassword())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        user.setPassword(BCrypt.hashpw(dto.getNewPassword(), BCrypt.gensalt()));
        userMapper.updateById(user);
    }

    /** 「我的」中心概览：会员等级、累计消费与订单/片单/影评统计 */
    public UserOverviewVO overview(Long userId) {
        User user = getUser(userId);
        UserOverviewVO vo = new UserOverviewVO();
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setAvatar(user.getAvatar());

        List<Order> orders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getUserId, userId));
        long pending = 0, paid = 0, completed = 0, refunded = 0;
        BigDecimal totalSpent = BigDecimal.ZERO;
        for (Order o : orders) {
            Integer st = o.getStatus();
            if (st == null) {
                continue;
            }
            if (st == 0) {
                pending++;
            } else if (st == 1) {
                paid++;
                totalSpent = totalSpent.add(o.getTotalAmount() == null ? BigDecimal.ZERO : o.getTotalAmount());
            } else if (st == 3) {
                completed++;
                totalSpent = totalSpent.add(o.getTotalAmount() == null ? BigDecimal.ZERO : o.getTotalAmount());
            } else if (st == 2) {
                refunded++;
            }
        }
        vo.setOrderCount((long) orders.size());
        vo.setPendingCount(pending);
        vo.setPaidCount(paid);
        vo.setCompletedCount(completed);
        vo.setRefundedCount(refunded);
        vo.setTotalSpent(totalSpent);

        Long wantCount = gyWatchlistMapper.selectCount(new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getUserId, userId).eq(GyWatchlist::getMarkType, GyWatchlistService.MARK_WANT));
        Long seenCount = gyWatchlistMapper.selectCount(new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getUserId, userId).eq(GyWatchlist::getMarkType, GyWatchlistService.MARK_SEEN));
        Long commentCount = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getUserId, userId));
        vo.setWantCount(wantCount == null ? 0L : wantCount);
        vo.setSeenCount(seenCount == null ? 0L : seenCount);
        vo.setCommentCount(commentCount == null ? 0L : commentCount);

        // 会员等级：按累计消费划分
        BigDecimal silver = new BigDecimal("200");
        BigDecimal gold = new BigDecimal("500");
        BigDecimal black = new BigDecimal("1000");
        if (totalSpent.compareTo(black) >= 0) {
            vo.setLevelCode(4);
            vo.setLevelName("黑金影迷");
            vo.setNextLevelName(null);
            vo.setNextNeed(null);
        } else if (totalSpent.compareTo(gold) >= 0) {
            vo.setLevelCode(3);
            vo.setLevelName("金卡影迷");
            vo.setNextLevelName("黑金影迷");
            vo.setNextNeed(black.subtract(totalSpent));
        } else if (totalSpent.compareTo(silver) >= 0) {
            vo.setLevelCode(2);
            vo.setLevelName("银卡影迷");
            vo.setNextLevelName("金卡影迷");
            vo.setNextNeed(gold.subtract(totalSpent));
        } else {
            vo.setLevelCode(1);
            vo.setLevelName("普通影迷");
            vo.setNextLevelName("银卡影迷");
            vo.setNextNeed(silver.subtract(totalSpent));
        }
        return vo;
    }

    public PageResult<UserVO> adminPage(Long page, Long size, String keyword) {
        Page<User> p = new Page<>(page == null || page < 1 ? 1 : page, size == null || size < 1 ? 10 : Math.min(size, 100));
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (!isBlank(keyword)) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(User::getUsername, kw).or().like(User::getNickname, kw)
                    .or().like(User::getPhone, kw));
        }
        wrapper.orderByDesc(User::getCreateTime).orderByDesc(User::getRole).orderByAsc(User::getId);
        Page<User> result = userMapper.selectPage(p, wrapper);
        List<UserVO> records = result.getRecords().stream().map(this::toUserVO).collect(Collectors.toList());
        return PageResult.of(records, result.getTotal(), result.getCurrent(), result.getSize());
    }

    public UserVO updateStatus(Long id, Integer status, Long currentUserId) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("用户状态不合法");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (CommonConstant.ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException("不能禁用管理员账号");
        }
        if (id.equals(currentUserId)) {
            throw new BusinessException("不能修改自己的状态");
        }
        user.setStatus(status);
        userMapper.updateById(user);
        return toUserVO(userMapper.selectById(id));
    }

    /** 后台编辑用户：账号、昵称、联系方式、角色与密码（密码留空不修改） */
    public UserVO adminUpdate(Long id, AdminUserUpdateDTO dto, Long currentUserId) {
        if (id == null) {
            throw new BusinessException("请选择要编辑的用户");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("用户不存在");
        }
        if (id.equals(currentUserId)) {
            throw new BusinessException("请在「个人设置」中修改自己的账号信息");
        }
        if (dto == null) {
            throw new BusinessException("请求参数不能为空");
        }
        String username = dto.getUsername() == null ? "" : dto.getUsername().trim();
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            throw new BusinessException("用户名需为 3-20 位字母、数字或下划线");
        }
        Long sameName = userMapper.selectCount(new LambdaQueryWrapper<User>()
                .eq(User::getUsername, username).ne(User::getId, id));
        if (sameName != null && sameName > 0) {
            throw new BusinessException("用户名已存在，请更换一个");
        }
        String nickname = dto.getNickname() == null ? "" : dto.getNickname().trim();
        if (nickname.isEmpty()) {
            nickname = user.getNickname();
        }
        if (nickname != null && nickname.length() > 20) {
            throw new BusinessException("昵称不能超过 20 个字符");
        }
        String phone = dto.getPhone() == null ? "" : dto.getPhone().trim();
        if (!phone.isEmpty() && !PHONE_PATTERN.matcher(phone).matches()) {
            throw new BusinessException("手机号格式不正确");
        }
        String email = dto.getEmail() == null ? "" : dto.getEmail().trim();
        if (!email.isEmpty() && !EMAIL_PATTERN.matcher(email).matches()) {
            throw new BusinessException("邮箱格式不正确");
        }
        String role = dto.getRole() == null ? "" : dto.getRole().trim().toUpperCase();
        if (!CommonConstant.ROLE_USER.equals(role) && !CommonConstant.ROLE_ADMIN.equals(role)) {
            throw new BusinessException("用户角色不合法");
        }
        String password = dto.getPassword() == null ? "" : dto.getPassword();
        if (!password.isEmpty() && (password.length() < 6 || password.length() > 20)) {
            throw new BusinessException("密码长度需为 6-20 位");
        }
        user.setUsername(username);
        user.setNickname(nickname);
        user.setPhone(phone);
        user.setEmail(email);
        user.setRole(role);
        if (!password.isEmpty()) {
            user.setPassword(BCrypt.hashpw(password, BCrypt.gensalt()));
        }
        userMapper.updateById(user);
        return toUserVO(userMapper.selectById(id));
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
