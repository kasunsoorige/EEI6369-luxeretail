package com.luxeretail.notification;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 *   POST /api/notifications -> send a message (called by the Order Service)
 *   GET  /api/notifications -> list everything sent (the web page shows this)
 */
@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Notification send(@RequestBody NotificationRequest request) {
        return notificationService.send(request);
    }

    @GetMapping
    public List<Notification> getAll() {
        return notificationService.findAll();
    }
}
