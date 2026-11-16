package com.eventosestadio.ticketing.auth;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class CurrentAccountController {

    @GetMapping("/api/me")
    public Map<String, String> currentAccount(Authentication authentication) {
        UserAccount account = (UserAccount) authentication.getPrincipal();
        return Map.of("username", account.getUsername(), "role", account.getRole().name());
    }
}
