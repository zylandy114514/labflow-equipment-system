package com.quanta.donglinyin.model;

/**
 * 设备，对应接口文档 3.1 节。
 * record 是 Java 16 之后的一种"只装数据"的类：一行声明字段，
 * 自动生成 getter（这里叫 id()、name()）、equals、toString，不用手写。
 * 时间字段暂时用 String 存 ISO-8601 文本，接数据库时再换成时间类型。
 */
public record Equipment(
        Long id,
        String name,
        String model,
        String category,
        String status,
        int totalQuantity,
        int availableQuantity,
        String remark,
        String createdAt,
        String updatedAt
) {
}
