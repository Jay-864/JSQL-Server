package model;

public enum DataType {
    STRING,
    INTEGER,
    DOUBLE;
    
    public static DataType inferType(String value) {
        if (value == null || value.isEmpty()) {
            return STRING;
        }
        
        // See if it's a whole number
        try {
            Long.parseLong(value);
            return INTEGER;
        } catch (NumberFormatException e) {
            // Nope, not an integer
        }
        
        // Maybe it's a decimal number?
        try {
            Double.parseDouble(value);
            return DOUBLE;
        } catch (NumberFormatException e) {
            // Nope, just text
        }
        
        return STRING;
    }
    
    public static boolean isNumeric(DataType type) {
        return type == INTEGER || type == DOUBLE;
    }
    
    public static Comparable<?> parseValue(String value, DataType type) {
        if (value == null) {
            return null;
        }
        
        switch (type) {
            case INTEGER:
                try {
                    return Long.parseLong(value);
                } catch (NumberFormatException e) {
                    return 0L;
                }
            case DOUBLE:
                try {
                    return Double.parseDouble(value);
                } catch (NumberFormatException e) {
                    return 0.0;
                }
            case STRING:
            default:
                return value;
        }
    }
    
    @SuppressWarnings("unchecked")
    public static int compareValues(String value1, String value2, DataType type) {
        if (value1 == null && value2 == null) return 0;
        if (value1 == null) return -1;
        if (value2 == null) return 1;
        
        if (isNumeric(type)) {
            Comparable<?> comp1 = parseValue(value1, type);
            Comparable<?> comp2 = parseValue(value2, type);
            return ((Comparable<Object>) comp1).compareTo((Object) comp2);
        } else {
            return value1.compareTo(value2);
        }
    }
}

