package model;

import java.util.*;

public class DatabaseEntity {
    public static class Table {
        private String name;
        private Set<String> columns;
        private List<Row> rows;
        private Map<String, DataType> columnTypes;
        
        public Table(String name, Set<String> columns) {
            this.name = name;
            this.columns = new LinkedHashSet<>(columns);
            this.rows = new ArrayList<>();
            this.columnTypes = new HashMap<>();
            
            // Start with everything as strings, we'll figure out types later
            for (String col : columns) {
                columnTypes.put(col, DataType.STRING);
            }
        }
        
        // Basic getters
        public String getName() { return name; }
        public Set<String> getColumns() { return new LinkedHashSet<>(columns); }
        public List<String> getColumnList() { return new ArrayList<>(columns); }
        public List<Row> getRows() { return new ArrayList<>(rows); }
        public boolean hasColumn(String column) { return columns.contains(column); }
        public DataType getColumnType(String column) {
            return columnTypes.getOrDefault(column, DataType.STRING);
        }
        
        public void addRow(Row row) {
            // Make sure the row has all the columns we need
            for (String column : columns) {
                if (!row.getData().containsKey(column)) {
                    throw new IllegalArgumentException("Missing required column: " + column);
                }
            }
            // And make sure they didn't add any weird columns we don't know about
            for (String column : row.getData().keySet()) {
                if (!columns.contains(column)) {
                    throw new IllegalArgumentException("Unknown column: " + column);
                }
            }
            
            // Try to figure out what types these columns actually are
            for (String column : columns) {
                String value = row.getValue(column);
                if (value != null && !value.isEmpty()) {
                    DataType inferredType = DataType.inferType(value);
                    // Update the type if we haven't set one yet, or if we found something better than string
                    DataType currentType = columnTypes.get(column);
                    if (currentType == DataType.STRING || inferredType != DataType.STRING) {
                        columnTypes.put(column, inferredType);
                    }
                }
            }
            
            rows.add(row);
        }
        
        public void removeRow(Row row) {
            rows.remove(row);
        }
    }
    
    public static class Row {
        private Map<String, String> data;
        
        public Row(Map<String, String> data) {
            this.data = new LinkedHashMap<>(data);
        }
        
        public String getValue(String column) {
            return data.get(column);
        }
        
        public void setValue(String column, String value) {
            if (!data.containsKey(column)) {
                throw new IllegalArgumentException("Cannot set value for unknown column: " + column);
            }
            data.put(column, value);
        }
        
        public Map<String, String> getData() {
            return new LinkedHashMap<>(data);
        }
        
        public Map<String, String> getDataForColumns(List<String> columns) {
            Map<String, String> result = new LinkedHashMap<>();
            for (String col : columns) {
                if (data.containsKey(col)) {
                    result.put(col, data.get(col));
                }
            }
            return result;
        }
        
        public boolean matches(String column, String value) {
            String rowValue = data.get(column);
            return value != null && value.equals(rowValue);
        }
        
        public boolean matches(String column, engine.Query.WhereOperator operator, String value, DataType type) {
            String rowValue = data.get(column);
            if (rowValue == null && value == null) {
                return operator == engine.Query.WhereOperator.EQUALS;
            }
            if (rowValue == null || value == null) {
                return operator == engine.Query.WhereOperator.NOT_EQUALS;
            }
            
            switch (operator) {
                case EQUALS:
                    return rowValue.equals(value);
                case NOT_EQUALS:
                    return !rowValue.equals(value);
                case GREATER_THAN:
                    return DataType.compareValues(rowValue, value, type) > 0;
                case LESS_THAN:
                    return DataType.compareValues(rowValue, value, type) < 0;
                case GREATER_EQUAL:
                    return DataType.compareValues(rowValue, value, type) >= 0;
                case LESS_EQUAL:
                    return DataType.compareValues(rowValue, value, type) <= 0;
                case LIKE:
                    // Convert SQL wildcards to regex - % becomes .* and _ becomes .
                    String pattern = value.replace("%", ".*").replace("_", ".");
                    return rowValue.matches("(?i)" + pattern); // Case-insensitive matching
                default:
                    return rowValue.equals(value);
            }
        }
    }
}