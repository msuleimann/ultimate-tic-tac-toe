package Service;

import jakarta.transaction.Transactional;
import org.example.model.Game;
import org.example.model.Invitation;
import org.example.model.User;
import org.example.repository.InvitationRepository;
import org.example.repository.UserRepository;
import org.example.service.GameService;
import org.example.service.InvitationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvitationServiceTest {

    @Mock
    private InvitationRepository invitationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private GameService gameService;

    @InjectMocks
    private InvitationService invitationService;

    private User sender;
    private User receiver;
    private Invitation invitation;
    private Game game;

    @BeforeEach
    void setUp() {
        sender = new User();
        sender.setId(1L);
        sender.setUsername("sender");

        receiver = new User();
        receiver.setId(2L);
        receiver.setUsername("receiver");

        invitation = new Invitation();
        invitation.setId(1L);
        invitation.setSenderId(1L);
        invitation.setReceiverId(2L);
        invitation.setStatus("pending");
        invitation.setToken(UUID.randomUUID().toString());

        game = new Game();
        game.setId(1L);
        game.setPlayer1(sender);
        game.setPlayer2(receiver);
    }

    @Test
    void sendInvitation_ValidUsers_ShouldCreateInvitation() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findById(2L)).thenReturn(Optional.of(receiver));
        when(invitationRepository.save(any(Invitation.class))).thenReturn(invitation);

        Invitation result = invitationService.sendInvitation(1L, 2L);

        assertNotNull(result);
        assertEquals(1L, result.getSenderId());
        assertEquals(2L, result.getReceiverId());
        assertEquals("pending", result.getStatus());
        assertNotNull(result.getToken());
        verify(invitationRepository).save(any(Invitation.class));
    }

    @Test
    void sendInvitation_SenderNotFound_ShouldThrowException() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> invitationService.sendInvitation(1L, 2L));
    }

    @Test
    void sendInvitation_ReceiverNotFound_ShouldThrowException() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(sender));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> invitationService.sendInvitation(1L, 2L));
    }

    @Test
    void getInvitationByToken_ValidToken_ShouldReturnInvitation() {
        when(invitationRepository.findByToken(invitation.getToken())).thenReturn(Optional.of(invitation));

        Invitation result = invitationService.getInvitationByToken(invitation.getToken());

        assertNotNull(result);
        assertEquals(invitation.getId(), result.getId());
    }

    @Test
    void getInvitationByToken_WithGame_ShouldInitializeGame() {
        invitation.setGame(game);
        when(invitationRepository.findByToken(invitation.getToken())).thenReturn(Optional.of(invitation));

        Invitation result = invitationService.getInvitationByToken(invitation.getToken());

        assertNotNull(result);
        assertNotNull(result.getGame());
        verify(invitationRepository).findByToken(invitation.getToken());
    }

    @Test
    void getInvitationByToken_InvalidToken_ShouldThrowException() {
        when(invitationRepository.findByToken("invalid")).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> invitationService.getInvitationByToken("invalid"));
    }


    @Test
    @Transactional
    void respondToInvitation_AcceptWithExistingGame_ShouldReturnExistingGame() throws IOException {
        invitation.setGame(game);
        when(invitationRepository.findByToken(invitation.getToken())).thenReturn(Optional.of(invitation));

        Game result = invitationService.respondToInvitation(invitation.getToken(), true);

        assertNotNull(result);
        assertEquals(game.getId(), result.getId());
        verify(gameService, never()).initializeGame(anyLong(), anyLong(), any());
    }

    @Test
    @Transactional
    void respondToInvitation_Decline_ShouldNotCreateGame() throws IOException {
        when(invitationRepository.findByToken(invitation.getToken())).thenReturn(Optional.of(invitation));

        Game result = invitationService.respondToInvitation(invitation.getToken(), false);

        assertNull(result);
        assertEquals("declined", invitation.getStatus());
        verify(invitationRepository).save(invitation);
        verify(gameService, never()).initializeGame(anyLong(), anyLong(), any());
    }

    @Test
    @Transactional
    void respondToInvitation_NonPendingInvitation_ShouldThrowException() {
        invitation.setStatus("accepted");
        when(invitationRepository.findByToken(invitation.getToken())).thenReturn(Optional.of(invitation));

        assertThrows(IllegalStateException.class,
                () -> invitationService.respondToInvitation(invitation.getToken(), true));
    }

    @Test
    void checkInvitationStatus_ValidToken_ShouldReturnInvitation() {
        when(invitationRepository.findByToken(invitation.getToken())).thenReturn(Optional.of(invitation));

        Invitation result = invitationService.checkInvitationStatus(invitation.getToken());

        assertNotNull(result);
        assertEquals(invitation.getId(), result.getId());
    }
}