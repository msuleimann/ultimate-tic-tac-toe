package Service;


import org.example.model.Invitation;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.InvitationRepository;
import org.example.repository.UserRepository;
import org.example.service.GameService;
import org.example.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;



import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;


import org.example.model.Game;

import org.springframework.security.crypto.password.PasswordEncoder;


@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private InvitationRepository invitationRepository;

    @Mock
    private GameRepository gameRepository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private GameService gameService;

    @InjectMocks
    private UserService userService;

    private User user;
    private User adminUser;
    private User bot;
    private Game game;
    private Invitation invitation;

    @BeforeEach
    void setUp() {
        user = new User();
        user.setId(1L);
        user.setUsername("testUser");
        user.setPassword("encodedPassword");
        user.setOnlineStatus(false);
        user.setAdmin(false);
        user.setEmail("user@example.com");

        adminUser = new User();
        adminUser.setId(2L);
        adminUser.setUsername("admin");
        adminUser.setPassword("encodedAdminPassword");
        adminUser.setOnlineStatus(true);
        adminUser.setAdmin(true);
        adminUser.setEmail("admin@example.com");

        bot = new User();
        bot.setId(3L);
        bot.setUsername("Bot");
        bot.setPassword("botpassword");
        bot.setOnlineStatus(true);
        bot.setEmail("bot@example.com");

        game = new Game();
        game.setId(1L);
        game.setPlayer1(user);
        game.setPlayer2(bot);
        game.setState("in-progress");

        invitation = new Invitation();
        invitation.setId(1L);
        invitation.setToken(UUID.randomUUID().toString());
        invitation.setStatus("pending");
        invitation.setGame(game);
    }


    @Test
    void registerUser_NumericUsername_ShouldThrowException() {
        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser("12345", "password", false));
    }

    @Test
    void registerUser_ExistingUsername_ShouldThrowException() {
        when(userRepository.findByUsername("existing")).thenReturn(user);

        assertThrows(IllegalArgumentException.class,
                () -> userService.registerUser("existing", "password", false));
    }


    @Test
    void loginUser_InvalidUsername_ShouldThrowException() {
        when(userRepository.findByUsername("unknown")).thenReturn(null);

        assertThrows(IllegalArgumentException.class,
                () -> userService.loginUser("unknown", "password"));
    }


    @Test
    void logoutUser_ShouldSetOffline() {
        user.setOnlineStatus(true);
        when(userRepository.save(user)).thenReturn(user);

        userService.logoutUser(user);

        assertFalse(user.isOnlineStatus());
        verify(userRepository).save(user);
    }

    @Test
    void findOrCreateBot_ExistingBot_ShouldReturnBot() {
        when(userRepository.findByUsername("Bot")).thenReturn(bot);

        User result = userService.findOrCreateBot();

        assertEquals("Bot", result.getUsername());
        verify(userRepository, never()).save(any());
    }

    @Test
    void findOrCreateBot_NewBot_ShouldCreateAndReturnBot() {
        when(userRepository.findByUsername("Bot")).thenReturn(null);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User newBot = invocation.getArgument(0);
            newBot.setId(4L);
            return newBot;
        });

        User result = userService.findOrCreateBot();

        assertEquals("Bot", result.getUsername());
        assertTrue(result.isOnlineStatus());
        verify(userRepository).save(any(User.class));
    }


    @Test
    void findUserById_ExistingUser_ShouldReturnUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        User result = userService.findUserById(1L);

        assertEquals("testUser", result.getUsername());
    }

    @Test
    void getAllPlayers_ShouldReturnAllUsers() {
        when(userRepository.findAll()).thenReturn(Arrays.asList(user, adminUser));

        List<User> result = userService.getAllPlayers();

        assertEquals(2, result.size());
    }

    @Test
    void updateLastActiveAt_ShouldUpdateTimestamp() {
        LocalDateTime now = LocalDateTime.now();
        when(userRepository.save(user)).thenReturn(user);

        userService.updateLastActiveAt(user);

        assertNotNull(user.getLastActiveAt());
        assertTrue(user.getLastActiveAt().isAfter(now.minusSeconds(1)));
        verify(userRepository).save(user);
    }


    @Test
    void deletePlayerById_ExistingUser_ShouldDelete() {
        when(userRepository.existsById(1L)).thenReturn(true);

        userService.deletePlayerById(1L);

        verify(userRepository).deleteById(1L);
    }
}