package org.example.common.config;

import com.zaxxer.hikari.HikariDataSource;
import org.example.common.sharding.ShardRouter;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Configuration
@EnableConfigurationProperties(ShardingProperties.class)
@ConditionalOnProperty(name = "sharding.enabled", havingValue = "true")
public class ShardingAutoConfiguration {

    @Bean
    @Primary
    public DataSource routingDataSource(ShardingProperties properties) {
        Map<Object, Object> targetDataSources = new HashMap<>();
        List<DataSourceProperties> datasourceProps = properties.getDatasources();

        for (int i = 0; i < datasourceProps.size(); i++) {
            targetDataSources.put(i, createDataSource(datasourceProps.get(i)));
        }

        ShardRoutingDataSource routingDataSource = new ShardRoutingDataSource();
        routingDataSource.setTargetDataSources(targetDataSources);
        routingDataSource.setDefaultTargetDataSource(targetDataSources.get(0));
        routingDataSource.afterPropertiesSet();
        return routingDataSource;
    }

    @Bean
    public ShardRouter shardRouter(ShardingProperties properties) {
        return new ShardRouter(properties.getShardCount());
    }

    private DataSource createDataSource(DataSourceProperties props) {
        return props.initializeDataSourceBuilder()
                .type(HikariDataSource.class)
                .build();
    }
}
