package com.zhuoxue.api.common;

import lombok.Data;

import java.util.List;

/**
 * 通用分页返回结构。
 *
 * <p>配合 MyBatis-Plus 的分页插件使用：查询时传入页码和每页条数，插件会自动补上 count 统计
 * 和 limit 限制，Service 再把查询结果转换成这个对象返回给前端。</p>
 *
 * @param <T> 列表元素的类型
 */
@Data
public class PageResult<T> {
    /** 当前页的数据列表 */
    private List<T> records;

    /** 满足条件的总记录数（前端据此计算总页数） */
    private long total;

    /** 当前页码（从 1 开始） */
    private long pageNum;

    /** 每页条数 */
    private long pageSize;

    /**
     * 构造分页结果对象（静态工厂方法，避免外部手工 new 后再逐个 set）。
     *
     * @param records  当前页数据
     * @param total    总记录数
     * @param pageNum  当前页码
     * @param pageSize 每页条数
     * @param <T>      列表元素类型
     * @return 分页结果对象
     */
    public static <T> PageResult<T> of(List<T> records, long total, long pageNum, long pageSize) {
        PageResult<T> result = new PageResult<>();
        result.setRecords(records);
        result.setTotal(total);
        result.setPageNum(pageNum);
        result.setPageSize(pageSize);
        return result;
    }
}
