package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.common.PageResult;
import com.guangyu.cinema.common.enums.OrderStatus;
import com.guangyu.cinema.common.exception.BusinessException;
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
import com.guangyu.cinema.vo.GyWatchStateVO;
import com.guangyu.cinema.vo.GyWatchlistVO;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 影片标记服务：想看 / 看过（光屿电影自有功能，与交易流程独立）
 */
@Service
public class GyWatchlistService {

    public static final int MARK_WANT = 1;
    public static final int MARK_SEEN = 2;

    private final GyWatchlistMapper gyWatchlistMapper;
    private final MovieMapper movieMapper;
    private final CommentMapper commentMapper;
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final CommentConfigService commentConfigService;

    public GyWatchlistService(GyWatchlistMapper gyWatchlistMapper, MovieMapper movieMapper,
                              CommentMapper commentMapper, OrderMapper orderMapper, UserMapper userMapper,
                              CommentConfigService commentConfigService) {
        this.gyWatchlistMapper = gyWatchlistMapper;
        this.movieMapper = movieMapper;
        this.commentMapper = commentMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.commentConfigService = commentConfigService;
    }

    /** 标记「想看」 */
    public GyWatchStateVO add(Long userId, Long movieId) {
        Movie movie = movieMapper.selectById(movieId);
        if (movie == null) {
            throw new BusinessException("影片不存在或已下架");
        }
        GyWatchlist exists = findMine(userId, movieId);
        if (exists != null) {
            if (exists.getMarkType() != null && exists.getMarkType() == MARK_WANT) {
                throw new BusinessException("已经想看啦，无需重复添加");
            }
            exists.setMarkType(MARK_WANT);
            exists.setCreateTime(LocalDateTime.now());
            gyWatchlistMapper.updateById(exists);
        } else {
            GyWatchlist record = new GyWatchlist();
            record.setUserId(userId);
            record.setMovieId(movieId);
            record.setMarkType(MARK_WANT);
            record.setCreateTime(LocalDateTime.now());
            try {
                gyWatchlistMapper.insert(record);
            } catch (DuplicateKeyException e) {
                // 并发双击时唯一键兜底：返回当前状态即可
                return state(userId, movieId);
            }
        }
        return state(userId, movieId);
    }

    /** 标记「看过」（标记后可写评价） */
    public GyWatchStateVO markSeen(Long userId, Long movieId) {
        Movie movie = movieMapper.selectById(movieId);
        if (movie == null) {
            throw new BusinessException("影片不存在或已下架");
        }
        GyWatchlist exists = findMine(userId, movieId);
        if (exists != null) {
            if (exists.getMarkType() != null && exists.getMarkType() == MARK_SEEN) {
                throw new BusinessException("已经标记看过啦");
            }
            exists.setMarkType(MARK_SEEN);
            exists.setCreateTime(LocalDateTime.now());
            gyWatchlistMapper.updateById(exists);
        } else {
            GyWatchlist record = new GyWatchlist();
            record.setUserId(userId);
            record.setMovieId(movieId);
            record.setMarkType(MARK_SEEN);
            record.setCreateTime(LocalDateTime.now());
            try {
                gyWatchlistMapper.insert(record);
            } catch (DuplicateKeyException e) {
                return state(userId, movieId);
            }
        }
        return state(userId, movieId);
    }

    /** 取消标记（想看 / 看过 一并移除） */
    public GyWatchStateVO remove(Long userId, Long movieId) {
        int rows = gyWatchlistMapper.delete(new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getUserId, userId).eq(GyWatchlist::getMovieId, movieId));
        if (rows == 0) {
            throw new BusinessException("尚未标记想看或看过");
        }
        return state(userId, movieId);
    }

    public GyWatchStateVO status(Long userId, Long movieId) {
        return state(userId, movieId);
    }

    private GyWatchlist findMine(Long userId, Long movieId) {
        if (userId == null) {
            return null;
        }
        return gyWatchlistMapper.selectOne(new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getUserId, userId).eq(GyWatchlist::getMovieId, movieId)
                .last("LIMIT 1"));
    }

    private GyWatchStateVO state(Long userId, Long movieId) {
        Long watchCount = gyWatchlistMapper.selectCount(new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getMovieId, movieId).eq(GyWatchlist::getMarkType, MARK_WANT));
        Long seenCount = gyWatchlistMapper.selectCount(new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getMovieId, movieId).eq(GyWatchlist::getMarkType, MARK_SEEN));
        GyWatchlist mine = findMine(userId, movieId);
        int markType = mine == null || mine.getMarkType() == null ? 0 : mine.getMarkType();
        boolean commented = false;
        long commentCount = 0;
        java.math.BigDecimal myRating = null;
        boolean hasCompletedOrder = false;
        if (userId != null) {
            Comment mineComment = commentMapper.selectOne(new LambdaQueryWrapper<Comment>()
                    .eq(Comment::getUserId, userId).eq(Comment::getMovieId, movieId)
                    .eq(Comment::getStatus, 1)
                    .orderByDesc(Comment::getId).last("LIMIT 1"));
            if (mineComment != null) {
                commented = true;
                myRating = mineComment.getRating();
            }
            Long cnt = commentMapper.selectCount(new LambdaQueryWrapper<Comment>()
                    .eq(Comment::getUserId, userId).eq(Comment::getMovieId, movieId)
                    .eq(Comment::getStatus, 1));
            commentCount = cnt == null ? 0 : cnt;
            Long done = orderMapper.selectCount(new LambdaQueryWrapper<Order>()
                    .eq(Order::getUserId, userId).eq(Order::getMovieId, movieId)
                    .eq(Order::getStatus, OrderStatus.COMPLETED.getCode()));
            hasCompletedOrder = done != null && done > 0;
        }
        GyWatchStateVO vo = new GyWatchStateVO();
        vo.setWatched(markType == MARK_WANT);
        vo.setSeen(markType == MARK_SEEN);
        vo.setWatchCount(watchCount == null ? 0L : watchCount);
        vo.setSeenCount(seenCount == null ? 0L : seenCount);
        vo.setMarkType(markType);
        vo.setCommented(commented);
        vo.setCommentCount(commentCount);
        int max = commentConfigService.maxPerMovie();
        vo.setCommentMax(max);
        vo.setMyRating(myRating);
        boolean adminUser = false;
        if (userId != null) {
            User operator = userMapper.selectById(userId);
            adminUser = operator != null && "ADMIN".equals(operator.getRole());
        }
        vo.setCanComment(commentCount < max && (markType == MARK_SEEN || hasCompletedOrder || adminUser));
        return vo;
    }

    /**
     * 我的片单：type 为空返回全部；1 想看；2 看过
     */
    public PageResult<GyWatchlistVO> myWatchlist(Long userId, Long page, Long size, Integer type) {
        long current = page == null || page < 1 ? 1 : page;
        long pageSize = size == null || size < 1 ? 10 : Math.min(size, 50);
        LambdaQueryWrapper<GyWatchlist> wrapper = new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getUserId, userId);
        if (type != null) {
            wrapper.eq(GyWatchlist::getMarkType, type);
        }
        wrapper.orderByDesc(GyWatchlist::getCreateTime).orderByDesc(GyWatchlist::getId);
        // 先取出该用户的片单，再过滤已下架影片，保证 total 与 records 一致
        List<GyWatchlist> all = gyWatchlistMapper.selectList(wrapper);
        List<Long> movieIds = all.stream().map(GyWatchlist::getMovieId).distinct().collect(Collectors.toList());
        Map<Long, Movie> movieMap = movieIds.isEmpty() ? new HashMap<>()
                : movieMapper.selectBatchIds(movieIds).stream()
                .collect(Collectors.toMap(Movie::getId, Function.identity()));
        List<GyWatchlist> valid = all.stream()
                .filter(item -> movieMap.containsKey(item.getMovieId()))
                .collect(Collectors.toList());
        long total = valid.size();
        int from = (int) Math.min((current - 1) * pageSize, total);
        int to = (int) Math.min(from + pageSize, total);
        List<GyWatchlist> pageRows = valid.subList(from, to);

        // 当前用户已评价的影片及评分，避免逐条查询
        Map<Long, java.math.BigDecimal> myRatingMap = new HashMap<>();
        List<Comment> myComments = commentMapper.selectList(new LambdaQueryWrapper<Comment>()
                .eq(Comment::getUserId, userId));
        for (Comment c : myComments) {
            myRatingMap.put(c.getMovieId(), c.getRating());
        }

        List<GyWatchlistVO> records = new ArrayList<>();
        for (GyWatchlist item : pageRows) {
            Movie movie = movieMap.get(item.getMovieId());
            GyWatchlistVO vo = new GyWatchlistVO();
            vo.setId(item.getId());
            vo.setMovieId(movie.getId());
            vo.setTitle(movie.getTitle());
            vo.setOriginalTitle(movie.getOriginalTitle());
            vo.setPoster(movie.getPoster());
            vo.setCategory(movie.getCategory());
            vo.setDuration(movie.getDuration());
            vo.setScore(movie.getScore());
            vo.setReleaseDate(movie.getReleaseDate());
            vo.setMovieStatus(movie.getStatus());
            vo.setMarkType(item.getMarkType() == null ? MARK_WANT : item.getMarkType());
            vo.setWatchTime(item.getCreateTime());
            vo.setCommented(myRatingMap.containsKey(movie.getId()));
            vo.setMyRating(myRatingMap.get(movie.getId()));
            records.add(vo);
        }
        return PageResult.of(records, total, current, pageSize);
    }
}
