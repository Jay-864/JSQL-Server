package server;

import storage.InMemoryStorage;
import engine.QueryEngine;
import engine.QueryResult;
import parser.QueryParser;
import java.util.Scanner;

public class DatabaseServer {
    private QueryEngine queryEngine;
    private QueryParser queryParser;
    
    public DatabaseServer() {
        this.queryEngine = new QueryEngine(new InMemoryStorage());
        this.queryParser = new QueryParser();
    }
    
    public void startInteractive() {
        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Simple SQL Server ===");
        System.out.println("Type 'exit' to quit, 'help' for commands\n");
        
        while (true) {
            System.out.print("sql> ");
            String input = scanner.nextLine().trim();
            
            if (input.equalsIgnoreCase("exit")) {
                break;
            } else if (input.equalsIgnoreCase("help")) {
                printHelp();
                continue;
            } else if (input.isEmpty()) {
                continue;
            }
            
            try {
                var query = queryParser.parse(input);
                QueryResult result = queryEngine.execute(query);
                
                if (result.isSuccess()) {
                    System.out.println("✓ " + result.getMessage());
                    
                    // Show the results nicely formatted
                    if (result.getResultSet() != null) {
                        displayResultSet(result.getResultSet());
                    } else if (result.getInfo() != null) {
                        displayInfo(result.getInfo());
                    }
                } else {
                    System.out.println("✗ " + result.getMessage());
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
        
        scanner.close();
        System.out.println("Goodbye!");
    }
    
    private void displayResultSet(java.util.List<java.util.Map<String, String>> resultSet) {
        if (resultSet.isEmpty()) {
            System.out.println("No rows found.");
            return;
        }
        
        // Figure out what columns we're dealing with
        java.util.Set<String> columns = resultSet.get(0).keySet();
        
        // Print a nice header
        System.out.println("\n" + String.join("\t", columns));
        System.out.println("-".repeat(columns.size() * 15));
        
        // Then print each row
        for (var row : resultSet) {
            for (String column : columns) {
                System.out.print(row.get(column) + "\t");
            }
            System.out.println();
        }
        System.out.println();
    }
    
    private void displayInfo(java.util.Map<String, ?> info) {
        for (var entry : info.entrySet()) {
            System.out.println(entry.getKey() + ": " + entry.getValue());
        }
        System.out.println();
    }
    
    private void printHelp() {
        System.out.println("\n=== Available SQL Commands ===");
        System.out.println("\nTable Management:");
        System.out.println("  CREATE TABLE table_name (col1, col2, ...)");
        System.out.println("  DROP TABLE table_name");
        System.out.println("  SHOW TABLES");
        System.out.println("  DESCRIBE table_name");
        
        System.out.println("\nData Manipulation:");
        System.out.println("  INSERT INTO table_name VALUES ('val1', 'val2', ...)");
        System.out.println("  INSERT INTO table_name (col1, col2) VALUES ('val1', 'val2')");
        
        System.out.println("\nQuery:");
        System.out.println("  SELECT * FROM table_name");
        System.out.println("  SELECT col1, col2 FROM table_name");
        System.out.println("  SELECT * FROM table_name WHERE col = 'value'");
        System.out.println("  SELECT * FROM table_name WHERE col > 'value'");
        System.out.println("  SELECT * FROM table_name WHERE col != 'value'");
        System.out.println("  SELECT * FROM table_name WHERE col LIKE '%pattern%'");
        System.out.println("  SELECT * FROM table_name ORDER BY col ASC");
        System.out.println("  SELECT * FROM table_name ORDER BY col DESC");
        System.out.println("  SELECT * FROM table_name LIMIT 10");
        System.out.println("  SELECT * FROM table_name WHERE col = 'value' ORDER BY col DESC LIMIT 5");
        
        System.out.println("\nUpdate & Delete:");
        System.out.println("  UPDATE table_name SET col = 'value' WHERE col = 'value'");
        System.out.println("  DELETE FROM table_name WHERE col = 'value'");
        System.out.println("  DELETE FROM table_name  (deletes all rows)");
        
        System.out.println("\nWHERE Operators:");
        System.out.println("  =, !=, >, <, >=, <=, LIKE");
        
        System.out.println("\nOther:");
        System.out.println("  EXIT - Exit the program");
        System.out.println("  HELP - Show this help\n");
    }
    
    // You can also use this programmatically if you want
    public QueryResult execute(String sql) {
        try {
            var query = queryParser.parse(sql);
            return queryEngine.execute(query);
        } catch (Exception e) {
            return QueryResult.error(e.getMessage());
        }
    }
}