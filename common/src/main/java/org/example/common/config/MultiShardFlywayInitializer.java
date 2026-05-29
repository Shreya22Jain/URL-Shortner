package org.example.common.config;

import org.flywaydb.core.Flyway;
import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(name = "flyway.shard-migration-enabled", havingValue = "true", matchIfMissing = false)
public class MultiShardFlywayInitializer {

    private final ShardingProperties shardingProperties;
    private final String[] locations;

    public MultiShardFlywayInitializer(
            ShardingProperties shardingProperties,
            org.springframework.core.env.Environment environment) {
        this.shardingProperties = shardingProperties;
        String locationsProperty = environment.getProperty("spring.flyway.locations", "classpath:db/migration");
        this.locations = locationsProperty.split(",");
    }

    @jakarta.annotation.PostConstruct
    public void migrateAllShards() {
        List<DataSourceProperties> datasources = shardingProperties.getDatasources();
        for (DataSourceProperties props : datasources) {
            Flyway flyway = Flyway.configure()
                    .dataSource(props.initializeDataSourceBuilder().build())
                    .locations(locations)
                    .load();
            flyway.migrate();
        }
    }
}
