package engine;

import java.util.Map;
import java.util.List;

public class QueryResult {
    private boolean success;
    private String message;
    private Object data;
    
    private QueryResult(boolean success, String message, Object data) {
        this.success = success;
        this.message = message;
        this.data = data;
    }
    
    public static QueryResult success(String message) {
        return new QueryResult(true, message, null);
    }
    
    public static QueryResult success(Object data) {
        return new QueryResult(true, "Success", data);
    }
    
    public static QueryResult error(String message) {
        return new QueryResult(false, message, null);
    }
    
    // Getters
    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public Object getData() { return data; }
    
    @SuppressWarnings("unchecked")
    public List<Map<String, String>> getResultSet() {
        if (data instanceof List) {
            return (List<Map<String, String>>) data;
        }
        return null;
    }
    
    @SuppressWarnings("unchecked")
    public Map<String, ?> getInfo() {
        if (data instanceof Map) {
            return (Map<String, ?>) data;
        }
        return null;
    }
}