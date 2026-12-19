package com.quanta.donglinyin.common;

import java.util.List;

/**
 * 分页返回结构，对应接口文档 1.4 节。
 * list 是当前页数据，total 是总条数，page/size 是实际生效的页码和每页条数。
 */
public record PageResult<T>(List<T> list, long total, int page, int size) {
}
