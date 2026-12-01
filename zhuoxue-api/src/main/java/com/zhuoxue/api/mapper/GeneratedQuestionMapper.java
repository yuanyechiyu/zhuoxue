package com.zhuoxue.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhuoxue.api.model.entity.GeneratedQuestion;
import org.apache.ibatis.annotations.Mapper;

/**
 * AI 生成变式题表（generated_question）的数据访问接口。
 *
 * <p>继承 MyBatis-Plus 的 BaseMapper&lt;GeneratedQuestion&gt; 后，无需手写 SQL 即可直接调用
 * insert、selectById、selectList(wrapper)、updateById、deleteById 等通用 CRUD 方法，
 * 用于对 AI 生成的变式题进行增删改查。</p>
 *
 * <p>@Mapper 注解告诉 MyBatis：这是 Mapper 接口，启动时自动生成其实现类。</p>
 */
@Mapper
public interface GeneratedQuestionMapper extends BaseMapper<GeneratedQuestion> {
}