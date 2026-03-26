package com.banking.transaction_api.controller;

import com.banking.transaction_api.model.Transaction;
import com.banking.transaction_api.model.User;
import com.banking.transaction_api.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // ── POST /api/auth/register ──
    @PostMapping("/auth/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String token = userService.register(
                body.get("fullName"),
                body.get("email"),
                body.get("password")
        );
        return ResponseEntity.ok(Map.of("token", token));
    }

    // ── POST /api/auth/login ──
    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String token = userService.login(
                body.get("email"),
                body.get("password")
        );
        return ResponseEntity.ok(Map.of("token", token));
    }

    // ── POST /api/transact ──
    @PostMapping("/transact")
    public ResponseEntity<?> transact(@RequestBody Map<String, String> body,
                                       Authentication auth) {
        String email = auth.getName();
        String type = body.get("type");
        BigDecimal amount = new BigDecimal(body.get("amount"));

        User user;
        if ("DEPOSIT".equalsIgnoreCase(type)) {
            user = userService.deposit(email, amount);
        } else if ("WITHDRAWAL".equalsIgnoreCase(type)) {
            user = userService.withdraw(email, amount);
        } else {
            return ResponseEntity.badRequest().body(Map.of("error", "Type must be DEPOSIT or WITHDRAWAL"));
        }

        return ResponseEntity.ok(Map.of(
                "message", type + " successful",
                "newBalance", user.getBalance()
        ));
    }

    // ── GET /api/balance ──
    @GetMapping("/balance")
    public ResponseEntity<?> balance(Authentication auth) {
        BigDecimal balance = userService.getBalance(auth.getName());
        return ResponseEntity.ok(Map.of("balance", balance));
    }

    // ── GET /api/history ──
    @GetMapping("/history")
    public ResponseEntity<?> history(Authentication auth) {
        List<Transaction> history = userService.getHistory(auth.getName());
        return ResponseEntity.ok(history);
    }
}