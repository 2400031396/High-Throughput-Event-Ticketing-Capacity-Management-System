
package com.stagefront.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class UserControllerTest {

    private JdbcTemplate jdbcTemplate;
    private UserController userController;

    @BeforeEach
    void setUp() {
        jdbcTemplate = mock(JdbcTemplate.class);
        userController = new UserController(jdbcTemplate);
    }

    @Test
    void testHealth() {
        Map<String, String> result = userController.health();

        assertEquals("UP", result.get("status"));
        assertEquals("user-service", result.get("service"));
    }

    @Test
    void testRegisterSuccess() {
        UserController.Credentials credentials =
                new UserController.Credentials("TestUser", "pass123");

        Map<String, String> result = userController.register(credentials);

        assertEquals("registered", result.get("message"));
        assertEquals("TestUser", result.get("username"));

        verify(jdbcTemplate, times(1))
                .update(anyString(), any(Object[].class));
    }

    @Test
    void testRegisterWithEmptyUsername() {
        UserController.Credentials credentials =
                new UserController.Credentials("", "pass123");

        assertThrows(ResponseStatusException.class,
                () -> userController.register(credentials));

        verify(jdbcTemplate, never())
                .update(anyString(), any(Object[].class));
    }

    @Test
    void testRegisterWithShortPassword() {
        UserController.Credentials credentials =
                new UserController.Credentials("TestUser", "123");

        assertThrows(ResponseStatusException.class,
                () -> userController.register(credentials));

        verify(jdbcTemplate, never())
                .update(anyString(), any(Object[].class));
    }

    @Test
    void testRegisterDuplicateUsername() {
        UserController.Credentials credentials =
                new UserController.Credentials("TestUser", "pass123");

        doThrow(new DuplicateKeyException("Duplicate username"))
                .when(jdbcTemplate)
                .update(anyString(), any(Object[].class));

        assertThrows(ResponseStatusException.class,
                () -> userController.register(credentials));
    }
}
