package com.drizzlepal.cdc.config;

import javax.sql.DataSource;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/**
 * MySQL 目标库数据源配置。
 */
@Configuration
public class MySqlJdbcConfig {

    /**
     * 构建目标库数据源。
     *
     * @param props CDC 配置
     * @return 数据源
     */
    @Bean
    public DataSource targetDataSource(CdcProperties props) {
        CdcProperties.MySql mysql = props.getMySql();
        return DataSourceBuilder.create()
                .url(mysql.getUrl())
                .username(mysql.getUser())
                .password(mysql.getPassword())
                .driverClassName("com.mysql.cj.jdbc.Driver")
                .build();
    }

    /**
     * 构建目标库 JdbcTemplate。
     *
     * @param dataSource 目标库数据源
     * @return JdbcTemplate
     */
    @Bean
    public JdbcTemplate targetJdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource);
    }
}
