package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.enums.OrderStatus;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.comment.CommentCreateDTO;
import com.guangyu.cinema.entity.Comment;
import com.guangyu.cinema.entity.GyWatchlist;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.entity.User;
import com.guangyu.cinema.mapper.CommentMapper;
import com.guangyu.cinema.mapper.GyWatchlistMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.mapper.UserMapper;
import com.guangyu.cinema.vo.CommentVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 评论服务：评分 + 文字评价
 * 规则：购票观影（订单已完成）或标记「看过」后，每人每部电影可评价一次（删除后可重评）
 */
@Service
public class CommentService {

    private final CommentMapper commentMapper;
    private final MovieMapper movieMapper;
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;
    private final GyWatchlistMapper gyWatchlistMapper;
    private final CommentConfigService commentConfigService;

    public CommentService(CommentMapper commentMapper, MovieMapper movieMapper, UserMapper userMapper,
                          OrderMapper orderMapper, GyWatchlistMapper gyWatchlistMapper,
                          CommentConfigService commentConfigService) {
        this.commentMapper = commentMapper;
        this.movieMapper = movieMapper;
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
        this.gyWatchlistMapper = gyWatchlistMapper;
        this.commentConfigService = commentConfigService;
    }

    /** 电影详情页评论列表（仅显示状态为“显示中”的评论） */
    public PageResult<CommentVO> listByMovie(Long movieId, Long page, Long size) {
        Page<Comment> p = new Page<>(page == null || page < 1 ? 1 : page, size == null || size < 1 ? 5 : Math.min(size, 50));
        Page<Comment> result = commentMapper.selectPage(p, new LambdaQueryWrapper<Comment>()
                .eq(Comment::getMovieId, movieId).eq(Comment::getStatus, 1)
                .orderByDesc(Comment::getCreateTime).orderByDesc(Comment::getId));
        return PageResult.of(toVOList(result.getRecords()), result.getTotal(), result.getCurrent(), result.getSize());
    }

    /** 发布评论 */
    public synchronized CommentVO add(Long userId, Long movieId, CommentCreateDTO dto) {
        Movie movie = movieMapper.selectById(movieId);
        if (movie == null) {
            throw new BusinessException("电影不存在");
        }
        if (dto == null) {
            throw new BusinessException("请求参数不能为空");
        }
        BigDecimal rating = dto.getRating();
        if (rating == null || rating.compareTo(BigDecimal.ZERO) <= 0 || rating.compareTo(BigDecimal.TEN) > 0) {
            throw new BusinessException("请先为电影打分（0-10 分）");
        }
        String content = dto.getContent() == null ? "" : dto.getContent().trim();
        if (content.isEmpty()) {
            throw new BusinessException("写下你的观影感受吧");
        }
        if (content.length() > 500) {
            throw new BusinessException("评论内容不能超过 500 个字符");
        }
        User operator = userMapper.selectById(userId);
        boolean admin = operator != null && "ADMIN".equals(operator.getRole());
        Order order = null;
        if (dto.getOrderId() != null) {
            order = orderMapper.selectById(dto.getOrderId());
            if (order == null || !order.getUserId().equals(userId)) {
                throw new BusinessException("订单信息有误，无法评价");
            }
            if (!order.getMovieId().equals(movieId)) {
                throw new BusinessException("该订单与当前电影不匹配");
            }
            if (!Objects.equals(order.getStatus(), OrderStatus.COMPLETED.getCode())) {
                throw new BusinessException("观影完成后才能评价");
            }
        } else {
            order = orderMapper.selectOne(new LambdaQueryWrapper<Order>()
                    .eq(Order::getUserId, userId).eq(Order::getMovieId, movieId)
                    .eq(Order::getStatus, OrderStatus.COMPLETED.getCode())
                    .orderByDesc(Order::getCreateTime).last("LIMIT 1"));
            if (order == null) {
                // 未购票观影时，允许标记「看过」的用户直接评价（评价不关联订单）
                Long seen = gyWatchlistMapper.selectCount(new LambdaQueryWrapper<GyWatchlist>()
                        .eq(GyWatchlist::getUserId, userId).eq(GyWatchlist::getMovieId, movieId)
                        .eq(GyWatchlist::getMarkType, GyWatchlistService.MARK_SEEN));
                if ((seen == null || seen == 0) && !admin) {
                    throw new BusinessException("标记看过或观影完成后才能评价");
                }
            }
        }
        // 允许追评：每人对同一影片最多 N 条（N 由后台「评价管理 → 评价规则」配置）
        Long exists = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getUserId, userId).eq(Comment::getMovieId, movieId)
                .eq(Comment::getStatus, 1));
        int max = commentConfigService.maxPerMovie();
        if (exists != null && exists >= max) {
            throw new BusinessException("该影片最多可评价 " + max + " 次（含追评），可先删除原评价再发布");
        }
        Comment comment = new Comment();
        comment.setUserId(userId);
        comment.setMovieId(movieId);
        comment.setOrderId(order == null ? null : order.getId());
        comment.setRating(rating.setScale(1, java.math.RoundingMode.HALF_UP));
        comment.setContent(content);
        comment.setStatus(1);
        comment.setCreateTime(LocalDateTime.now());
        comment.setUpdateTime(LocalDateTime.now());
        commentMapper.insert(comment);
        return toVO(commentMapper.selectById(comment.getId()));
    }

    /** 删除自己的评论（逻辑删除，删除后可重新评价） */
    public void delete(Long userId, Long commentId) {
        Comment comment = commentMapper.selectById(commentId);
        if (comment == null) {
            throw new BusinessException("评论不存在或已删除");
        }
        if (!comment.getUserId().equals(userId)) {
            throw new BusinessException("只能删除自己的评论");
        }
        commentMapper.deleteById(commentId);
    }

    /** 后台编辑评价（评分 / 内容 / 显示状态） */
    public CommentVO adminUpdate(Long id, com.guangyu.cinema.dto.comment.CommentAdminUpdateDTO dto) {
        if (dto == null) {
            throw new BusinessException("请求参数不能为空");
        }
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException("评论不存在或已删除");
        }
        if (dto.getRating() != null) {
            if (dto.getRating().compareTo(BigDecimal.ZERO) <= 0 || dto.getRating().compareTo(BigDecimal.TEN) > 0) {
                throw new BusinessException("评分需在 0-10 之间");
            }
            comment.setRating(dto.getRating().setScale(1, java.math.RoundingMode.HALF_UP));
        }
        if (dto.getContent() != null) {
            String content = dto.getContent().trim();
            if (content.isEmpty() || content.length() > 500) {
                throw new BusinessException("评论内容需为 1-500 个字符");
            }
            comment.setContent(content);
        }
        if (dto.getStatus() != null) {
            if (dto.getStatus() != 0 && dto.getStatus() != 1) {
                throw new BusinessException("评论状态不合法");
            }
            comment.setStatus(dto.getStatus());
        }
        comment.setUpdateTime(LocalDateTime.now());
        commentMapper.updateById(comment);
        return toVO(commentMapper.selectById(id));
    }

    /** 后台删除评价（逻辑删除） */
    public void adminDelete(Long id) {
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException("评论不存在或已删除");
        }
        commentMapper.deleteById(id);
    }

    /** 我的评价 */
    public PageResult<CommentVO> myComments(Long userId, Long page, Long size) {
        Page<Comment> p = new Page<>(page == null || page < 1 ? 1 : page, size == null || size < 1 ? 10 : Math.min(size, 50));
        Page<Comment> result = commentMapper.selectPage(p, new LambdaQueryWrapper<Comment>()
                .eq(Comment::getUserId, userId)
                .orderByDesc(Comment::getCreateTime).orderByDesc(Comment::getId));
        return PageResult.of(toVOList(result.getRecords()), result.getTotal(), result.getCurrent(), result.getSize());
    }

    /** 后台评论分页（可按状态筛选） */
    public PageResult<CommentVO> adminPage(Long page, Long size, Integer status) {
        Page<Comment> p = new Page<>(page == null || page < 1 ? 1 : page, size == null || size < 1 ? 10 : Math.min(size, 100));
        LambdaQueryWrapper<Comment> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Comment::getStatus, status);
        }
        wrapper.orderByDesc(Comment::getCreateTime).orderByDesc(Comment::getId);
        Page<Comment> result = commentMapper.selectPage(p, wrapper);
        return PageResult.of(toVOList(result.getRecords()), result.getTotal(), result.getCurrent(), result.getSize());
    }

    /** 后台：隐藏 / 显示评论 */
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("评论状态不合法");
        }
        Comment comment = commentMapper.selectById(id);
        if (comment == null) {
            throw new BusinessException("评论不存在或已删除");
        }
        comment.setStatus(status);
        commentMapper.updateById(comment);
    }

    private List<CommentVO> toVOList(List<Comment> comments) {
        List<CommentVO> list = new ArrayList<>();
        for (Comment c : comments) {
            list.add(toVO(c));
        }
        return list;
    }

    private CommentVO toVO(Comment c) {
        CommentVO vo = new CommentVO();
        vo.setId(c.getId());
        vo.setUserId(c.getUserId());
        User user = userMapper.selectById(c.getUserId());
        if (user != null) {
            vo.setNickname(user.getNickname());
            vo.setAvatar(user.getAvatar());
        }
        vo.setMovieId(c.getMovieId());
        vo.setOrderId(c.getOrderId());
        vo.setPurchased(c.getOrderId() != null);
        Movie movie = movieMapper.selectById(c.getMovieId());
        if (movie != null) {
            vo.setMovieTitle(movie.getTitle());
            vo.setMoviePoster(movie.getPoster());
        }
        vo.setRating(c.getRating());
        vo.setContent(c.getContent());
        vo.setStatus(c.getStatus());
        vo.setCreateTime(c.getCreateTime());
        return vo;
    }
}
