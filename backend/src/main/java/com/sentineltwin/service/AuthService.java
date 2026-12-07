package com.sentineltwin.service;

import com.sentineltwin.dto.AuthDtos.LoginRequest;
import com.sentineltwin.dto.AuthDtos.LoginResponse;
import com.sentineltwin.dto.AuthDtos.UserResponse;
import com.sentineltwin.entity.UserAccount;
import com.sentineltwin.exception.ApiException;
import com.sentineltwin.repository.UserAccountRepository;
import com.sentineltwin.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository users;
    private final JwtService jwtService;
    private final CurrentUserService currentUserService;

    public AuthService(AuthenticationManager authenticationManager,
                       UserAccountRepository users,
                       JwtService jwtService,
                       CurrentUserService currentUserService) {
        this.authenticationManager = authenticationManager;
        this.users = users;
        this.jwtService = jwtService;
        this.currentUserService = currentUserService;
    }

    public LoginResponse login(LoginRequest request) {
        try {
            authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username().trim(), request.password()));
        } catch (AuthenticationException exception) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password");
        }
        UserAccount user = users.findByUsername(request.username().trim())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid username or password"));
        return new LoginResponse(jwtService.generate(user), user.getUsername(), user.getFullName(), user.getRole().name());
    }

    public UserResponse currentUser() {
        UserAccount user = currentUserService.require();
        return new UserResponse(user.getUsername(), user.getFullName(), user.getRole().name());
    }
}
