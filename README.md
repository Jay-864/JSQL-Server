# JSQL Server

A simple in-memory SQL-like database written in Java. Perfect for learning how databases work or for quick prototyping.

## Quick Start

```bash
# Compile
javac -d build/classes -sourcepath src src/engine/*.java src/model/*.java src/parser/*.java src/server/*.java src/storage/*.java src/Main.java

# Run demo
java -cp build/classes Main

# Run interactive CLI
java -cp build/classes Main --cli
```

## What It Does

This is a lightweight database that runs entirely in memory. You can:
- Create tables
- Insert, update, and delete data
- Query data with WHERE clauses, ORDER BY, and LIMIT
- Use operators like `=`, `!=`, `>`, `<`, `>=`, `<=`, and `LIKE`

## Example Usage

```sql
-- Create a table
CREATE TABLE users (id, name, email, age)

-- Insert some data
INSERT INTO users VALUES ('1', 'John Doe', 'john@example.com', '25')
INSERT INTO users VALUES ('2', 'Jane Smith', 'jane@example.com', '30')

-- Query the data
SELECT * FROM users WHERE age > '25'
SELECT name, email FROM users ORDER BY age DESC LIMIT 5

-- Update data
UPDATE users SET email = 'new@email.com' WHERE id = '1'

-- Delete data
DELETE FROM users WHERE id = '2'
```

## Features

- **SQL-like syntax** - Familiar commands if you know SQL
- **Type inference** - Automatically figures out if something is a number or text
- **Thread-safe** - Can handle multiple operations safely
- **No dependencies** - Just pure Java

## Project Structure

```
src/
├── engine/      # Query execution logic
├── model/       # Data structures (Table, Row, DataType)
├── parser/      # SQL string parsing
├── server/      # CLI interface
└── storage/     # In-memory storage
```

## Requirements

- Java 11 or higher