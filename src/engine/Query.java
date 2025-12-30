package engine;

import java.util.*;

public class Query {
    public enum Type {
        CREATE_TABLE, INSERT, SELECT, UPDATE, DELETE, 
        DROP_TABLE, SHOW_TABLES, DESCRIBE_TABLE
    }
    
    public enum WhereOperator {
        EQUALS("="),
        NOT_EQUALS("!="),
        GREATER_THAN(">"),
        LESS_THAN("<"),
        GREATER_EQUAL(">="),
        LESS_EQUAL("<="),
        LIKE("LIKE");
        
        private final String symbol;
        
        WhereOperator(String symbol) {
            this.symbol = symbol;
        }
        
        public String getSymbol() {
            return symbol;
        }
        
        public static WhereOperator fromSymbol(String symbol) {
            for (WhereOperator op : values()) {
                if (op.symbol.equalsIgnoreCase(symbol)) {
                    return op;
                }
            }
            return EQUALS; // Default
        }
    }
    
    private Type type;
    private String tableName;
    private List<String> columns;
    private List<String> selectColumns; // For SELECT column list
    private Map<String, String> values;
    private String whereColumn;
    private WhereOperator whereOperator;
    private String whereValue;
    private String setColumn;
    private String setValue;
    private String orderByColumn;
    private boolean orderByAscending = true;
    private Integer limitValue;
    
    // Builder pattern for easier query construction
    public static class Builder {
        private Query query = new Query();
        
        public Builder setType(Type type) {
            query.type = type;
            return this;
        }
        
        public Builder setTableName(String tableName) {
            query.tableName = tableName;
            return this;
        }
        
        public Builder setColumns(List<String> columns) {
            query.columns = columns;
            return this;
        }
        
        public Builder setSelectColumns(List<String> columns) {
            query.selectColumns = columns;
            return this;
        }
        
        public Builder setValues(Map<String, String> values) {
            query.values = values;
            return this;
        }
        
        public Builder setWhereClause(String column, String value) {
            query.whereColumn = column;
            query.whereValue = value;
            query.whereOperator = WhereOperator.EQUALS;
            return this;
        }
        
        public Builder setWhereClause(String column, WhereOperator operator, String value) {
            query.whereColumn = column;
            query.whereOperator = operator;
            query.whereValue = value;
            return this;
        }
        
        public Builder setUpdateClause(String column, String value) {
            query.setColumn = column;
            query.setValue = value;
            return this;
        }
        
        public Builder setOrderBy(String column, boolean ascending) {
            query.orderByColumn = column;
            query.orderByAscending = ascending;
            return this;
        }
        
        public Builder setLimit(int limit) {
            query.limitValue = limit;
            return this;
        }
        
        public Query build() {
            return query;
        }
    }
    
    // Getters
    public Type getType() { return type; }
    public String getTableName() { return tableName; }
    public List<String> getColumns() { return columns != null ? columns : new ArrayList<>(); }
    public List<String> getSelectColumns() { return selectColumns != null ? selectColumns : new ArrayList<>(); }
    public Map<String, String> getValues() { return values != null ? values : new HashMap<>(); }
    public String getWhereColumn() { return whereColumn; }
    public WhereOperator getWhereOperator() { return whereOperator != null ? whereOperator : WhereOperator.EQUALS; }
    public String getWhereValue() { return whereValue; }
    public String getSetColumn() { return setColumn; }
    public String getSetValue() { return setValue; }
    public String getOrderByColumn() { return orderByColumn; }
    public boolean isOrderByAscending() { return orderByAscending; }
    public Integer getLimit() { return limitValue; }
    public boolean hasLimit() { return limitValue != null && limitValue > 0; }
    
    public boolean hasWhereClause() {
        return whereColumn != null && whereValue != null;
    }
    
    public boolean hasOrderBy() {
        return orderByColumn != null;
    }
    
    public boolean selectAllColumns() {
        return selectColumns == null || selectColumns.isEmpty() || 
               (selectColumns.size() == 1 && selectColumns.get(0).equals("*"));
    }
}