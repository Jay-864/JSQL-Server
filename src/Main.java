import server.DatabaseServer;
import engine.QueryResult;
import java.util.Map;
import java.util.List;

public class Main {
    public static void main(String[] args) {
        DatabaseServer server = new DatabaseServer();
        
        if (args.length > 0 && args[0].equals("--cli")) {
            // Fire up the interactive CLI if they want it
            server.startInteractive();
        } else {
            // Otherwise just run the demo to show off what this thing can do
            runDemo(server);
        }
    }
    
    private static void runDemo(DatabaseServer server) {
        System.out.println("=== JSQL Server Enhanced Demo ===\n");
        
        // Let's start by creating a table
        System.out.println("1. Creating 'users' table:");
        QueryResult result1 = server.execute(
            "CREATE TABLE users (id, name, email, age)"
        );
        System.out.println(result1.getMessage() + "\n");
        
        // Now let's add some sample data
        System.out.println("2. Inserting data:");
        server.execute("INSERT INTO users VALUES ('1', 'John Doe', 'john@example.com', '25')");
        server.execute("INSERT INTO users VALUES ('2', 'Jane Smith', 'jane@example.com', '30')");
        server.execute("INSERT INTO users VALUES ('3', 'Bob Johnson', 'bob@example.com', '28')");
        server.execute("INSERT INTO users VALUES ('4', 'Alice Williams', 'alice@example.com', '35')");
        server.execute("INSERT INTO users VALUES ('5', 'Charlie Brown', 'charlie@example.com', '22')");
        System.out.println("   Inserted 5 rows\n");
        
        // Grab everything we just inserted
        System.out.println("3. Selecting all users:");
        QueryResult result3 = server.execute("SELECT * FROM users");
        displayResult(result3);
        
        // Only get the columns we care about
        System.out.println("4. Selecting specific columns (name, email):");
        QueryResult result4 = server.execute("SELECT name, email FROM users");
        displayResult(result4);
        
        // Time to filter some data
        System.out.println("5. Finding users older than 25:");
        QueryResult result5 = server.execute("SELECT * FROM users WHERE age > '25'");
        displayResult(result5);
        
        System.out.println("6. Finding users not named 'John Doe':");
        QueryResult result6 = server.execute("SELECT * FROM users WHERE name != 'John Doe'");
        displayResult(result6);
        
        // Pattern matching is pretty useful too
        System.out.println("7. Finding users with email containing 'example':");
        QueryResult result7 = server.execute("SELECT * FROM users WHERE email LIKE '%example%'");
        displayResult(result7);
        
        // Let's sort things
        System.out.println("8. Selecting users ordered by age (ascending):");
        QueryResult result8 = server.execute("SELECT * FROM users ORDER BY age ASC");
        displayResult(result8);
        
        // Only get a few results
        System.out.println("9. Selecting first 2 users:");
        QueryResult result9 = server.execute("SELECT * FROM users LIMIT 2");
        displayResult(result9);
        
        // Mix and match - filter, sort, and limit all at once
        System.out.println("10. Finding users older than 25, ordered by age DESC, limit 2:");
        QueryResult result10 = server.execute("SELECT name, age FROM users WHERE age > '25' ORDER BY age DESC LIMIT 2");
        displayResult(result10);
        
        // Change some data
        System.out.println("11. Updating John's email:");
        server.execute("UPDATE users SET email = 'john.doe@newexample.com' WHERE id = '1'");
        System.out.println("   Update completed\n");
        
        // Make sure it actually changed
        System.out.println("12. Verifying update:");
        QueryResult result12 = server.execute("SELECT * FROM users WHERE id = '1'");
        displayResult(result12);
        
        // See what tables we have
        System.out.println("13. Showing all tables:");
        QueryResult result13 = server.execute("SHOW TABLES");
        displayResult(result13);
        
        // Get the table structure
        System.out.println("14. Describing users table:");
        QueryResult result14 = server.execute("DESCRIBE users");
        displayResult(result14);
        
        System.out.println("=== Demo Complete ===");
    }
    
    private static void displayResult(QueryResult result) {
        if (result.isSuccess()) {
            System.out.println("✓ " + result.getMessage());
            
            // Show the actual data if we got any
            List<Map<String, String>> resultSet = result.getResultSet();
            if (resultSet != null) {
                for (Map<String, String> row : resultSet) {
                    System.out.println("  " + row);
                }
            }
            
            // Or show metadata if that's what we got
            Map<String, ?> info = result.getInfo();
            if (info != null) {
                System.out.println("  " + info);
            }
        } else {
            System.out.println("✗ " + result.getMessage());
        }
        System.out.println();
    }
}

