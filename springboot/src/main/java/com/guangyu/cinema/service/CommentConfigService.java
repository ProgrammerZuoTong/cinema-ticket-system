package com.guangyu.cinema.service;

import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.entity.GyCommentConfig;
import com.guangyu.cinema.mapper.CommentConfigMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 评价规则配置服务 */
@Service
public class CommentConfigService {

    private final CommentConfigMapper commentConfigMapper;

    public CommentConfigService(CommentConfigMapper commentConfigMapper) {
        this.commentConfigMapper = commentConfigMapper;
    }

    public GyCommentConfig current() {
        GyCommentConfig cfg = commentConfigMapper.selectById(1L);
        if (cfg != null) {
            return cfg;
        }
        cfg = new GyCommentConfig();
        cfg.setId(1L);
        cfg.setMaxPerMovie(3);
        return cfg;
    }

    public int maxPerMovie() {
        Integer max = current().getMaxPerMovie();
        return max == null || max < 1 ? 3 : max;
    }

    @Transactional(rollbackFor = Exception.class)
    public GyCommentConfig update(Integer maxPerMovie) {
        if (maxPerMovie == null || maxPerMovie < 1 || maxPerMovie > 10) {
            throw new BusinessException("每人每部影片最多评价次数需在 1-10 之间");
        }
        GyCommentConfig existing = commentConfigMapper.selectById(1L);
        GyCommentConfig cfg = existing == null ? new GyCommentConfig() : existing;
        cfg.setMaxPerMovie(maxPerMovie);
        if (existing == null) {
            cfg.setId(1L);
            commentConfigMapper.insert(cfg);
        } else {
            commentConfigMapper.updateById(cfg);
        }
        return current();
    }
}
