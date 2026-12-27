package com.luxeretail.notification;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Calls the REST API against the in-memory database; each test is rolled back afterwards. */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class NotificationApiTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private NotificationService service;

    private MockMvc api;

    @BeforeEach
    void setUp() {
        api = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void sendsWithDefaultTypeAndListsIt() throws Exception {
        api.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"customerId": "kasun", "orderId": 1, "message": "Hello"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("ORDER_UPDATE"));

        api.perform(get("/api/notifications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void invalidNotificationIsRejected() throws Exception {
        api.perform(post("/api/notifications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void sameOrderAndTypeIsSentOnlyOnce() {
        Notification first = service.send(new NotificationRequest("kasun", 1L, "confirmed", "Hello"));
        Notification retry = service.send(new NotificationRequest("kasun", 1L, " CONFIRMED ", "Hello"));

        assertThat(retry.id()).isEqualTo(first.id());
        assertThat(service.findAll()).hasSize(1);
    }

    @Test
    void marksAsReadAndStaysRead() throws Exception {
        Long id = service.send(new NotificationRequest("kasun", 1L, " ", "Hello")).id();

        api.perform(get("/api/notifications/" + id)).andExpect(jsonPath("$.isRead").value(false));

        for (int attempt = 0; attempt < 2; attempt++) {
            api.perform(patch("/api/notifications/" + id + "/read"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.isRead").value(true));
        }
    }

    @Test
    void unknownNotificationIsNotFound() throws Exception {
        api.perform(get("/api/notifications/999")).andExpect(status().isNotFound());
        api.perform(patch("/api/notifications/999/read")).andExpect(status().isNotFound());
    }

    @Test
    void simultaneousRetryReturnsTheFirstNotification() {
        Notification saved = new Notification(5L, "kasun", 1L, "CONFIRMED", "Hello", false, Instant.now());
        NotificationRepository repository = mock(NotificationRepository.class);
        when(repository.findByOrderIdAndType(1L, "CONFIRMED"))
                .thenReturn(Optional.empty(), Optional.of(saved));
        when(repository.save(any())).thenThrow(new DuplicateKeyException("order and type"));

        Notification result = new NotificationService(repository)
                .send(new NotificationRequest("kasun", 1L, "CONFIRMED", "Hello"));

        assertThat(result).isEqualTo(saved);
    }
}
