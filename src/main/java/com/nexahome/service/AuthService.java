package com.nexahome.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nexahome.dto.AuthDtos.AuthResponse;
import com.nexahome.dto.AuthDtos.LoginRequest;
import com.nexahome.dto.AuthDtos.MeResponse;
import com.nexahome.dto.AuthDtos.RegisterRequest;
import com.nexahome.dto.AuthDtos.UserDto;
import com.nexahome.entity.User;
import com.nexahome.exception.ApiException;
import com.nexahome.exception.ConflictException;
import com.nexahome.exception.NotFoundException;
import com.nexahome.repository.UserRepository;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final HouseholdService householdService;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, JwtService jwtService,
                       HouseholdService householdService) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.householdService = householdService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().toLowerCase();
        if (users.existsByEmail(email)) {
            throw new ConflictException("EMAIL_TAKEN", "An account with this email already exists");
        }
        User user = users.save(new User(null, req.name().trim(), email, passwordEncoder.encode(req.password())));
        return new AuthResponse(jwtService.issueToken(user), toDto(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        User user = users.findByEmail(req.email().toLowerCase())
                .filter(u -> passwordEncoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "BAD_CREDENTIALS",
                        "Email or password is incorrect"));
        return new AuthResponse(jwtService.issueToken(user), toDto(user));
    }

    @Transactional(readOnly = true)
    public MeResponse me(String userId) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User", userId));
        return new MeResponse(toDto(user), householdService.listForUser(userId));
    }

    static UserDto toDto(User user) {
        return new UserDto(user.getId(), user.getName(), user.getEmail());
    }
}
