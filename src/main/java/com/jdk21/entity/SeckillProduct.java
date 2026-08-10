package com.jdk21.entity;

import com.mybatisflex.annotation.Id;
import com.mybatisflex.annotation.KeyType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 秒杀商品实体
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeckillProduct implements Serializable {

    @Id(keyType = KeyType.Auto)
    private Long id;

    /**
     * 商品名称
     */
    private String productName;

    /**
     * 商品描述
     */
    private String description;

    /**
     * 商品原价（分）
     */
    private Integer originalPrice;

    /**
     * 秒杀价格（分）
     */
    private Integer seckillPrice;

    /**
     * 库存数量
     */
    private Integer stock;

    /**
     * 秒杀开始时间
     */
    private LocalDateTime startTime;

    /**
     * 秒杀结束时间
     */
    private LocalDateTime endTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    private LocalDateTime updateTime;

    /**
     * 状态：0-未开始，1-进行中，2-已结束
     */
    private Integer status;
}