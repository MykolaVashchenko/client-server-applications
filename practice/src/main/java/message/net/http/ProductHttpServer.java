package message.net.http;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import message.net.core.Product;
import message.net.db.MySqlProductDb;
import message.net.db.ProductDb;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.util.Optional;

public class ProductHttpServer {

    private final HttpServer server;
    private final Gson gson = new Gson();
    private final ProductDb db;

    public ProductHttpServer(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        String dbUrl = "jdbc:mysql://localhost:3306/store_db";
        this.db = new MySqlProductDb(dbUrl, "root", "root");
        createEndpoints();
    }

    public void start() { server.start(); }
    public void stop() { server.stop(0); }

    private void createEndpoints() {
        server.createContext("/login", exchange -> {
            if (!"POST".equals(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                return;
            }

            InputStreamReader reader = new InputStreamReader(exchange.getRequestBody());
            JsonObject credentials = gson.fromJson(reader, JsonObject.class);

            String login = credentials.get("login").getAsString();
            String password = credentials.get("password").getAsString();

            if ("admin".equals(login) && "password".equals(password)) {
                Algorithm algorithm = Algorithm.HMAC256(JwtAuthenticator.SECRET_KEY);
                String token = JWT.create()
                        .withIssuer("practice5-server")
                        .sign(algorithm);

                sendResponse(exchange, 200, "{\"token\":\"" + token + "\"}");
            } else {
                sendResponse(exchange, 401, "{\"error\":\"Invalid credentials\"}");
            }
        });

        HttpContext productContext = server.createContext("/products", exchange -> {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            String pathIdStr = path.replace("/products", "").replace("/", "");
            Integer id = null;

            if (!pathIdStr.isEmpty()) {
                try {
                    id = Integer.parseInt(pathIdStr);
                } catch (NumberFormatException e) {
                    sendResponse(exchange, 400, "{\"error\":\"Invalid ID format. Must be a number.\"}");
                    return;
                }
            }

            try {
                switch (method) {
                    case "GET":
                        if (id == null) {
                            sendResponse(exchange, 400, "{\"error\":\"Missing ID\"}");
                            return;
                        }

                        Optional<Product> productOpt = db.getById(id);
                        if (productOpt.isEmpty()) {
                            sendResponse(exchange, 404, "{\"error\":\"Product not found\"}");
                        } else {
                            sendResponse(exchange, 200, gson.toJson(productOpt.get()));
                        }
                        break;

                    case "PUT":
                        Product newProduct = gson.fromJson(new InputStreamReader(exchange.getRequestBody()), Product.class);

                        boolean isNameTaken = db.getAll().stream().anyMatch(p -> p.getName().equals(newProduct.getName()));
                        if (isNameTaken) {
                            sendResponse(exchange, 400, "{\"error\":\"Product with this name already exists\"}");
                            return;
                        }

                        int newId = db.insert(newProduct);
                        newProduct.setId(newId);

                        sendResponse(exchange, 201, gson.toJson(newProduct));
                        break;

                    case "POST":
                        if (id == null || db.getById(id).isEmpty()) {
                            sendResponse(exchange, 404, "{\"error\":\"Product not found\"}");
                            return;
                        }

                        Product updatedProduct = gson.fromJson(new InputStreamReader(exchange.getRequestBody()), Product.class);
                        updatedProduct.setId(id);
                        db.update(updatedProduct);

                        sendResponse(exchange, 200, gson.toJson(updatedProduct));
                        break;

                    case "DELETE":
                        if (id != null && db.deleteById(id) > 0) {
                            sendResponse(exchange, 204, "");
                        } else {
                            sendResponse(exchange, 404, "{\"error\":\"Product not found\"}");
                        }
                        break;

                    default:
                        sendResponse(exchange, 405, "{\"error\":\"Method Not Allowed\"}");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "{\"error\":\"Internal Server Error\"}");
            }
        });

        productContext.setAuthenticator(new JwtAuthenticator());
    }

    private void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        byte[] bytes = response.getBytes();
        exchange.sendResponseHeaders(statusCode, bytes.length == 0 ? -1 : bytes.length);
        if (bytes.length > 0) {
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(bytes);
            }
        }
        exchange.close();
    }

    public static void main(String[] args) throws IOException {
        ProductHttpServer server = new ProductHttpServer(8080);
        server.start();
        System.out.println("Server started on port 8080. Connected to MySQL database.");
    }
}