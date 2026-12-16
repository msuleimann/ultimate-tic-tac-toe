
package org.example;

import org.example.config.GameWebSocketHandler;
import org.example.dto.GameDTO;
import org.example.model.Game;
import org.example.model.Invitation;
import org.example.model.User;
import org.example.repository.GameRepository;
import org.example.repository.UserRepository;
import org.example.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.core.env.Environment;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.reader.EndOfFileException;

@SpringBootApplication
public class TicTacToeApplication implements CommandLineRunner {

    @Autowired
    private GameService gameService;

    @Autowired
    private UserService userService;

    @Autowired
    private BoardService boardService;

    @Autowired
    private MoveService moveService;

    @Autowired
    private TurnService turnService;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private StatisticService statisticService;

    @Autowired
    private GameWebSocketHandler gameWebSocketHandler;

    @Autowired
    private InvitationService invitationService;

    @Autowired
    private UserRepository userRepository;


    @Autowired
    private Environment environment;

    // Create a static (or instance) field for the LineReader.
    private final LineReader lineReader = LineReaderBuilder.builder().build();

    public static void main(String[] args) {
        SpringApplication.run(TicTacToeApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        Scanner menuScanner = new Scanner(System.in); // Do not use try-with-resources here
        try{
            String port = environment.getProperty("local.server.port");
            System.out.println("Application is running on port: " + port);

            // Handle player interaction using the Scanner
            String playerType = getPlayerTypeFromArgs(args);
            if (playerType == null) {
                System.err.println("Error: Player type not specified. Use --playerType=player1 or --playerType=player2.");
                return;
            }

            handlePlayerInteraction(playerType, menuScanner);
        } finally {
            // Ensure the Scanner is closed only when the program terminates
            Runtime.getRuntime().addShutdownHook(new Thread(menuScanner::close));        }
    }
    private String getPlayerTypeFromArgs(String... args) {
        for (String arg : args) {
            if (arg.startsWith("--playerType=")) {
                return arg.split("=")[1];
            }
        }
        return null;
    }

    private User showWelcomeMenu (String playerType, Scanner menuScanner ){
        System.out.println("\nWelcome to Tic-Tac-Toe!");

        User player = null;

        while (player == null) {
            System.out.println(playerType + ": 1. Register as a new user");
            System.out.println(playerType + ": 2. Login");
            System.out.println(playerType + ": 3. Exit");
            System.out.print(playerType + ": Choose an option: ");

            while (!menuScanner.hasNextInt()) {
                System.out.println("Invalid input. Please enter a number.");
                menuScanner.next(); // Consume the incorrect input
            }
            int choice = menuScanner.nextInt();
            menuScanner.nextLine(); // Clear the buffer after reading the integer

            switch (choice) {
                case 1: // Registration
                    System.out.print("Enter a new username: ");
                    String username = menuScanner.nextLine();

                    String password = "";
                    try {
                        password = lineReader.readLine("Enter a new password: ", '*');
                    } catch (UserInterruptException | EndOfFileException e) {
                        System.out.println("Password input interrupted or cancelled. Please try again.");
                        break; // or continue prompting
                    }

                    System.out.print("Register as an admin? (yes/no): ");
                    String adminResponse = menuScanner.nextLine();
                    boolean isAdmin = "yes".equalsIgnoreCase(adminResponse);

                    try {
                        player = userService.registerUser(username, password, isAdmin);
                        String userStatus = isAdmin ? "Admin user" : "User";
                        System.out.println(userStatus + " registered successfully!");
                    } catch (IllegalArgumentException e) {
                        System.out.println(e.getMessage());
                    }
                    break;
                case 2: // Login
                    username = "";
                    User user = null;
                    // Loop until a valid username is entered
                    while (user == null) {
                        System.out.print("Enter your username: ");
                        username = menuScanner.nextLine().trim();
                        user = userService.findUserByUsername(username); // Adjust if your repository method is different
                        if (user == null) {
                            System.out.println("Username does not exist. Please try again.");
                        }
                    }

                    boolean loggedIn = false;
                    while (!loggedIn) {
                        password = "";
                        try {
                            // Use the reusable lineReader to read the password with masking.
                            password = lineReader.readLine("Enter your password: ", '*');
                        } catch (UserInterruptException | EndOfFileException e) {
                            System.out.println("Password input interrupted or cancelled. Please try again.");
                            continue;
                        }

                        try {
                            player = userService.loginUser(username, password);
                            System.out.println("Login successful! Welcome back, " + player.getUsername() + "!");
                            loggedIn = true;
                        } catch (IllegalArgumentException e) {
                            System.out.println(e.getMessage() + " Please try again.");
                            // The loop will prompt for the password again.
                        }
                    }
                    break;
                case 3: // Exit
                    System.out.println("Exiting the game. Goodbye!");
                    if (player != null) {
                        player.setOnlineStatus(false);
                        userRepository.saveAndFlush(player);
                    }
                    try {
                        // Wait for a short period to ensure the flush is complete
                        Thread.sleep(1000);
                    } catch (InterruptedException e) {
                        // Restore the interrupted status if needed
                        Thread.currentThread().interrupt();
                    }
                    System.exit(0); // Stop the console application completely
                    break;
                default:
                    System.out.println("Invalid choice. Please select 1, 2, or 3.");
                    break;
            }
        }

        return player;
    }
    private void handlePlayerInteraction(String playerType, Scanner menuScanner) {
        // System.out.println("DEBUG [Thread-" + Thread.currentThread().getId() + "]: Player type: " + playerType);
        try { // Separate scanner for menu input
            // System.out.println("DEBUG [Thread-" + Thread.currentThread().getId() + "]: Waiting for player to register or log in...");
            User player = showWelcomeMenu(playerType, menuScanner);
            AtomicBoolean gameStarted = new AtomicBoolean(false);
            while (!gameStarted.get()) {
                // System.out.println("DEBUG [Thread-" + Thread.currentThread().getId() + "]: Waiting for player to choose an action...");

                System.out.println("1. Play with Bot 🤖");
                System.out.println("2. Play with another Player 👨‍🦰");
                System.out.println("3. Join Game with Token 🤝");
                System.out.println("4. Exit / Logout 🚪");
                System.out.println("5. View your Statistics 🧮");
                System.out.println("6. Settings ⚙\uFE0F"); // New option for admin
                System.out.println("7. Back to Welcome Menu ↩️");
                System.out.print("Choose an option: ");

                while (!menuScanner.hasNextInt()) {
                    System.out.println("Invalid input. Please enter a number.");
                    menuScanner.next(); // Consume the incorrect input
                }
                int choice = menuScanner.nextInt();
                menuScanner.nextLine(); // Clear the buffer

                switch (choice) {
                    case 1: // Play with Bot
                        User bot = userService.findOrCreateBot();
                        Game game = gameService.startGame(player.getId(), bot.getId()); // Assuming bot has an ID or null
                        gameStarted.set(true);
                        playGame(game, player, menuScanner, true); // Pass new Scanner instance
                        gameStarted.set(false); // Reset after the game Over
                        break;

                    // Adjust the case where the invitation is sent
                    case 2: // Play with another Player
                        gameStarted.set(true);
                        System.out.print("Enter the username of the player you want to invite: ");
                        String inviteeUsername = menuScanner.nextLine();
                        try {
                            User invitee = userService.findUserByUsername(inviteeUsername);
                            if (invitee != null) {
                                Invitation invitation = invitationService.sendInvitation(player.getId(), invitee.getId());
                                System.out.println("Invitation sent successfully. Share this Token with " + invitee.getUsername() + "...");
                                System.out.println("Token: " + invitation.getToken());
                                System.out.println("Waiting for " + invitee.getUsername() + " to accept your invitation...");

                                final CountDownLatch latch = new CountDownLatch(1);
                                final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor();
                                final long startTime = System.currentTimeMillis();
                                final long timeout = 60 * 1000; // 1 minute

                                scheduler.scheduleAtFixedRate(() -> {
                                    try {
                                        if (System.currentTimeMillis() - startTime > timeout) {
                                            System.out.println("Invitation timed out. Returning to menu.");
                                            scheduler.shutdownNow();
                                            latch.countDown();
                                            return;
                                        }
                                        Invitation updatedInvitation = invitationService.getInvitationByToken(invitation.getToken());
                                        if ("accepted".equals(updatedInvitation.getStatus())) {
                                            System.out.println("\n"+inviteeUsername + " has accepted your invitation!");
                                            scheduler.shutdownNow();
                                            latch.countDown();
                                            return;
                                        } else if ("declined".equals(updatedInvitation.getStatus())) {
                                            System.out.println(inviteeUsername + " has declined your invitation.");
                                            scheduler.shutdownNow();
                                            latch.countDown();
                                            return;
                                        }
                                    } catch (Exception e) {
                                        System.err.println("Unexpected error while checking invitation: " + e.getMessage());
                                        scheduler.shutdownNow();
                                        latch.countDown();
                                    }
                                }, 0, 10, TimeUnit.SECONDS);

                                // Wait for the latch to count down
                                latch.await();

                                // Check invitation status:
                                Invitation finalInvitation = invitationService.getInvitationByToken(invitation.getToken());
                                if ("accepted".equals(finalInvitation.getStatus())) {
                                    Game existingGame = finalInvitation.getGame();
                                    if (existingGame == null) {
                                        throw new IllegalStateException("No game found for the accepted invitation.");
                                    }
                                    GameDTO gameDTO = new GameDTO(existingGame);
                                    gameWebSocketHandler.broadcastGameUpdate(gameDTO);
                                    System.out.println("Game has been initialized with game state: " + existingGame.getState());
                                    playGame(existingGame, player, menuScanner, false);
                                } else {
                                    System.out.println("Returning to main menu...");
                                }
                            } else {
                                System.out.println("No user found with username: " + inviteeUsername + ". Please try again.");
                            }
                        } catch (Exception e) {
                            System.err.println("Error checking invitation status:");
                            e.printStackTrace();
                        } finally {
                            gameStarted.set(false);
                        }
                        break;

                    case 3: // Join a game using a token
                        System.out.print("Enter the game token: ");
                        String token = menuScanner.nextLine();

                        try {
                            // Respond to the invitation (accept it)
                            invitationService.respondToInvitation(token, true);
                            // Join the game
                            game = userService.joinGameByToken(token);


                            System.out.println("Successfully joined the game!");
                            gameStarted.set(true);


                            // Notify the first player
                            gameWebSocketHandler.broadcastGameUpdate(new GameDTO(game));


                            // **Refresh the game state and show the initial board for the joining player**
                            game = gameRepository.findById(game.getId())
                                    .orElseThrow(() -> new IllegalStateException("Game not found"));
                            System.out.println("Game started! Current board:\n" + boardService.getBoardDisplay(game));

                            // Now start the game loop
                            playGame(game, player, menuScanner, false);  // Start the game
                            gameStarted.set(false); // Reset after the game Over
                        } catch (Exception e) {
                            System.err.println("Error joining game with token: " + e.getMessage());
                            gameStarted.set(false); // Reset if an error occurs
                        }
                        break;


                    case 4: // Exit
                        System.out.println("Thanks for playing!");
                        // logout the user
                        userService.logoutUser(player);
                        System.exit(0); // Stop the console application completely
                        return;
                    case 5: // View statistics
                        List<Map<String, Object>> stats = statisticService.getStatistics(player.getId());
                        if (stats.isEmpty()) {
                            System.out.println("No statistics available.");
                        } else {
                            System.out.println("Here are your Statistics:");
                            for (Map<String, Object> stat : stats) {
                                String matchup = stat.get("matchup") != null ? stat.get("matchup").toString() : "Unknown Vs Unknown";
                                String info = "Game ID: " + stat.get("game_id")
                                        // + ", Outcome: " + stat.get("outcome")
                                        + ", Date: " + stat.get("game_date")
                                        + ", " + matchup;

                                System.out.println(info);
                            }
                        }
                        break;

                    case 6: // Settings (admin only)
                        if (!player.isAdmin()) {

                            System.out.println("\n\uD83D\uDEAB Access restricted: only admin users can access settings.");
                        } else {
                            boolean inSettings = true;
                            while (inSettings) {
                                System.out.println("\nSettings:");
                                System.out.println("1. Show all players");
                                System.out.println("2. Delete a player by ID");
                                System.out.println("3. Return to main menu");
                                System.out.print("Choose an option: ");
                                while (!menuScanner.hasNextInt()) {
                                    System.out.println("Invalid input. Please enter a number.");
                                    menuScanner.next();
                                }
                                int settingsChoice = menuScanner.nextInt();
                                menuScanner.nextLine(); // Clear buffer
                                switch (settingsChoice) {
                                    case 1:
                                        List<User> allPlayers = userService.getAllPlayers();
                                        if (allPlayers.isEmpty()) {
                                            System.out.println("No players found.");
                                        } else {
                                            System.out.println("Players:");
                                            for (User u : allPlayers) {
                                                System.out.println("ID: " + u.getId() + ", Username: " + u.getUsername() +
                                                        ", Online: " + u.isOnlineStatus());
                                            }
                                        }
                                        break;
                                    case 2:
                                        System.out.print("Enter the ID of the player to delete: ");
                                        while (!menuScanner.hasNextLong()) {
                                            System.out.println("Invalid input. Please enter a valid player ID.");
                                            menuScanner.next();
                                        }
                                        long deleteId = menuScanner.nextLong();
                                        menuScanner.nextLine(); // Clear buffer
                                        try {
                                            userService.deletePlayerById(deleteId);
                                            System.out.println("Player with ID " + deleteId + " deleted.");
                                        } catch (Exception ex) {
                                            System.out.println("Error deleting player: " + ex.getMessage());
                                        }
                                        break;
                                    case 3:
                                        inSettings = false;
                                        break;
                                    default:
                                        System.out.println("Invalid option. Please choose again.");
                                }
                            }
                        }
                        break;
                    case 7: // Back to Welcome Menu
                        System.out.println("Returning to Welcome Menu...");
                        // Reset the user (or simply re-run the welcome menu)
                        player = showWelcomeMenu(playerType, menuScanner);
                        break;
                    default:
                        System.out.println("Invalid choice. Please select 1, 2, 3, 4, 5, 6 or 7.");
                        break;
                }
            }
        } catch (Exception e) {
            // System.out.println("DEBUG [Thread-" + Thread.currentThread().getId() + "]: Error in handlePlayerInteraction: " + e.getMessage());
            System.err.println("An error occurred during the game: " + e.getMessage());
            e.printStackTrace();
        }
    }


    private void playGame(Game game, User player, Scanner scanner, boolean isBotOpponent) throws IOException, InterruptedException {
        try {
            System.out.println("Game started for " + player.getUsername() + "! Current board:");
            System.out.println(boardService.getBoardDisplay(game));

            // Ensure the game is loaded correctly
            game = gameRepository.findById(game.getId())
                    .orElseThrow(() -> new IllegalStateException("Game not found"));

            User opponent = isBotOpponent ? userService.findOrCreateBot() : game.getOpponent(player);

            if (!"in-progress".equals(game.getState())) {
                throw new IllegalStateException("Game is not ready to play. Current state: " + game.getState());
            }

            // Main game loop
            while (!gameService.isGameOver(game)) {
                // Reload the game state
                game = gameRepository.findById(game.getId())
                        .orElseThrow(() -> new IllegalStateException("Game not found"));

                // System.out.println("DEBUG: Current turn belongs to: " + game.getCurrentTurn().getUsername());
                // System.out.println("DEBUG: Is player turn? " + turnService.isPlayerTurn(game, player));

                if (turnService.isPlayerTurn(game, player)) {
                    // Human player's turn
                    System.out.println("It's your turn: " + player.getUsername());
                    boolean win = handlePlayerTurn(game, player, scanner, isBotOpponent);

                    // Immediately reload the game state after the move.
                    game = gameRepository.findById(game.getId())
                            .orElseThrow(() -> new IllegalStateException("Game not found"));

                    // Print the updated board right after the player's move.
                    System.out.println("Current board after your move:");
                    System.out.println(boardService.getBoardDisplay(game));


                    gameWebSocketHandler.broadcastGameUpdate(new GameDTO(game));

                    if (win) {
                        System.out.println("\n🎉 Congratulations! You win! 🎉");
                        // Print the winning combination once
                        boardService.getWinningCombination(game, player)
                                .ifPresent(combo -> System.out.println("Player " + player.getUsername() + " wins with combination " + combo));

                        game.setState("finished");
                        gameService.endGame(game, "win");
                        gameRepository.saveAndFlush(game);
                        break;
                    }
                    continue;  // After player's turn, loop again.
                } else if (isBotOpponent) {
                    // Bot's turn branch
                    System.out.println("Bot's turn...");
                    handleBotTurn(game, userService.findOrCreateBot());
                    gameWebSocketHandler.broadcastGameUpdate(new GameDTO(game));
                    // Reload the game state after the bot's move
                    game = gameRepository.findById(game.getId())
                            .orElseThrow(() -> new IllegalStateException("Game not found"));
                    // System.out.println("Current board after bot's move:");
                    // System.out.println(boardService.getBoardDisplay(game));
                } else {
                    // Multiplayer case: waiting for opponent's move
                    System.out.println("Waiting for opponent's move...");
                    while (!turnService.isPlayerTurn(game, player)) {
                        game = gameRepository.findById(game.getId())
                                .orElseThrow(() -> new IllegalStateException("Game not found"));
                        if (!"in-progress".equals(game.getState())) {
                            System.out.println("Game state updated to: " + game.getState());
                            break;
                        }
                        // System.out.println("DEBUG: Polling... Current turn belongs to: " + game.getCurrentTurn().getUsername());
                        /*try {
                            Thread.sleep(1000);
                        } catch (InterruptedException ie) {
                            System.out.println("Polling interrupted; proceeding with current game state.");
                            break;
                        }*/
                    }
                    // System.out.println("Opponent's move detected. Updated board:");
                    // System.out.println(boardService.getBoardDisplay(game));
                }

                // Display current board again (for debugging)
                game = gameRepository.findById(game.getId())
                        .orElseThrow(() -> new IllegalStateException("Game not found"));
                System.out.println("Current board:\n" + boardService.getBoardDisplay(game));

                // End game conditions check
                if (boardService.isWinningMove(game, opponent)) {
                    System.out.println(isBotOpponent ? "\n🤖 The bot wins! 🎉" : "\nPlayer 2 wins! 🎉");
                    // Print the winning combination once
                    boardService.getWinningCombination(game, player)
                            .ifPresent(combo -> System.out.println("Player " + player.getUsername() + " wins with combination " + combo));

                    game.setState("finished");
                    gameService.endGame(game, "loss");
                    gameRepository.saveAndFlush(game);
                    break;
                } else if (boardService.isDraw(game)) {
                    System.out.println("It's a draw!");
                    game.setState("draw");
                    gameService.endGame(game, "draw");
                    gameRepository.saveAndFlush(game);
                    break;
                }
            }

            // After exiting the loop, reload the game state and display final board/result.
            game = gameRepository.findById(game.getId())
                    .orElseThrow(() -> new IllegalStateException("Game not found"));
            System.out.println("\nGame Over! Result: " + boardService.getGameResult(game));
            System.out.println("Final board:");
            System.out.println(boardService.getBoardDisplay(game));
        } catch (Exception e) {
            System.err.println("Error during gameplay: " + e.getMessage());
            e.printStackTrace();
        }
    }


    private static final Object INPUT_LOCK = new Object(); // Dedicated lock for input synchronization

    private boolean handlePlayerTurn(Game game, User player, Scanner scanner, boolean isBotOpponent)
            throws IOException, InterruptedException {
        synchronized (INPUT_LOCK) {
            if (!turnService.isPlayerTurn(game, player)) {
                // System.out.println("DEBUG: It's not your turn. Waiting for opponent's move...");
                return false;
            }
            boolean validMove = false;
            boolean winDetected = false;
            while (!validMove) {
                System.out.print("Your turn. Enter a position (1-9): ");
                String input = scanner.nextLine().trim();
                if (!input.matches("\\d+") || Integer.parseInt(input) < 1 || Integer.parseInt(input) > 9) {
                    System.out.println("Invalid position. Enter a number between 1 and 9.");
                    continue;
                }
                int position = Integer.parseInt(input);
                validMove = boardService.makeMove(game, player, position, isBotOpponent);
                // Immediately reload the game state
                game = gameRepository.findById(game.getId())
                        .orElseThrow(() -> new IllegalStateException("Game not found"));
                // Check if this move resulted in a win
                if (boardService.isWinningMove(game, player)) {
                    winDetected = true;
                    // System.out.println("DEBUG: Win detected in handlePlayerTurn.");
                }
            }
            return winDetected;
        }
    }

    private void handleBotTurn(Game game, User bot) throws IOException {
        // System.out.println("DEBUG: Entering handleBotTurn for game: " + game.getId());

        int botMove = boardService.getBotMove(game, bot);
        // System.out.println("DEBUG: Bot move decided at position: " + botMove);

        if (botMove < 1 || botMove > 9) {
            System.out.println("DEBUG: Bot move invalid (returned " + botMove + "). No available moves?");
            return;
        }

        if (boardService.makeMove(game, bot, botMove, false)) {
            // System.out.println("DEBUG: Bot moved to position: " + botMove);
        } else {
            System.out.println("DEBUG: Bot failed to make a valid move.");
        }
    }
}

