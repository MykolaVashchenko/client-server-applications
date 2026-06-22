package message.net.http;

import io.restassured.RestAssured;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.hamcrest.Matchers.*;

class ProductHttpServerTest {
    private ProductHttpServer server;
    private String token;

    @BeforeEach
    void start() throws IOException {
        server = new ProductHttpServer(8181);
        server.start();
        RestAssured.port = 8181;
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();

        token = RestAssured.given()
                .body("{\"login\":\"admin\", \"password\":\"password\"}")
                .when()
                .post("/login")
                .then()
                .statusCode(200)
                .extract().path("token");
    }

    @AfterEach
    void cleanUp() {
        server.stop();
    }

    @Test
    void shouldReturn401WithoutToken() {
        RestAssured.given()
                .when()
                .get("/products/1")
                .then()
                .statusCode(401);
    }

    @Test
    void shouldReturn401WithInvalidToken() {
        String fakeToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.invalid.token.signature";

        RestAssured.given()
                .header("Authorization", "Bearer " + fakeToken)
                .when()
                .get("/products/1")
                .then()
                .statusCode(401);
    }

    @Test
    void shouldCreateAndGetProduct() {
        String productJson = "{\"name\":\"MacBook\", \"category\":\"Electronics\", \"quantity\":5, \"price\":1200.0}";

        int productId = RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .body(productJson)
                .when()
                .put("/products")
                .then()
                .statusCode(201)
                .body("name", equalTo("MacBook"))
                .body("quantity", equalTo(5))
                .extract().path("id");

        RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/products/" + productId)
                .then()
                .statusCode(200)
                .body("category", equalTo("Electronics"));
    }

    @Test
    void shouldFailCreatingProductWithDuplicateName() {
        String productJson = "{\"name\":\"iPhone\", \"category\":\"Electronics\", \"quantity\":10, \"price\":500.0}";

        RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .body(productJson)
                .when()
                .put("/products")
                .then()
                .statusCode(201);

        RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .body(productJson)
                .when()
                .put("/products")
                .then()
                .statusCode(400);
    }

    @Test
    void shouldUpdateProduct() {
        int productId = RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .body("{\"name\":\"Old Name\", \"category\":\"Furniture\", \"quantity\":1, \"price\":100.0}")
                .when()
                .put("/products")
                .then()
                .statusCode(201)
                .extract().path("id");

        RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .body("{\"name\":\"Chair\", \"category\":\"Furniture\", \"quantity\":2, \"price\":200.0}")
                .when()
                .post("/products/" + productId)
                .then()
                .statusCode(200)
                .body("name", equalTo("Chair"))
                .body("quantity", equalTo(2))
                .body("price", equalTo(200.0f));
    }

    @Test
    void shouldDeleteProduct() {
        int productId = RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .body("{\"name\":\"To Delete\", \"category\":\"Furniture\", \"quantity\":1, \"price\":10.0}")
                .when()
                .put("/products")
                .then()
                .statusCode(201)
                .extract().path("id");

        RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .when()
                .delete("/products/" + productId)
                .then()
                .statusCode(204);

        RestAssured.given()
                .header("Authorization", "Bearer " + token)
                .when()
                .get("/products/" + productId)
                .then()
                .statusCode(404);
    }
}