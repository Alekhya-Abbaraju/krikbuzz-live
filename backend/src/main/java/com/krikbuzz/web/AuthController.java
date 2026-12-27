package com.krikbuzz.web;

import com.krikbuzz.entity.AppUser;
import com.krikbuzz.entity.UserRole;
import com.krikbuzz.repository.AppUserRepository;
import com.krikbuzz.service.AppUserDetailsService;
import com.krikbuzz.service.JwtService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    public record Signup(@NotBlank @Email String email, @NotBlank @Size(min = 6, max = 72) String password,
                         @NotBlank @Size(max = 60) String name) {}
    public record Login(@NotBlank String email, @NotBlank String password) {}

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final AppUserDetailsService details;
    private final JwtService jwt;

    public AuthController(AppUserRepository users, PasswordEncoder encoder, AppUserDetailsService details, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.details = details;
        this.jwt = jwt;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> signup(@Valid @RequestBody Signup request) {
        String email = request.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        AppUser user = new AppUser();
        user.setEmail(email);
        user.setName(request.name().trim());
        user.setPassword(encoder.encode(request.password()));
        user.setRole(UserRole.FAN); // public signup can never create an admin
        return session(users.save(user));
    }

    @PostMapping("/login")
    public Map<String, Object> login(@Valid @RequestBody Login request) {
        AppUser user = users.findByEmailIgnoreCase(request.email().trim())
                .filter(u -> encoder.matches(request.password(), u.getPassword()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return session(user);
    }

    private Map<String, Object> session(AppUser user) {
        String token = jwt.generateToken(details.loadUserByUsername(user.getEmail()));
        return Map.of("token", token, "user", Map.of("id", user.getId(), "email", user.getEmail(),
                "name", user.getName() == null ? "Fan" : user.getName(), "role", user.getRole().name()));
    }
}
