package com.guangyu.cinema.vo;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class GyAuditLogVO {
    private Long id;
    private Long operatorId;
    private String operatorName;
    private String module;
    private String action;
    private String targetId;
    private String detail;
    private String ip;
    private LocalDateTime createTime;
}
