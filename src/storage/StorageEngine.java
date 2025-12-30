package storage;

import model.DatabaseEntity.Table;
import model.DatabaseEntity.Row;
import engine.Query;
import java.util.List;
import java.util.Set;

public interface StorageEngine {
    // Table operations
    boolean createTable(String tableName, Set<String> columns);
    boolean dropTable(String tableName);
    boolean tableExists(String tableName);
    Table getTable(String tableName);
    Set<String> getAllTableNames();
    
    // Data operations
    boolean insertRow(String tableName, Row row);
    List<Row> getAllRows(String tableName);
    List<Row> getRowsWhere(String tableName, String column, String value);
    List<Row> getRowsWhere(String tableName, String column, Query.WhereOperator operator, String value);
    int updateRows(String tableName, String whereColumn, String whereValue, 
                  String setColumn, String setValue);
    int updateRows(String tableName, String whereColumn, Query.WhereOperator operator, 
                  String whereValue, String setColumn, String setValue);
    int deleteRows(String tableName, String column, String value);
    int deleteRows(String tableName, String column, Query.WhereOperator operator, String value);
    
    // Persistence
    void saveToDisk(String filePath);
    void loadFromDisk(String filePath);
    
    // Metadata
    int getRowCount(String tableName);
}