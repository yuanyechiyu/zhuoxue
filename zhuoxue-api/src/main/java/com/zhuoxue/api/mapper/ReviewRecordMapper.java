package com.zhuoxue.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhuoxue.api.model.entity.ReviewRecord;
import org.apache.ibatis.annotations.Mapper;

/**
 * 复习记录表（review_record）的数据访问接口。
 *
 * <p>继承 MyBatis-Plus 的 BaseMapper&lt;ReviewRecord&gt; 后，无需手写 SQL 即可直接调用
 * insert、selectById、selectList(wrapper)、updateById、deleteById 等通用 CRUD 方法，
 * 用于写入和查询每次复习产生的历史记录。</p>
 *
 * <p>@Mapper 注解告诉 MyBatis：这是 Mapper 接口，启动时自动生成其实现类。</p>
 */
@Mapper
public interface ReviewRecordMapper extends BaseMapper<ReviewRecord> {
}