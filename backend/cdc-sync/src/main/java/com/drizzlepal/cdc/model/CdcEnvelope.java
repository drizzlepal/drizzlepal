package com.drizzlepal.cdc.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.Map;

/**
 * Debezium JSON 变更信封（schemas.disable 后的 payload 结构）。
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class CdcEnvelope {

    private String op;
    private Map<String, Object> before;
    private Map<String, Object> after;
    private Source source;

    public String getOp() {
        return op;
    }

    public void setOp(String op) {
        this.op = op;
    }

    public Map<String, Object> getBefore() {
        return before;
    }

    public void setBefore(Map<String, Object> before) {
        this.before = before;
    }

    public Map<String, Object> getAfter() {
        return after;
    }

    public void setAfter(Map<String, Object> after) {
        this.after = after;
    }

    public Source getSource() {
        return source;
    }

    public void setSource(Source source) {
        this.source = source;
    }

    /** Debezium source 元数据。 */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Source {
        private String table;
        private String db;
        private Long lsn;

        public String getTable() {
            return table;
        }

        public void setTable(String table) {
            this.table = table;
        }

        public String getDb() {
            return db;
        }

        public void setDb(String db) {
            this.db = db;
        }

        public Long getLsn() {
            return lsn;
        }

        public void setLsn(Long lsn) {
            this.lsn = lsn;
        }
    }
}
