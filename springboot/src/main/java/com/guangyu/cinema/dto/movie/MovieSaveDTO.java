package com.guangyu.cinema.dto.movie;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
public class MovieSaveDTO {
    private String title;
    private String originalTitle;
    private String director;
    private String actors;
    /** 所属分类名称列表 */
    private List<String> categories;
    private Integer duration;
    private String language;
    private String region;
    private LocalDate releaseDate;
    private BigDecimal score;
    private Integer heat;
    private String poster;
    private String description;
    /** 1 正在上映 0 即将上映 */
    private Integer status;
}
