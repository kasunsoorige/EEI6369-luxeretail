package com.luxeretail.order;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Sends real HTTP requests to a small fake server that plays the other services. */
class ServiceClientsTest {

    private HttpServer server;
    private String url;

    private volatile int replyStatus = 200;
    private volatile String replyBody = "{}";
    private volatile String receivedRequest;
    private volatile String receivedBody;

    @BeforeEach
    void startFakeService() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            receivedRequest = exchange.getRequestMethod() + " " + exchange.getRequestURI();
            receivedBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            byte[] reply = replyBody.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(replyStatus, reply.length);
            exchange.getResponseBody().write(reply);
            exchange.close();
        });
        server.start();
        url = "http://" + server.getAddress().getAddress().getHostAddress()
                + ":" + server.getAddress().getPort();
    }

    @AfterEach
    void stopFakeService() {
        server.stop(0);
    }

    @Test
    void readsProduct() {
        replyBody = """
                {"id": 1, "name": "Galaxy Phone", "description": "Phone", "price": 250000.00, "active": true}
                """;

        ProductClient.ProductInfo product = new ProductClient(url).getProduct(1L);

        assertThat(receivedRequest).isEqualTo("GET /api/products/1");
        assertThat(product.name()).isEqualTo("Galaxy Phone");
        assertThat(product.price()).isEqualByComparingTo("250000.00");
    }

    @Test
    void unknownProductIsNotFound() {
        replyStatus = 404;
        ProductClient client = new ProductClient(url);

        assertThatThrownBy(() -> client.getProduct(99L))
                .isInstanceOfSatisfying(ResponseStatusException.class, e ->
                        assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    @Test
    void sendsInventoryRequests() {
        InventoryClient client = new InventoryClient(url);

        client.reserve(7L, 1L, 2);
        assertThat(receivedRequest).isEqualTo("POST /api/inventory/reserve");
        assertThat(receivedBody).contains("\"orderId\":7", "\"productId\":1", "\"quantity\":2");

        client.confirm(7L);
        assertThat(receivedRequest).isEqualTo("POST /api/inventory/confirm");
        assertThat(receivedBody).isEqualTo("{\"orderId\":7}");

        client.release(8L);
        assertThat(receivedRequest).isEqualTo("POST /api/inventory/release");
        assertThat(receivedBody).isEqualTo("{\"orderId\":8}");
    }

    @Test
    void inventoryConflictMeansOutOfStock() {
        replyStatus = 409;
        replyBody = "{\"message\":\"only 1 left\"}";
        InventoryClient client = new InventoryClient(url);

        assertThatThrownBy(() -> client.reserve(7L, 1L, 2))
                .isInstanceOf(InventoryClient.OutOfStockException.class)
                .hasMessageContaining("only 1 left");
    }

    @Test
    void inventoryFailureIsNotReportedAsOutOfStock() {
        replyStatus = 500;
        InventoryClient client = new InventoryClient(url);

        assertThatThrownBy(() -> client.reserve(7L, 1L, 2))
                .isInstanceOf(HttpServerErrorException.class);
    }

    @Test
    void sendsPaymentAndReadsTheResult() {
        replyBody = "{\"id\":3,\"orderId\":7,\"status\":\"SUCCESS\",\"message\":\"Approved\"}";

        PaymentClient.PaymentResult result =
                new PaymentClient(url).pay(7L, "kasun", new BigDecimal("250000.00"));

        assertThat(receivedRequest).isEqualTo("POST /api/payments/process");
        assertThat(receivedBody).contains("\"orderId\":7", "\"customerId\":\"kasun\"", "\"amount\":250000.00");
        assertThat(result.succeeded()).isTrue();
    }

    @Test
    void sendsNotification() {
        new NotificationClient(url).send("kasun", 7L, "ORDER_CONFIRMED", "Thank you");

        assertThat(receivedRequest).isEqualTo("POST /api/notifications");
        assertThat(receivedBody).contains(
                "\"customerId\":\"kasun\"", "\"orderId\":7",
                "\"type\":\"ORDER_CONFIRMED\"", "\"message\":\"Thank you\"");
    }
}
