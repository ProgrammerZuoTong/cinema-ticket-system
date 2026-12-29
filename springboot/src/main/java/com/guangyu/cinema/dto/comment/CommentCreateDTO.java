package com.guangyu.cinema.dto.comment;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class CommentCreateDTO {
    private Long orderId;
    private BigDecimal rating;
    private String content;
}
