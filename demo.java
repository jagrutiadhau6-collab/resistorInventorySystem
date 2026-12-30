
import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class demo {

    static String CSV_FILE =
        "Electronics Lab Inventory - Resistor.csv";

    public static void main(String[] args) throws Exception {

       
        HttpServer server = HttpServer.create(
            new InetSocketAddress("127.0.0.1", 0), 0
        );

       server.createContext("/", exchange ->
            sendFile(exchange, "index.html", "text/html"));

   
        server.createContext("/style.css", exchange ->
            sendFile(exchange, "style.css", "text/css"));

     
        server.createContext("/script.js", exchange ->
            sendFile(exchange, "script.js", "application/javascript"));

       
        server.createContext("/api/inventory", exchange -> {

            try {

                List<String[]> records = readCSV();

                System.out.println(
                    "Total Records: " + records.size()
                );

                StringBuilder json = new StringBuilder("[");

                for (int i = 0; i < records.size(); i++) {

                    String[] r = records.get(i);

                    if (i > 0) {
                        json.append(",");
                    }

                    json.append("{")
                        .append("\"uniqueCode\":").append(jsonText(r[0])).append(",")
                        .append("\"category\":").append(jsonText(r[1])).append(",")
                        .append("\"package\":").append(jsonText(r[2])).append(",")
                        .append("\"value\":").append(jsonText(r[3])).append(",")
                        .append("\"location\":").append(jsonText(r[4])).append(",")
                        .append("\"quantity\":").append(jsonText(r[5])).append(",")
                        .append("\"quantityNumber\":").append(number(r[5])).append(",")
                        .append("\"datasheetUrl\":").append(jsonText(r[6]))
                        .append("}");
                }

                json.append("]");

                sendText(
                    exchange,
                    json.toString(),
                    "application/json; charset=UTF-8",
                    200
                );

            } catch (Exception e) {

                e.printStackTrace();

                sendText(
                    exchange,
                    "{\"error\":\"Unable to read CSV file\"}",
                    "application/json; charset=UTF-8",
                    500
                );
            }
        });

        server.start();

        System.out.println("Website started successfully!");

        System.out.println(
            "Open http://127.0.0.1:" +
            server.getAddress().getPort()
        );
    }


 
    static List<String[]> readCSV() throws IOException {

        String csv = Files.readString(
            Path.of(CSV_FILE),
            StandardCharsets.UTF_8
        );

      
        if (csv.startsWith("\uFEFF")) {
            csv = csv.substring(1);
        }

        List<String[]> rows = parseCSV(csv);

        Map<String, Integer> columns = new HashMap<>();

        int headerRow = -1;

        // Find the header row
        for (int i = 0; i < rows.size(); i++) {

            String[] row = rows.get(i);

            Map<String, Integer> current = new HashMap<>();

            for (int j = 0; j < row.length; j++) {

                String name = row[j].trim()
                    .toLowerCase(Locale.ROOT);

                if (!name.isEmpty()) {
                    current.put(name, j);
                }
            }

            if (current.containsKey("unique code")
                    && current.containsKey("category")
                    && current.containsKey("package")
                    && current.containsKey("value")
                    && current.containsKey("location")
                    && current.containsKey("quantity")
                    && current.containsKey("datasheet url")) {

                headerRow = i;
                columns = current;
                break;
            }
        }

        if (headerRow == -1) {
            throw new IOException("CSV headings not found");
        }

        List<String[]> records = new ArrayList<>();

       
        for (int i = headerRow + 1; i < rows.size(); i++) {

            String[] row = rows.get(i);

            String[] record = {

                getColumn(row, columns, "unique code"),
                getColumn(row, columns, "category"),
                getColumn(row, columns, "package"),
                getColumn(row, columns, "value"),
                getColumn(row, columns, "location"),
                getColumn(row, columns, "quantity"),
                getColumn(row, columns, "datasheet url")

            };

            if (!isEmptyRow(record)) {
                records.add(record);
            }
        }

        return records;
    }


   
    static String getColumn(
        String[] row,
        Map<String, Integer> columns,
        String name
    ) {

        int index = columns.getOrDefault(name, -1);

        if (index >= 0 && index < row.length) {
            return row[index];
        }

        return "";
    }


    static List<String[]> parseCSV(String csv) {

        List<String[]> rows = new ArrayList<>();

        List<String> row = new ArrayList<>();

        StringBuilder field = new StringBuilder();

        boolean inQuotes = false;

        for (int i = 0; i < csv.length(); i++) {

            char c = csv.charAt(i);

            if (c == '"') {

                if (inQuotes
                        && i + 1 < csv.length()
                        && csv.charAt(i + 1) == '"') {

                    field.append('"');
                    i++;

                } else {

                    inQuotes = !inQuotes;
                }
            }

            else if (c == ',' && !inQuotes) {

                row.add(field.toString());

                field.setLength(0);
            }

            else if ((c == '\n' || c == '\r') && !inQuotes) {

                row.add(field.toString());

                field.setLength(0);

                rows.add(row.toArray(new String[0]));

                row = new ArrayList<>();

                if (c == '\r'
                        && i + 1 < csv.length()
                        && csv.charAt(i + 1) == '\n') {

                    i++;
                }
            }

            else {

                field.append(c);
            }
        }

       
        if (field.length() > 0 || !row.isEmpty()) {

            row.add(field.toString());

            rows.add(row.toArray(new String[0]));
        }

        return rows;
    }


    // Check empty rows
    static boolean isEmptyRow(String[] row) {

        for (String item : row) {

            if (item != null && !item.trim().isEmpty()) {
                return false;
            }
        }

        return true;
    }


    // Convert quantity into number
    static int number(String value) {

        try {
            return Integer.parseInt(value.trim());
        } catch (Exception e) {
            return 0;
        }
    }


    // Convert text into JSON
    static String jsonText(String value) {

        if (value == null) {
            value = "";
        }

        StringBuilder result = new StringBuilder("\"");

        for (int i = 0; i < value.length(); i++) {

            char c = value.charAt(i);

            switch (c) {

                case '"':
                    result.append("\\\"");
                    break;

                case '\\':
                    result.append("\\\\");
                    break;

                case '\n':
                    result.append("\\n");
                    break;

                case '\r':
                    result.append("\\r");
                    break;

                case '\t':
                    result.append("\\t");
                    break;

                case '\b':
                    result.append("\\b");
                    break;

                case '\f':
                    result.append("\\f");
                    break;

                default:

                    if (c < 32) {
                        result.append(
                            String.format("\\u%04x", (int) c)
                        );
                    } else {
                        result.append(c);
                    }
            }
        }

        result.append("\"");

        return result.toString();
    }


    // Send HTML, CSS and JavaScript files
    static void sendFile(
        HttpExchange exchange,
        String fileName,
        String type
    ) throws IOException {

        byte[] data = Files.readAllBytes(Path.of(fileName));

        exchange.getResponseHeaders().set(
            "Content-Type", type + "; charset=UTF-8"
        );

        exchange.sendResponseHeaders(200, data.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }


    // Send response
    static void sendText(
        HttpExchange exchange,
        String text,
        String type,
        int status
    ) throws IOException {

        byte[] data = text.getBytes(StandardCharsets.UTF_8);

        exchange.getResponseHeaders().set(
            "Content-Type", type
        );

        exchange.sendResponseHeaders(status, data.length);

        try (OutputStream out = exchange.getResponseBody()) {
            out.write(data);
        }
    }
}

