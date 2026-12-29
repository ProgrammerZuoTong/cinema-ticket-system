package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.entity.GyWatchlist;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.entity.Order;
import com.guangyu.cinema.mapper.GyWatchlistMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import com.guangyu.cinema.mapper.OrderMapper;
import com.guangyu.cinema.vo.GyBoardItemVO;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 榜单服务（参考主流票务平台结构）：票房榜 / 口碑榜 / 期待榜
 * 数据规模较小，直接基于已有 Mapper 聚合，保证口径与订单、想看数据一致。
 */
@Service
public class GyBoardService {

    private final MovieMapper movieMapper;
    private final OrderMapper orderMapper;
    private final GyWatchlistMapper gyWatchlistMapper;

    public GyBoardService(MovieMapper movieMapper, OrderMapper orderMapper, GyWatchlistMapper gyWatchlistMapper) {
        this.movieMapper = movieMapper;
        this.orderMapper = orderMapper;
        this.gyWatchlistMapper = gyWatchlistMapper;
    }

    public List<GyBoardItemVO> list(String type) {
        String t = type == null || type.isBlank() ? "rating" : type.trim().toLowerCase();
        if (!"boxoffice".equals(t) && !"rating".equals(t) && !"want".equals(t)) {
            t = "rating";
        }
        List<Movie> movies = movieMapper.selectList(new LambdaQueryWrapper<>());
        if (movies.isEmpty()) {
            return new ArrayList<>();
        }

        // 想看人数（mark_type=1）
        Map<Long, Long> wantMap = new HashMap<>();
        List<GyWatchlist> wants = gyWatchlistMapper.selectList(new LambdaQueryWrapper<GyWatchlist>()
                .eq(GyWatchlist::getMarkType, GyWatchlistService.MARK_WANT));
        for (GyWatchlist w : wants) {
            wantMap.merge(w.getMovieId(), 1L, Long::sum);
        }

        // 累计票房（已支付 / 已完成订单）
        Map<Long, BigDecimal> boxMap = new HashMap<>();
        List<Order> paidOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .in(Order::getStatus, 1, 3));
        for (Order o : paidOrders) {
            BigDecimal amount = o.getTotalAmount() == null ? BigDecimal.ZERO : o.getTotalAmount();
            boxMap.merge(o.getMovieId(), amount, BigDecimal::add);
        }

        if ("boxoffice".equals(t)) {
            movies.sort(Comparator
                    .comparing((Movie m) -> boxMap.getOrDefault(m.getId(), BigDecimal.ZERO), Comparator.reverseOrder())
                    .thenComparing(m -> m.getHeat() == null ? 0 : m.getHeat(), Comparator.reverseOrder()));
            // 尚无票房的影片不进入票房榜
            movies.removeIf(m -> boxMap.getOrDefault(m.getId(), BigDecimal.ZERO).compareTo(BigDecimal.ZERO) <= 0);
        } else if ("want".equals(t)) {
            movies.sort(Comparator
                    .comparing((Movie m) -> wantMap.getOrDefault(m.getId(), 0L), Comparator.reverseOrder())
                    .thenComparing(m -> m.getHeat() == null ? 0 : m.getHeat(), Comparator.reverseOrder()));
        } else {
            // 口碑榜：正在热映、按评分降序
            movies.removeIf(m -> m.getStatus() == null || m.getStatus() != 1);
            movies.sort(Comparator
                    .comparing((Movie m) -> m.getScore() == null ? BigDecimal.ZERO : m.getScore(), Comparator.reverseOrder())
                    .thenComparing(m -> m.getHeat() == null ? 0 : m.getHeat(), Comparator.reverseOrder()));
        }

        int limit = Math.min(10, movies.size());
        List<GyBoardItemVO> result = new ArrayList<>();
        for (int i = 0; i < limit; i++) {
            Movie m = movies.get(i);
            GyBoardItemVO vo = new GyBoardItemVO();
            vo.setMovieId(m.getId());
            vo.setTitle(m.getTitle());
            vo.setPoster(m.getPoster());
            vo.setCategory(m.getCategory());
            vo.setDuration(m.getDuration());
            vo.setScore(m.getScore());
            vo.setReleaseDate(m.getReleaseDate());
            vo.setStatus(m.getStatus());
            vo.setHeat(m.getHeat());
            vo.setBoxOffice(boxMap.getOrDefault(m.getId(), BigDecimal.ZERO));
            vo.setWantCount(wantMap.getOrDefault(m.getId(), 0L));
            result.add(vo);
        }
        return result;
    }
}
