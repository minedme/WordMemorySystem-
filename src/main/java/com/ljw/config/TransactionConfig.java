package com.ljw.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 编程式事务模板。
 *
 * <p>存在的唯一理由：提交答案时要在<b>数据库事务提交之后</b>再去写 Redis 复习队列。
 * 用 {@code @Transactional} + 方法内 try-catch 无法保证这个顺序（Redis 写入会发生在提交前），
 * 而"先写队列后落库"一旦回滚，队列里就多出一个库里不存在的词。
 * 用 {@link TransactionTemplate} 把 DB 段落包起来，出栈后再操作 Redis，顺序是确定的。</p>
 */
@Configuration
public class TransactionConfig {

    @Bean
    public TransactionTemplate transactionTemplate(PlatformTransactionManager transactionManager) {
        return new TransactionTemplate(transactionManager);
    }
}
