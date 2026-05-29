package org.example.common.config;

import org.springframework.boot.autoconfigure.jdbc.DataSourceProperties;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@ConfigurationProperties(prefix = "sharding")
public class ShardingProperties {

    private int shardCount = 2;
    private List<DataSourceProperties> datasources = new ArrayList<>();

    public int getShardCount() {
        return shardCount;
    }

    public void setShardCount(int shardCount) {
        this.shardCount = shardCount;
    }

    public List<DataSourceProperties> getDatasources() {
        return datasources;
    }

    public void setDatasources(List<DataSourceProperties> datasources) {
        this.datasources = datasources;
    }
}
