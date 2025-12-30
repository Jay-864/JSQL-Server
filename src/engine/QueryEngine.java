package engine;

import storage.StorageEngine;
import model.DatabaseEntity.Row;
import java.util.*;

public class QueryEngine {
    private StorageEngine storage;
    
    public QueryEngine(StorageEngine storage) {
        this.storage = storage;
    }
    
    public QueryResult execute(Query query) {
        try {
            switch (query.getType()) {
                case CREATE_TABLE:
                    return handleCreateTable(query);
                case INSERT:
                    return handleInsert(query);
                case SELECT:
                    return handleSelect(query);
                case UPDATE:
                    return handleUpdate(query);
                case DELETE:
                    return handleDelete(query);
                case DROP_TABLE:
                    return handleDropTable(query);
                case SHOW_TABLES:
                    return handleShowTables(query);
                case DESCRIBE_TABLE:
                    return handleDescribeTable(query);
                default:
                    return QueryResult.error("Unknown query type: " + query.getType());
            }
        } catch (Exception e) {
            return QueryResult.error("Error executing query: " + e.getMessage());
        }
    }
    
    private QueryResult handleCreateTable(Query query) {
        boolean success = storage.createTable(
            query.getTableName(),
            new LinkedHashSet<>(query.getColumns())
        );
        return success ? 
            QueryResult.success("Table '" + query.getTableName() + "' created successfully") :
            QueryResult.error("Table '" + query.getTableName() + "' already exists");
    }
    
    private QueryResult handleInsert(Query query) {
        Map<String, String> rowData = query.getValues();
        
        // If someone did INSERT INTO table VALUES (...) without column names,
        // we need to map col1, col2, etc. to the actual column names
        if (rowData.keySet().stream().allMatch(k -> k.matches("col\\d+"))) {
            model.DatabaseEntity.Table table = storage.getTable(query.getTableName());
            if (table == null) {
                return QueryResult.error("Table '" + query.getTableName() + "' does not exist");
            }
            
            List<String> tableColumns = new ArrayList<>(table.getColumns());
            Map<String, String> mappedData = new LinkedHashMap<>();
            
            if (rowData.size() != tableColumns.size()) {
                return QueryResult.error("Column count (" + tableColumns.size() + 
                    ") does not match value count (" + rowData.size() + ")");
            }
            
            // Match up the positional values with the actual columns
            for (int i = 0; i < tableColumns.size(); i++) {
                String colName = "col" + (i + 1);
                if (rowData.containsKey(colName)) {
                    mappedData.put(tableColumns.get(i), rowData.get(colName));
                }
            }
            rowData = mappedData;
        }
        
        Row row = new model.DatabaseEntity.Row(rowData);
        
        try {
            boolean success = storage.insertRow(query.getTableName(), row);
            return success ?
                QueryResult.success("1 row inserted") :
                QueryResult.error("Insert failed");
        } catch (IllegalArgumentException e) {
            return QueryResult.error(e.getMessage());
        }
    }
    
    private QueryResult handleSelect(Query query) {
        // Make sure the table actually exists first
        if (!storage.tableExists(query.getTableName())) {
            return QueryResult.error("Table '" + query.getTableName() + "' does not exist");
        }
        
        List<Row> rows;
        if (query.hasWhereClause()) {
            rows = storage.getRowsWhere(
                query.getTableName(),
                query.getWhereColumn(),
                query.getWhereOperator(),
                query.getWhereValue()
            );
        } else {
            rows = storage.getAllRows(query.getTableName());
        }
        
        // Sort if they asked for it
        if (query.hasOrderBy()) {
            rows = sortRows(rows, query.getOrderByColumn(), query.isOrderByAscending(), query.getTableName());
        }
        
        // Cut it down to the limit if they specified one
        if (query.hasLimit()) {
            int limit = query.getLimit();
            if (limit < rows.size()) {
                rows = new ArrayList<>(rows.subList(0, limit));
            }
        }
        
        // Figure out which columns they want
        List<Map<String, String>> resultData = new ArrayList<>();
        List<String> columnsToSelect = query.selectAllColumns() ? 
            new ArrayList<>(storage.getTable(query.getTableName()).getColumns()) :
            query.getSelectColumns();
        
        // Make sure all the columns they asked for actually exist
        model.DatabaseEntity.Table table = storage.getTable(query.getTableName());
        for (String col : columnsToSelect) {
            if (!table.hasColumn(col)) {
                return QueryResult.error("Column '" + col + "' does not exist in table '" + query.getTableName() + "'");
            }
        }
        
        for (Row row : rows) {
            if (query.selectAllColumns()) {
                resultData.add(row.getData());
            } else {
                resultData.add(row.getDataForColumns(columnsToSelect));
            }
        }
        
        return QueryResult.success(resultData);
    }
    
    private List<Row> sortRows(List<Row> rows, String column, boolean ascending, String tableName) {
        model.DatabaseEntity.Table table = storage.getTable(tableName);
        if (table == null || !table.hasColumn(column)) {
            return rows; // Can't sort by a column that doesn't exist
        }
        
        // Try to figure out what type this column is by looking at the data
        model.DataType columnType = table.getColumnType(column);
        if (columnType == model.DataType.STRING && !table.getRows().isEmpty()) {
            // Look through the rows to see if we can figure out the type
            for (model.DatabaseEntity.Row row : table.getRows()) {
                String value = row.getValue(column);
                if (value != null && !value.isEmpty()) {
                    model.DataType inferred = model.DataType.inferType(value);
                    if (inferred != model.DataType.STRING) {
                        columnType = inferred;
                        break;
                    }
                }
            }
        }
        
        final model.DataType finalColumnType = columnType;
        List<model.DatabaseEntity.Row> sortedRows = new ArrayList<>(rows);
        
        sortedRows.sort((r1, r2) -> {
            String val1 = r1.getValue(column);
            String val2 = r2.getValue(column);
            int comparison = model.DataType.compareValues(val1, val2, finalColumnType);
            return ascending ? comparison : -comparison;
        });
        
        return sortedRows;
    }
    
    private QueryResult handleUpdate(Query query) {
        if (!storage.tableExists(query.getTableName())) {
            return QueryResult.error("Table '" + query.getTableName() + "' does not exist");
        }
        
        if (!query.hasWhereClause()) {
            return QueryResult.error("UPDATE statement requires WHERE clause for safety");
        }
        
        int affectedRows = storage.updateRows(
            query.getTableName(),
            query.getWhereColumn(),
            query.getWhereOperator(),
            query.getWhereValue(),
            query.getSetColumn(),
            query.getSetValue()
        );
        return QueryResult.success(affectedRows + " row(s) updated");
    }
    
    private QueryResult handleDelete(Query query) {
        if (!storage.tableExists(query.getTableName())) {
            return QueryResult.error("Table '" + query.getTableName() + "' does not exist");
        }
        
        int affectedRows;
        if (query.hasWhereClause()) {
            affectedRows = storage.deleteRows(
                query.getTableName(),
                query.getWhereColumn(),
                query.getWhereOperator(),
                query.getWhereValue()
            );
        } else {
            // No WHERE clause means delete everything - dangerous but sometimes useful
            affectedRows = storage.deleteRows(query.getTableName(), null, null, null);
        }
        return QueryResult.success(affectedRows + " row(s) deleted");
    }
    
    private QueryResult handleDropTable(Query query) {
        boolean success = storage.dropTable(query.getTableName());
        return success ?
            QueryResult.success("Table '" + query.getTableName() + "' dropped") :
            QueryResult.error("Table '" + query.getTableName() + "' does not exist");
    }
    
    private QueryResult handleShowTables(Query query) {
        Set<String> tables = storage.getAllTableNames();
        Map<String, Integer> tableInfo = new LinkedHashMap<>();
        for (String tableName : tables) {
            tableInfo.put(tableName, storage.getRowCount(tableName));
        }
        return QueryResult.success(tableInfo);
    }
    
    private QueryResult handleDescribeTable(Query query) {
        model.DatabaseEntity.Table table = storage.getTable(query.getTableName());
        if (table == null) {
            return QueryResult.error("Table '" + query.getTableName() + "' does not exist");
        }
        
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("table_name", table.getName());
        info.put("columns", table.getColumns());
        info.put("row_count", table.getRows().size());
        
        return QueryResult.success(info);
    }
}