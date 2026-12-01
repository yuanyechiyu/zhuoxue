package com.zhuoxue.api.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zhuoxue.api.model.entity.WrongQuestion;
import org.apache.ibatis.annotations.Mapper;

/**
 * 错题表（wrong_question）的数据访问接口。
 *
 * <p>继承 MyBatis-Plus 的 BaseMapper&lt;WrongQuestion&gt; 后，无需手写 SQL 即可直接调用
 * insert、selectById、selectList(wrapper)、updateById、deleteById 等通用 CRUD 方法，
 * 用于对错题本中的核心数据进行增删改查（逻辑删除由实体上的 @TableLogic 自动处理）。</p>
 *
 * <p>@Mapper 注解告诉 MyBatis：这是 Mapper 接口，启动时自动生成其实现类。</p>
 */
@Mapper
public interface WrongQuestionMapper extends BaseMapper<WrongQuestion> { }