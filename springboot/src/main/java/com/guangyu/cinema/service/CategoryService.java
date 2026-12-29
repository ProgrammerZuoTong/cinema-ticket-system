package com.guangyu.cinema.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.guangyu.cinema.common.exception.BusinessException;
import com.guangyu.cinema.dto.category.CategorySaveDTO;
import com.guangyu.cinema.entity.Category;
import com.guangyu.cinema.entity.Movie;
import com.guangyu.cinema.mapper.CategoryMapper;
import com.guangyu.cinema.mapper.MovieMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 电影分类服务
 */
@Service
public class CategoryService {

    private final CategoryMapper categoryMapper;
    private final MovieMapper movieMapper;

    public CategoryService(CategoryMapper categoryMapper, MovieMapper movieMapper) {
        this.categoryMapper = categoryMapper;
        this.movieMapper = movieMapper;
    }

    public List<Category> list() {
        return categoryMapper.selectList(new LambdaQueryWrapper<Category>()
                .orderByAsc(Category::getSort).orderByAsc(Category::getId));
    }

    public Category create(CategorySaveDTO dto) {
        if (dto == null || dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new BusinessException("请输入分类名称");
        }
        String name = dto.getName().trim();
        if (name.length() > 20) {
            throw new BusinessException("分类名称不能超过 20 个字符");
        }
        Long exists = categoryMapper.selectCount(new LambdaQueryWrapper<Category>().eq(Category::getName, name));
        if (exists != null && exists > 0) {
            throw new BusinessException("分类名称已存在");
        }
        Category category = new Category();
        category.setName(name);
        Integer sort = dto.getSort();
        if (sort == null) {
            List<Category> all = list();
            sort = all.stream().map(Category::getSort).filter(Objects::nonNull)
                    .max(Integer::compareTo).orElse(0) + 1;
        }
        category.setSort(sort);
        categoryMapper.insert(category);
        return categoryMapper.selectById(category.getId());
    }

    public Category update(Long id, CategorySaveDTO dto) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        if (dto == null || dto.getName() == null || dto.getName().trim().isEmpty()) {
            throw new BusinessException("请输入分类名称");
        }
        String name = dto.getName().trim();
        if (name.length() > 20) {
            throw new BusinessException("分类名称不能超过 20 个字符");
        }
        Long exists = categoryMapper.selectCount(new LambdaQueryWrapper<Category>()
                .eq(Category::getName, name).ne(Category::getId, id));
        if (exists != null && exists > 0) {
            throw new BusinessException("分类名称已存在");
        }
        category.setName(name);
        if (dto.getSort() != null) {
            category.setSort(dto.getSort());
        }
        categoryMapper.updateById(category);
        return categoryMapper.selectById(id);
    }

    public void delete(Long id) {
        Category category = categoryMapper.selectById(id);
        if (category == null) {
            throw new BusinessException("分类不存在");
        }
        Long used = movieMapper.selectCount(new LambdaQueryWrapper<Movie>()
                .apply("FIND_IN_SET({0}, category) > 0", category.getName()));
        if (used != null && used > 0) {
            throw new BusinessException("该分类下存在电影，无法删除");
        }
        categoryMapper.deleteById(id);
    }
}
