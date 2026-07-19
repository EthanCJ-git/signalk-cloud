package com.myboat.signalk.adapter.timestream;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "aws.timestream")
public class TimestreamConfig {

    private String database = "boatdata";
    private String table = "sensors";

    public String getDatabase() { return database; }
    public void setDatabase(String database) { this.database = database; }

    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }
}
