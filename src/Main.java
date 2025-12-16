import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class Main extends Application {

    HospitalManager hospital = new HospitalManager();

    VBox emergencyContainer = new VBox(10);
    VBox normalContainer = new VBox(10);
    TextArea logArea = new TextArea();

    // Design Colors
    String DARK_BG = "#121212";
    String PANEL_BG = "#1E1E1E";
    String RED = "#FF5252";
    String BLUE = "#448AFF";
    String WHITE = "#FFFFFF";

    public static void main(String[] args) { launch(args); }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("MediCore - Intelligent Hospital System");

        // --- 1. SIDEBAR SETUP ---
        VBox sidebar = new VBox(20);
        sidebar.setPadding(new Insets(30));
        sidebar.setStyle("-fx-background-color: " + PANEL_BG + ";");
        sidebar.setPrefWidth(320);

        Label title = new Label("MEDICORE");
        title.setFont(Font.font("Verdana", FontWeight.BOLD, 24));
        title.setStyle("-fx-text-fill: " + WHITE + ";");

        // Input Fields
        TextField nameInput = styledTextField("Patient Name");
        TextField conditionInput = styledTextField("Condition (e.g. Heart Attack)");

        // Slider Logic (Updates text when you drag it)
        Label sevLabel = new Label("Severity Level: 1");
        sevLabel.setStyle("-fx-text-fill: white;");
        Slider sevSlider = new Slider(1, 10, 1);
        sevSlider.valueProperty().addListener((obs, old, val) -> {
            int severity = val.intValue();
            sevLabel.setText("Severity Level: " + severity);
            if(severity >= 7) sevLabel.setStyle("-fx-text-fill: " + RED + "; -fx-font-weight:bold;");
            else sevLabel.setStyle("-fx-text-fill: white;");
        });

        // Create Buttons
        Button btnAdd = styledButton("ADMIT PATIENT", BLUE);
        Button btnTreat = styledButton("CALL NEXT", "#00C853");
        Button btnDischarge = styledButton("DISCHARGE (Select)", "#00E5FF");
        Button btnUndo = styledButton("UNDO LAST", "#FFB74D");
        Button btnStaff = styledButton("VIEW STAFF", "#9C27B0");

        // Add everything to Sidebar
        sidebar.getChildren().addAll(
                title, new Separator(),
                new Label("New Entry"), nameInput, conditionInput, sevLabel, sevSlider,
                btnAdd, new Separator(), btnTreat, btnDischarge, btnUndo,
                new Separator(), btnStaff
        );

        // --- 2. BUTTON CLICKS ---

        // Add Patient
        btnAdd.setOnAction(e -> {
            if(!nameInput.getText().isEmpty()) {
                hospital.addPatient(nameInput.getText(), conditionInput.getText(), (int)sevSlider.getValue());
                updateScreen();
                nameInput.clear(); conditionInput.clear();
            }
        });

        // Call Next (Treat)
        btnTreat.setOnAction(e -> {
            String msg = hospital.treatNextPatient();
            logArea.appendText(">> " + msg + "\n");
            updateScreen();
        });

        // Undo
        btnUndo.setOnAction(e -> {
            String msg = hospital.undoLastAction();
            logArea.appendText(">> " + msg + "\n");
            updateScreen();
        });

        // Discharge (Popup)
        btnDischarge.setOnAction(e -> {
            List<String> busyDocs = hospital.getBusyDoctors();

            if (busyDocs.isEmpty()) {
                logArea.appendText(">> No active treatments to discharge.\n");
                return;
            }

            // Create Popup
            ChoiceDialog<String> dialog = new ChoiceDialog<>(busyDocs.get(0), busyDocs);
            dialog.setTitle("Discharge Patient");
            dialog.setHeaderText("Who finished their treatment?");
            dialog.setContentText("Select Doctor:");

            // Show Popup and get result
            Optional<String> result = dialog.showAndWait();
            result.ifPresent(name -> {
                hospital.dischargeSpecificDoctor(name);
                logArea.appendText(">> 👋 Patient Discharged. Dr. " + name + " is now FREE.\n");
            });
        });

        // View Staff
        btnStaff.setOnAction(e -> {
            String staffInfo = "";
            staffInfo += "TRAUMA TEAM (Emergency):\n";
            for(Doctor d : hospital.traumaTeam) staffInfo += "• " + d.name + " (" + d.specialty + ") - " + (d.isBusy ? "[BUSY]" : "[FREE]") + "\n";

            staffInfo += "\nGENERAL TEAM (OPD):\n";
            for(Doctor d : hospital.generalTeam) staffInfo += "• " + d.name + " (" + d.specialty + ") - " + (d.isBusy ? "[BUSY]" : "[FREE]") + "\n";

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Staff Status");
            alert.setHeaderText("Doctor Availability");
            alert.setContentText(staffInfo);
            alert.showAndWait();
        });

        // --- 3. DASHBOARD LAYOUT ---
        VBox dashboard = new VBox(20);
        dashboard.setPadding(new Insets(30));
        dashboard.setStyle("-fx-background-color: " + DARK_BG + ";");
        dashboard.setPrefWidth(600);

        Label emergencyHeader = new Label("⚠ CRITICAL QUEUE");
        emergencyHeader.setStyle("-fx-text-fill: " + RED + "; -fx-font-weight: bold;");
        ScrollPane emergencyScroll = transparentScrollPane(emergencyContainer);

        Label normalHeader = new Label("🏥 GENERAL QUEUE");
        normalHeader.setStyle("-fx-text-fill: " + BLUE + "; -fx-font-weight: bold;");
        ScrollPane normalScroll = transparentScrollPane(normalContainer);

        logArea.setPrefHeight(150);
        logArea.setStyle("-fx-control-inner-background: " + PANEL_BG + "; -fx-text-fill: #DDDDDD;");

        dashboard.getChildren().addAll(emergencyHeader, emergencyScroll, normalHeader, normalScroll, new Label("System Logs"), logArea);

        BorderPane root = new BorderPane();
        root.setLeft(sidebar);
        root.setCenter(dashboard);

        Scene scene = new Scene(root, 1050, 700);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    // --- 4. HELPERS (Styling and Refreshing) ---

    private void updateScreen() {
        emergencyContainer.getChildren().clear();
        normalContainer.getChildren().clear();

        Object[] emerArray = hospital.emergencyQueue.toArray();
        Arrays.sort(emerArray);
        for(Object obj : emerArray) emergencyContainer.getChildren().add(createCard((Patient)obj, true));

        for(Patient p : hospital.normalQueue) normalContainer.getChildren().add(createCard(p, false));
    }

    private HBox createCard(Patient p, boolean isEmergency) {
        HBox card = new HBox(15);
        card.setPadding(new Insets(15));
        card.setAlignment(Pos.CENTER_LEFT);
        String borderColor = isEmergency ? RED : BLUE;
        card.setStyle("-fx-background-color: " + PANEL_BG + "; -fx-background-radius: 10; -fx-border-color: " + borderColor + "; -fx-border-radius: 10; -fx-border-width: 0 0 0 5;");

        Label nameLbl = new Label(p.name);
        nameLbl.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
        Label condLbl = new Label(p.condition + " (Sev: " + p.severity + ")");
        condLbl.setStyle("-fx-text-fill: #BBBBBB;");

        card.getChildren().addAll(new Circle(5, Color.web(borderColor)), new VBox(nameLbl, condLbl));
        return card;
    }

    private TextField styledTextField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setStyle("-fx-background-color: #333333; -fx-text-fill: white;");
        tf.setPadding(new Insets(10));
        return tf;
    }

    private Button styledButton(String text, String colorHex) {
        Button btn = new Button(text);
        btn.setMaxWidth(Double.MAX_VALUE);
        btn.setStyle("-fx-background-color: " + colorHex + "; -fx-text-fill: white; -fx-font-weight: bold; -fx-background-radius: 20;");
        btn.setPadding(new Insets(10));
        return btn;
    }

    private ScrollPane transparentScrollPane(VBox content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.setStyle("-fx-background: " + DARK_BG + "; -fx-border-color: transparent;");
        return sp;
    }
}