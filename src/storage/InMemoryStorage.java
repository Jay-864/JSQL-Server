package storage;

import model.DatabaseEntity.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReadWriteLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;

public class InMemoryStorage implements StorageEngine {
    private final Map<String, Table> tables;
    private final ReadWriteLock lock = new ReentrantReadWriteLock();
    
    public InMemoryStorage() {
        tables = new ConcurrentHashMap<>();
    }
    
    @Override
    public boolean createTable(String tableName, Set<String> columns) {
        if (tableName == null || tableName.trim().isEmpty()) {
            throw new IllegalArgumentException("Table name cannot be null or empty");
        }
        if (columns == null || columns.isEmpty()) {
            throw new IllegalArgumentException("Table must have at least one column");
        }
        
        lock.writeLock().lock();
        try {
            if (tables.containsKey(tableName)) {
                return false;
            }
            tables.put(tableName, new Table(tableName, columns));
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public boolean dropTable(String tableName) {
        if (tableName == null) {
            return false;
        }
        lock.writeLock().lock();
        try {
            return tables.remove(tableName) != null;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public boolean tableExists(String tableName) {
        if (tableName == null) {
            return false;
        }
        lock.readLock().lock();
        try {
            return tables.containsKey(tableName);
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public Table getTable(String tableName) {
        if (tableName == null) {
            return null;
        }
        lock.readLock().lock();
        try {
            Table table = tables.get(tableName);
            // Return the table - could clone it for safety but that's overkill for now
            return table;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public Set<String> getAllTableNames() {
        lock.readLock().lock();
        try {
            return new HashSet<>(tables.keySet());
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public boolean insertRow(String tableName, Row row) {
        if (tableName == null || row == null) {
            throw new IllegalArgumentException("Table name and row cannot be null");
        }
        
        lock.writeLock().lock();
        try {
            Table table = tables.get(tableName);
            if (table == null) {
                throw new IllegalArgumentException("Table '" + tableName + "' does not exist");
            }
            
            // Check that the row has all the columns it needs
            for (String column : table.getColumns()) {
                if (!row.getData().containsKey(column)) {
                    throw new IllegalArgumentException("Missing column: " + column);
                }
            }
            
            table.addRow(row);
            return true;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public List<Row> getAllRows(String tableName) {
        if (tableName == null) {
            return new ArrayList<>();
        }
        lock.readLock().lock();
        try {
            Table table = tables.get(tableName);
            return table != null ? new ArrayList<>(table.getRows()) : new ArrayList<>();
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public List<Row> getRowsWhere(String tableName, String column, String value) {
        return getRowsWhere(tableName, column, engine.Query.WhereOperator.EQUALS, value);
    }
    
    @Override
    public List<Row> getRowsWhere(String tableName, String column, engine.Query.WhereOperator operator, String value) {
        if (tableName == null || column == null) {
            return new ArrayList<>();
        }
        lock.readLock().lock();
        try {
            Table table = tables.get(tableName);
            if (table == null || !table.hasColumn(column)) {
                return new ArrayList<>();
            }
            
            // Try to figure out what type this column should be
            model.DataType columnType = table.getColumnType(column);
            if (columnType == model.DataType.STRING && !table.getRows().isEmpty()) {
                // Look at the actual data to see if it's a number or something
                for (Row row : table.getRows()) {
                    String rowValue = row.getValue(column);
                    if (rowValue != null && !rowValue.isEmpty()) {
                        model.DataType inferred = model.DataType.inferType(rowValue);
                        if (inferred != model.DataType.STRING) {
                            columnType = inferred;
                            break;
                        }
                    }
                }
            }
            
            final model.DataType finalColumnType = columnType;
            List<Row> result = new ArrayList<>();
            for (Row row : table.getRows()) {
                if (row.matches(column, operator, value, finalColumnType)) {
                    result.add(row);
                }
            }
            return result;
        } finally {
            lock.readLock().unlock();
        }
    }
    
    @Override
    public int updateRows(String tableName, String whereColumn, String whereValue,
                         String setColumn, String setValue) {
        return updateRows(tableName, whereColumn, engine.Query.WhereOperator.EQUALS, whereValue, setColumn, setValue);
    }
    
    @Override
    public int updateRows(String tableName, String whereColumn, engine.Query.WhereOperator operator,
                         String whereValue, String setColumn, String setValue) {
        if (tableName == null || whereColumn == null || setColumn == null) {
            return 0;
        }
        lock.writeLock().lock();
        try {
            Table table = tables.get(tableName);
            if (table == null || !table.hasColumn(whereColumn) || !table.hasColumn(setColumn)) {
                return 0;
            }
            
            model.DataType columnType = table.getColumnType(whereColumn);
            int updated = 0;
            for (Row row : table.getRows()) {
                if (row.matches(whereColumn, operator, whereValue, columnType)) {
                    row.setValue(setColumn, setValue);
                    updated++;
                }
            }
            return updated;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public int deleteRows(String tableName, String column, String value) {
        return deleteRows(tableName, column, engine.Query.WhereOperator.EQUALS, value);
    }
    
    @Override
    public int deleteRows(String tableName, String column, engine.Query.WhereOperator operator, String value) {
        if (tableName == null) {
            return 0;
        }
        lock.writeLock().lock();
        try {
            Table table = tables.get(tableName);
            if (table == null) {
                return 0;
            }
            
            // No column means delete everything (when someone does DELETE FROM table)
            if (column == null) {
                int count = table.getRows().size();
                table.getRows().clear();
                return count;
            }
            
            if (!table.hasColumn(column)) {
                return 0;
            }
            
            model.DataType columnType = table.getColumnType(column);
            int deleted = 0;
            Iterator<Row> iterator = table.getRows().iterator();
            while (iterator.hasNext()) {
                Row row = iterator.next();
                if (row.matches(column, operator, value, columnType)) {
                    iterator.remove();
                    deleted++;
                }
            }
            return deleted;
        } finally {
            lock.writeLock().unlock();
        }
    }
    
    @Override
    public void saveToDisk(String filePath) {
        // For now, just a placeholder. Can implement JSON/XML serialization
        System.out.println("Saving database to: " + filePath);
        // Implementation for serialization would go here
    }
    
    @Override
    public void loadFromDisk(String filePath) {
        System.out.println("Loading database from: " + filePath);
        // Implementation for deserialization would go here
    }
    
    @Override
    public int getRowCount(String tableName) {
        if (tableName == null) {
            return 0;
        }
        lock.readLock().lock();
        try {
            Table table = tables.get(tableName);
            return table != null ? table.getRows().size() : 0;
        } finally {
            lock.readLock().unlock();
        }
    }
}