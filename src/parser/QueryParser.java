package parser;

import engine.Query;
import java.util.*;

public class QueryParser {
    private static final Set<String> SQL_KEYWORDS = Set.of(
        "select", "from", "where", "insert", "into", "values", "update", "set",
        "delete", "create", "table", "drop", "show", "tables", "describe",
        "order", "by", "asc", "desc", "limit", "like"
    );
    
    public Query parse(String sql) {
        if (sql == null || sql.trim().isEmpty()) {
            throw new IllegalArgumentException("Empty SQL statement");
        }
        
        sql = sql.trim();
        String sqlLower = sql.toLowerCase();
        
        try {
            if (sqlLower.startsWith("create table")) {
                return parseCreateTable(sql);
            } else if (sqlLower.startsWith("insert into")) {
                return parseInsert(sql);
            } else if (sqlLower.startsWith("select")) {
                return parseSelect(sql);
            } else if (sqlLower.startsWith("update")) {
                return parseUpdate(sql);
            } else if (sqlLower.startsWith("delete from")) {
                return parseDelete(sql);
            } else if (sqlLower.startsWith("drop table")) {
                return parseDropTable(sql);
            } else if (sqlLower.equals("show tables")) {
                return parseShowTables();
            } else if (sqlLower.startsWith("describe")) {
                return parseDescribe(sql);
            } else {
                throw new IllegalArgumentException("Unsupported SQL statement: " + sql);
            }
        } catch (StringIndexOutOfBoundsException e) {
            throw new IllegalArgumentException("Invalid SQL syntax: " + sql, e);
        }
    }
    
    private Query parseCreateTable(String sql) {
        // Parse something like: CREATE TABLE users (id, name, email, age)
        int tableStart = "create table".length();
        int parenStart = sql.indexOf('(', tableStart);
        
        if (parenStart == -1) {
            throw new IllegalArgumentException("Missing opening parenthesis in CREATE TABLE");
        }
        
        String tableName = sql.substring(tableStart, parenStart).trim();
        validateIdentifier(tableName, "table name");
        
        int parenEnd = findMatchingParen(sql, parenStart);
        if (parenEnd == -1) {
            throw new IllegalArgumentException("Missing closing parenthesis in CREATE TABLE");
        }
        
        String columnsStr = sql.substring(parenStart + 1, parenEnd);
        List<String> columns = parseColumnList(columnsStr);
        
        if (columns.isEmpty()) {
            throw new IllegalArgumentException("Table must have at least one column");
        }
        
        return new Query.Builder()
            .setType(Query.Type.CREATE_TABLE)
            .setTableName(tableName)
            .setColumns(columns)
            .build();
    }
    
    private Query parseInsert(String sql) {
        // Handle both formats:
        // INSERT INTO users VALUES ('1', 'John', ...)
        // INSERT INTO users (id, name) VALUES ('1', 'John')
        String sqlLower = sql.toLowerCase();
        int intoPos = sqlLower.indexOf("insert into");
        if (intoPos == -1) {
            throw new IllegalArgumentException("Invalid INSERT syntax");
        }
        
        int afterInto = intoPos + "insert into".length();
        String afterIntoStr = sql.substring(afterInto).trim();
        String afterIntoLower = afterIntoStr.toLowerCase();
        
        int valuesPos = afterIntoLower.indexOf("values");
        if (valuesPos == -1) {
            throw new IllegalArgumentException("Missing VALUES clause in INSERT");
        }
        
        String tableAndCols = afterIntoStr.substring(0, valuesPos).trim();
        String valuesStr = afterIntoStr.substring(valuesPos + "values".length()).trim();
        
        // Figure out the table name and columns
        String tableName;
        List<String> columns = new ArrayList<>();
        
        int firstParen = tableAndCols.indexOf('(');
        if (firstParen != -1) {
            // They specified columns, so parse those out
            tableName = tableAndCols.substring(0, firstParen).trim();
            int closeParen = findMatchingParen(tableAndCols, firstParen);
            if (closeParen == -1) {
                throw new IllegalArgumentException("Missing closing parenthesis for column list");
            }
            String columnsStr = tableAndCols.substring(firstParen + 1, closeParen);
            columns = parseColumnList(columnsStr);
        } else {
            // No column list, just go straight to VALUES
            tableName = tableAndCols.trim();
        }
        
        validateIdentifier(tableName, "table name");
        
        // Parse values
        if (!valuesStr.startsWith("(") || !valuesStr.endsWith(")")) {
            throw new IllegalArgumentException("VALUES must be enclosed in parentheses");
        }
        
        String valuesContent = valuesStr.substring(1, valuesStr.length() - 1);
        List<String> values = parseValues(valuesContent);
        
        Map<String, String> rowData = new LinkedHashMap<>();
        
        if (!columns.isEmpty()) {
            if (values.size() != columns.size()) {
                throw new IllegalArgumentException(
                    "Column count (" + columns.size() + ") does not match value count (" + values.size() + ")");
            }
            for (int i = 0; i < columns.size(); i++) {
                rowData.put(columns.get(i), values.get(i));
            }
        } else {
            // No column names given, so use col1, col2, etc. as placeholders
            for (int i = 0; i < values.size(); i++) {
                rowData.put("col" + (i + 1), values.get(i));
            }
        }
        
        return new Query.Builder()
            .setType(Query.Type.INSERT)
            .setTableName(tableName)
            .setValues(rowData)
            .build();
    }
    
    private Query parseSelect(String sql) {
        // Handle SELECT queries - these can get pretty complex with WHERE, ORDER BY, LIMIT
        String sqlLower = sql.toLowerCase();
        
        if (!sqlLower.contains("from")) {
            throw new IllegalArgumentException("SELECT statement must include FROM clause");
        }
        
        int selectEnd = "select".length();
        int fromPos = sqlLower.indexOf("from");
        String selectClause = sql.substring(selectEnd, fromPos).trim();
        
        // Figure out which columns they want
        List<String> selectColumns = new ArrayList<>();
        if (selectClause.trim().equals("*")) {
            // SELECT * means get everything
            selectColumns = null; // null means all columns
        } else {
            selectColumns = parseColumnList(selectClause);
        }
        
        // Extract table name
        String afterFrom = sql.substring(fromPos + "from".length()).trim();
        String tableName;
        String whereClause = null;
        String orderByClause = null;
        String limitClause = null;
        
        // Find WHERE, ORDER BY, LIMIT clauses
        int wherePos = findKeywordPosition(afterFrom.toLowerCase(), "where");
        int orderByPos = findKeywordPosition(afterFrom.toLowerCase(), "order by");
        int limitPos = findKeywordPosition(afterFrom.toLowerCase(), "limit");
        
        if (wherePos != -1) {
            tableName = afterFrom.substring(0, wherePos).trim();
            int whereEnd = (orderByPos != -1 && orderByPos > wherePos) ? orderByPos :
                          (limitPos != -1 && limitPos > wherePos) ? limitPos : afterFrom.length();
            whereClause = afterFrom.substring(wherePos + "where".length(), whereEnd).trim();
        } else if (orderByPos != -1) {
            tableName = afterFrom.substring(0, orderByPos).trim();
            int orderByEnd = (limitPos != -1 && limitPos > orderByPos) ? limitPos : afterFrom.length();
            orderByClause = afterFrom.substring(orderByPos + "order by".length(), orderByEnd).trim();
        } else if (limitPos != -1) {
            tableName = afterFrom.substring(0, limitPos).trim();
            limitClause = afterFrom.substring(limitPos + "limit".length()).trim();
        } else {
            tableName = afterFrom.trim();
        }
        
        validateIdentifier(tableName, "table name");
        
        Query.Builder builder = new Query.Builder()
            .setType(Query.Type.SELECT)
            .setTableName(tableName);
        
        if (selectColumns != null) {
            builder.setSelectColumns(selectColumns);
        }
        
        // Parse WHERE clause
        if (whereClause != null && !whereClause.isEmpty()) {
            parseWhereClause(builder, whereClause);
        }
        
        // Parse ORDER BY clause
        if (orderByClause != null && !orderByClause.isEmpty()) {
            parseOrderByClause(builder, orderByClause);
        }
        
        // Parse LIMIT clause
        if (limitClause != null && !limitClause.isEmpty()) {
            try {
                int limit = Integer.parseInt(limitClause.trim());
                if (limit < 0) {
                    throw new IllegalArgumentException("LIMIT must be non-negative");
                }
                builder.setLimit(limit);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Invalid LIMIT value: " + limitClause);
            }
        }
        
        return builder.build();
    }
    
    private Query parseUpdate(String sql) {
        // UPDATE users SET email = 'new@email.com' WHERE id = '1'
        String sqlLower = sql.toLowerCase();
        
        if (!sqlLower.contains("set")) {
            throw new IllegalArgumentException("UPDATE statement must include SET clause");
        }
        
        int updateEnd = "update".length();
        int setPos = sqlLower.indexOf("set");
        String tableName = sql.substring(updateEnd, setPos).trim();
        validateIdentifier(tableName, "table name");
        
        String afterSet = sql.substring(setPos + "set".length()).trim();
        int wherePos = findKeywordPosition(afterSet.toLowerCase(), "where");
        
        if (wherePos == -1) {
            throw new IllegalArgumentException("UPDATE statement must include WHERE clause for safety");
        }
        
        String setClause = afterSet.substring(0, wherePos).trim();
        String whereClause = afterSet.substring(wherePos + "where".length()).trim();
        
        // Parse SET clause: column = value
        String[] setParts = splitAssignment(setClause);
        if (setParts.length != 2) {
            throw new IllegalArgumentException("SET clause must be in format: column = value");
        }
        String setColumn = setParts[0].trim();
        String setValue = cleanValue(setParts[1].trim());
        
        Query.Builder builder = new Query.Builder()
            .setType(Query.Type.UPDATE)
            .setTableName(tableName)
            .setUpdateClause(setColumn, setValue);
        
        // Parse WHERE clause
        parseWhereClause(builder, whereClause);
        
        return builder.build();
    }
    
    private Query parseDelete(String sql) {
        // DELETE FROM users WHERE id = '1'
        String sqlLower = sql.toLowerCase();
        int fromPos = sqlLower.indexOf("delete from");
        if (fromPos == -1) {
            throw new IllegalArgumentException("Invalid DELETE syntax");
        }
        
        String afterFrom = sql.substring(fromPos + "delete from".length()).trim();
        int wherePos = findKeywordPosition(afterFrom.toLowerCase(), "where");
        
        Query.Builder builder = new Query.Builder()
            .setType(Query.Type.DELETE);
        
        if (wherePos != -1) {
            String tableName = afterFrom.substring(0, wherePos).trim();
            String whereClause = afterFrom.substring(wherePos + "where".length()).trim();
            validateIdentifier(tableName, "table name");
            builder.setTableName(tableName);
            parseWhereClause(builder, whereClause);
        } else {
            // DELETE without WHERE - delete all rows (with warning)
            String tableName = afterFrom.trim();
            validateIdentifier(tableName, "table name");
            builder.setTableName(tableName);
        }
        
        return builder.build();
    }
    
    private Query parseDropTable(String sql) {
        // DROP TABLE users
        int dropEnd = "drop table".length();
        String tableName = sql.substring(dropEnd).trim();
        validateIdentifier(tableName, "table name");
        
        return new Query.Builder()
            .setType(Query.Type.DROP_TABLE)
            .setTableName(tableName)
            .build();
    }
    
    private Query parseShowTables() {
        return new Query.Builder()
            .setType(Query.Type.SHOW_TABLES)
            .build();
    }
    
    private Query parseDescribe(String sql) {
        // DESCRIBE users
        int describeEnd = "describe".length();
        String tableName = sql.substring(describeEnd).trim();
        validateIdentifier(tableName, "table name");
        
        return new Query.Builder()
            .setType(Query.Type.DESCRIBE_TABLE)
            .setTableName(tableName)
            .build();
    }
    
    private void parseWhereClause(Query.Builder builder, String whereClause) {
        // Parse something like: age > '25' or name = 'John'
        // We support: =, !=, >, <, >=, <=, LIKE
        
        whereClause = whereClause.trim();
        Query.WhereOperator operator = Query.WhereOperator.EQUALS;
        String column = null;
        String value = null;
        
        // Figure out which operator they're using
        if (whereClause.contains("!=")) {
            operator = Query.WhereOperator.NOT_EQUALS;
            String[] parts = whereClause.split("!=", 2);
            column = parts[0].trim();
            value = cleanValue(parts[1].trim());
        } else if (whereClause.contains(">=")) {
            operator = Query.WhereOperator.GREATER_EQUAL;
            String[] parts = whereClause.split(">=", 2);
            column = parts[0].trim();
            value = cleanValue(parts[1].trim());
        } else if (whereClause.contains("<=")) {
            operator = Query.WhereOperator.LESS_EQUAL;
            String[] parts = whereClause.split("<=", 2);
            column = parts[0].trim();
            value = cleanValue(parts[1].trim());
        } else if (whereClause.contains(">")) {
            operator = Query.WhereOperator.GREATER_THAN;
            String[] parts = whereClause.split(">", 2);
            column = parts[0].trim();
            value = cleanValue(parts[1].trim());
        } else if (whereClause.contains("<")) {
            operator = Query.WhereOperator.LESS_THAN;
            String[] parts = whereClause.split("<", 2);
            column = parts[0].trim();
            value = cleanValue(parts[1].trim());
        } else if (whereClause.toLowerCase().contains("like")) {
            operator = Query.WhereOperator.LIKE;
            String[] parts = whereClause.toLowerCase().split("like", 2);
            column = whereClause.substring(0, whereClause.toLowerCase().indexOf("like")).trim();
            value = cleanValue(parts[1].trim());
        } else if (whereClause.contains("=")) {
            operator = Query.WhereOperator.EQUALS;
            String[] parts = whereClause.split("=", 2);
            column = parts[0].trim();
            value = cleanValue(parts[1].trim());
        } else {
            throw new IllegalArgumentException("Invalid WHERE clause: " + whereClause);
        }
        
        validateIdentifier(column, "column name");
        builder.setWhereClause(column, operator, value);
    }
    
    private void parseOrderByClause(Query.Builder builder, String orderByClause) {
        orderByClause = orderByClause.trim();
        String[] parts = orderByClause.split("\\s+");
        
        if (parts.length == 0) {
            throw new IllegalArgumentException("ORDER BY clause is empty");
        }
        
        String column = parts[0].trim();
        validateIdentifier(column, "column name");
        
        boolean ascending = true;
        if (parts.length > 1) {
            String direction = parts[1].trim().toLowerCase();
            if (direction.equals("desc")) {
                ascending = false;
            } else if (!direction.equals("asc") && !direction.isEmpty()) {
                throw new IllegalArgumentException("Invalid ORDER BY direction: " + direction);
            }
        }
        
        builder.setOrderBy(column, ascending);
    }
    
    private List<String> parseColumnList(String columnsStr) {
        List<String> columns = new ArrayList<>();
        String[] parts = columnsStr.split(",");
        for (String part : parts) {
            String col = part.trim();
            if (!col.isEmpty()) {
                validateIdentifier(col, "column name");
                columns.add(col);
            }
        }
        return columns;
    }
    
    private List<String> parseValues(String valuesStr) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        char quoteChar = 0;
        
        for (int i = 0; i < valuesStr.length(); i++) {
            char c = valuesStr.charAt(i);
            
            if ((c == '"' || c == '\'') && (i == 0 || valuesStr.charAt(i - 1) != '\\')) {
                if (!inQuotes) {
                    inQuotes = true;
                    quoteChar = c;
                    current.append(c);
                } else if (c == quoteChar) {
                    inQuotes = false;
                    quoteChar = 0;
                    current.append(c);
                } else {
                    current.append(c);
                }
            } else if (c == ',' && !inQuotes) {
                values.add(cleanValue(current.toString().trim()));
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }
        
        if (current.length() > 0) {
            values.add(cleanValue(current.toString().trim()));
        }
        
        return values;
    }
    
    private String[] splitAssignment(String assignment) {
        // Split on = but be careful with quoted strings that might contain =
        int equalsPos = -1;
        boolean inQuotes = false;
        char quoteChar = 0;
        
        for (int i = 0; i < assignment.length(); i++) {
            char c = assignment.charAt(i);
            if ((c == '"' || c == '\'') && (i == 0 || assignment.charAt(i - 1) != '\\')) {
                if (!inQuotes) {
                    inQuotes = true;
                    quoteChar = c;
                } else if (c == quoteChar) {
                    inQuotes = false;
                    quoteChar = 0;
                }
            } else if (c == '=' && !inQuotes) {
                equalsPos = i;
                break;
            }
        }
        
        if (equalsPos == -1) {
            throw new IllegalArgumentException("Missing = in assignment: " + assignment);
        }
        
        return new String[] {
            assignment.substring(0, equalsPos),
            assignment.substring(equalsPos + 1)
        };
    }
    
    private String cleanValue(String value) {
        value = value.trim();
        if ((value.startsWith("'") && value.endsWith("'")) ||
            (value.startsWith("\"") && value.endsWith("\""))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }
    
    private int findMatchingParen(String str, int openPos) {
        int depth = 1;
        for (int i = openPos + 1; i < str.length(); i++) {
            char c = str.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') {
                depth--;
                if (depth == 0) return i;
            }
        }
        return -1;
    }
    
    private int findKeywordPosition(String sql, String keyword) {
        int pos = sql.indexOf(keyword);
        if (pos == -1) return -1;
        
        // Make sure it's actually a keyword and not part of another word
        if (pos > 0 && Character.isLetterOrDigit(sql.charAt(pos - 1))) {
            return -1;
        }
        int endPos = pos + keyword.length();
        if (endPos < sql.length() && Character.isLetterOrDigit(sql.charAt(endPos))) {
            return -1;
        }
        
        return pos;
    }
    
    private void validateIdentifier(String identifier, String type) {
        if (identifier == null || identifier.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid " + type + ": cannot be empty");
        }
        
        identifier = identifier.trim();
        
        // Check for SQL keywords
        if (SQL_KEYWORDS.contains(identifier.toLowerCase())) {
            throw new IllegalArgumentException("Invalid " + type + ": '" + identifier + "' is a reserved keyword");
        }
        
        // Basic validation: alphanumeric and underscore
        if (!identifier.matches("^[a-zA-Z_][a-zA-Z0-9_]*$")) {
            throw new IllegalArgumentException("Invalid " + type + ": '" + identifier + 
                "'. Must start with letter or underscore and contain only letters, numbers, and underscores");
        }
    }
}
