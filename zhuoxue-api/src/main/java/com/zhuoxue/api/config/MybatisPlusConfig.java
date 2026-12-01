package com.zhuoxue.api.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis-Plus 配置类。
 *
 * <p>核心作用是注册分页插件：如果不注册，Mapper 传入 IPage 参数查询时不会自动执行
 * count 统计和 limit 分页，只会把全部数据查出来；注册后即可直接使用 MyBatis-Plus 的分页能力。</p>
 */
@Configuration
public class MybatisPlusConfig {

    /**
     * 注册 MyBatis-Plus 拦截器链。
     *
     * <p>PaginationInnerInterceptor 指定数据库类型为 MySQL，它会按 MySQL 方言自动生成
     * 对应的 count 语句和分页 limit，业务代码无需手写分页 SQL。</p>
     *
     * @return 已添加分页拦截器的 MyBatis-Plus 拦截器
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        // 添加分页内部拦截器，并声明数据库为 MySQL（决定分页 SQL 的生成方式）
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));
        return interceptor;
    }
}
