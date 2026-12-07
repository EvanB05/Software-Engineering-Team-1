package com.mycompany.proto.voting.system;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.io.ByteArrayInputStream;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
/**
 *
 * @author evan
 */

public class VotingApp extends Application {

    private Database database;
    private AuthController authController;
    private MachineController machineController;
    private BallotController ballotController;
    private ElectionController electionController;
    private CertifController certifController;

    private Stage primaryStage;
    private Election activeElection;

    @Override
    public void init() {
        database = new Database();
        MFAService mfaService = new MFAService();
        authController = new AuthController(database, mfaService);
        machineController = new MachineController();
        ballotController = new BallotController(database, machineController);
        electionController = new ElectionController(ballotController, machineController, database);
        certifController = new CertifController(database);
    }

    @Override
    public void start(Stage stage) {
        this.primaryStage = stage;
        primaryStage.setTitle("Proto Voting System");
        showLoginView();
        primaryStage.show();
    }

    private void setStyledScene(VBox cardContent, double width, double height) {
        cardContent.getStyleClass().add("card");
        cardContent.setMaxWidth(width - 60);

        StackPane wrapper = new StackPane(cardContent);
        wrapper.setPadding(new Insets(24));

        Scene scene = new Scene(wrapper, width, height);
        scene.getStylesheets().add(getClass().getResource("/styles.css").toExternalForm());
        primaryStage.setScene(scene);
    }

    // --- VIEW 1: LOGIN & MFA ---
    private void showLoginView() {
        Label title = new Label("Voting System Login");
        title.getStyleClass().add("title");;

        TextField userField = new TextField();
        userField.setPromptText("User ID (e.g., voter123, commissioner1)");

        PasswordField passField = new PasswordField();
        passField.setPromptText("Password");

        Label statusLabel = new Label();
        Button loginBtn = new Button("Login");
        loginBtn.getStyleClass().add("btn-primary");
        loginBtn.setMaxWidth(Double.MAX_VALUE);

        loginBtn.setOnAction(e -> {
            String userId = userField.getText().trim();
            String password = passField.getText();

            if (!authController.login(userId, password)) {
                statusLabel.setText("Invalid credentials.");
                return;
            }

            // Prompt for MFA code
            // Inside loginBtn.setOnAction(...) right after authController.login(userId, password) succeeds:
            byte[] qrBytes = authController.getPendingMfaQrCode();
            Optional<String> code;

            if (qrBytes != null) {
                // First-time setup: show QR code + 6-digit code input
                Dialog<String> setupDialog = new Dialog<>();
                setupDialog.setTitle("MFA Setup");
                setupDialog.setHeaderText("Scan this QR code with Google Authenticator, then enter the 6-digit code:");

                ImageView qrView = new ImageView(new Image(new ByteArrayInputStream(qrBytes)));
                qrView.setFitWidth(200);
                qrView.setFitHeight(200);

                TextField codeField = new TextField();
                codeField.setPromptText("6-digit code");

                VBox content = new VBox(10, qrView, codeField);
                content.setAlignment(Pos.CENTER);
                setupDialog.getDialogPane().setContent(content);
                setupDialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
                setupDialog.setResultConverter(btn -> btn == ButtonType.OK ? codeField.getText() : null);

                code = setupDialog.showAndWait();
            } else {
                // Returning user: standard 6-digit prompt
                TextInputDialog mfaDialog = new TextInputDialog();
                mfaDialog.setTitle("MFA Verification");
                mfaDialog.setHeaderText("Enter your 6-digit Google Authenticator code");
                code = mfaDialog.showAndWait();
            }           

            if (code.isPresent() && authController.processMfaCode(code.get().trim())) {
                Role role = database.getUserRole(userId);
                if (role == Role.VOTER) {
                    showVoterView(userId);
                } else if (role == Role.COMMISSIONER || role == Role.ADMIN) {
                    showAdminView(userId);
                }
            } else {
                statusLabel.setText("MFA verification failed.");
            }
        });

        VBox layout = new VBox(12, title, userField, passField, loginBtn, statusLabel);
        layout.setPadding(new Insets(25));
        layout.setAlignment(Pos.CENTER);
        setStyledScene(layout, 460, 380);
    }

    // --- VIEW 2: VOTER BALLOT ---
    private void showVoterView(String voterId) {
        Label title = new Label("Cast Your Ballot");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");
        Label statusLabel = new Label();
        Button logoutBtn = new Button("Logout");
        logoutBtn.getStyleClass().add("btn-secondary");
        logoutBtn.setOnAction(e -> showLoginView());

        VBox layout = new VBox(12, title);
        layout.setPadding(new Insets(25));

        if (activeElection == null || !"OPEN".equals(activeElection.getStatus())) {
            statusLabel.setText("No election is currently open.");
            layout.getChildren().addAll(statusLabel, logoutBtn);
            primaryStage.setScene(new Scene(layout, 420, 350));
            return;
        }

        try {
            Ballot ballot = ballotController.requestBallot(voterId, activeElection.getElectionId());
            ToggleGroup group = new ToggleGroup();
            VBox candidatesBox = new VBox(8);

            for (String candidate : ballot.getCandidates()) {
                RadioButton rb = new RadioButton(candidate);
                rb.setToggleGroup(group);
                candidatesBox.getChildren().add(rb);
            }

            Button submitBtn = new Button("Submit Ballot");
            submitBtn.setOnAction(e -> {
                RadioButton selected = (RadioButton) group.getSelectedToggle();
                if (selected == null) {
                    statusLabel.setText("Please select a candidate before submitting.");
                    return;
                }
                try {
                    ballot.setCandidateId(selected.getText());
                    if (ballotController.submitBallot(voterId, ballot)) {
                        statusLabel.setText("Ballot recorded! Thank you for voting.");
                        submitBtn.setDisable(true);
                    }
                } catch (RuntimeException ex) {
                    statusLabel.setText("Error: " + ex.getMessage());
                }
            });

            layout.getChildren().addAll(
                new Label("Election: " + activeElection.getElectionId()),
                candidatesBox, submitBtn, statusLabel, logoutBtn
            );
        } catch (RuntimeException ex) {
            statusLabel.setText(ex.getMessage());
            layout.getChildren().addAll(statusLabel, logoutBtn);
        }

        setStyledScene(layout, 460, 380);
    }

    // --- VIEW 3: COMMISSIONER / ADMIN DASHBOARD ---
    private void showAdminView(String userId) {
        Label title = new Label("Election Management (" + userId + ")");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        TextField electionIdField = new TextField("PRES-2026");
        electionIdField.setPromptText("Election ID");

        TextField candidatesField = new TextField("Candidate Alice, Candidate Bob, Candidate Charlie");
        candidatesField.setPromptText("Comma-separated candidates");

        TextArea outputArea = new TextArea();
        outputArea.setEditable(false);
        outputArea.setPrefRowCount(8);

        Button openBtn = new Button("Open Election");
        openBtn.getStyleClass().add("btn-primary");
        openBtn.setOnAction(e -> {
            String electionId = electionIdField.getText().trim();
            List<String> candidates = Arrays.stream(candidatesField.getText().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList());

            try {
                Ballot template = new Ballot("TEMPLATE-01", electionId, candidates);
                electionController.beginElectionOpen(template);
                activeElection = electionController.beginVote(userId);
                outputArea.appendText("Election '" + electionId + "' is now OPEN.\n");
            } catch (RuntimeException ex) {
                outputArea.appendText("Error opening election: " + ex.getMessage() + "\n");
            }
        });

        Button closeBtn = new Button("Close Election");
        closeBtn.getStyleClass().add("btn-danger");
        closeBtn.setOnAction(e -> {
            if (activeElection == null) {
                outputArea.appendText("No active election to close.\n");
                return;
            }
            try {
                int active = electionController.beginElectionClose(activeElection);
                electionController.confirmClosure(userId);
                outputArea.appendText("Election closed (" + active + " in-progress vote(s) cancelled).\n");
            } catch (RuntimeException ex) {
                outputArea.appendText("Error closing election: " + ex.getMessage() + "\n");
            }
        });

        Button certifyBtn = new Button("Certify & Display Results");
        certifyBtn.getStyleClass().add("btn-success");
        certifyBtn.setOnAction(e -> {
            String electionId = electionIdField.getText().trim();
            try {
                boolean allowed = certifController.processTallyRequest(electionId, LocalDateTime.now().minusMinutes(1));
                if (!allowed) {
                    outputArea.appendText("Tally rejected: acceptance window still open.\n");
                    return;
                }
                Results r = certifController.authorizationGranted(userId);
                outputArea.appendText(
                    "\n=== CERTIFIED RESULTS (" + r.getElectionId() + ") ===\n"
                    + "Result ID: " + r.getResultId() + "\n"
                    + "Totals: " + r.getVoteTotals() + "\n"
                );
            } catch (RuntimeException ex) {
                outputArea.appendText("Error certifying: " + ex.getMessage() + "\n");
            }
        });

        Button logoutBtn = new Button("Logout");
        logoutBtn.setOnAction(e -> showLoginView());
        HBox actionBar = new HBox(10, openBtn, closeBtn, certifyBtn);

        VBox layout = new VBox(10,
            title,
            new Label("Election ID:"), electionIdField,
            new Label("Candidates (comma-separated):"), candidatesField,
            actionBar,
            outputArea, logoutBtn
        );
        layout.setPadding(new Insets(20));
        setStyledScene(layout, 580, 560);
    }

    public static void main(String[] args) {
        launch(args);
    }
}