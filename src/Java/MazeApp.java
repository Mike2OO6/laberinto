package Java.com.labyrinth.controller;

import Java.GameController;
import Java.MazeGenerator;
import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.stage.Stage;

public class MazeApp extends Application {

    private final int SIZE = 25;
    private final int CELL_SIZE = 20;

    private int level = 1;
    private GridPane gridPane;
    private Scene scene;

    // Controles UI de energía
    private ProgressBar energyBar;
    private Label energyLabel;
    private Label collisionsLabel;

    @Override
    public void start(Stage stage) {
        gridPane = new GridPane();

        // Panel derecho: energía
        VBox rightPanel = new VBox(10);
        rightPanel.setPadding(new Insets(12));
        rightPanel.setAlignment(Pos.TOP_LEFT);
        rightPanel.setStyle("-fx-background-color: #1e1e1e;");

        Label title = new Label("Energía");
        title.setStyle("-fx-text-fill: white; -fx-font-size: 16; -fx-font-weight: bold;");

        energyBar = new ProgressBar(1.0);
        energyBar.setPrefWidth(180);

        energyLabel = new Label("100 / 100");
        energyLabel.setStyle("-fx-text-fill: white;");

        collisionsLabel = new Label("Choques: 0/4");
        collisionsLabel.setStyle("-fx-text-fill: white;");

        rightPanel.getChildren().addAll(title, energyBar, energyLabel, collisionsLabel);

        HBox root = new HBox();
        root.getChildren().addAll(gridPane, rightPanel);
        root.setSpacing(8);
        root.setStyle("-fx-background-color: #000;");

        scene = new Scene(root);
        stage.setTitle("Lab Escape");
        stage.setScene(scene);
        stage.show();

        loadLevel(level);
    }

    private void loadLevel(int lvl) {
        gridPane.getChildren().clear();

        MazeGenerator generator = new MazeGenerator(SIZE, SIZE);
        char[][] grid = generator.getGrid();

        Rectangle[][] cellViews = new Rectangle[SIZE][SIZE];

        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                Rectangle cell = new Rectangle(CELL_SIZE, CELL_SIZE);
                // Empieza oscuro: GameController maneja la visibilidad
                cell.setFill(Color.BLACK);
                gridPane.add(cell, j, i);
                cellViews[i][j] = cell;
            }
        }

        GameController controller = new GameController(grid, gridPane, CELL_SIZE, cellViews);
        // conecta barra y labels
        controller.setEnergyUI(energyBar, energyLabel, collisionsLabel);

        controller.setOnWin(() -> {
            if (level < 3) {
                level++;
                loadLevel(level);
            } else {
                showWinScreen();
            }
        });

        scene.setOnKeyPressed(e -> controller.handleKeyPress(e.getCode()));
    }

    private void showWinScreen() {
        Stage win = new Stage();
        javafx.scene.layout.VBox root = new javafx.scene.layout.VBox(10);
        root.setStyle("-fx-padding: 20; -fx-background-color: #222;");
        javafx.scene.control.Label label = new javafx.scene.control.Label("¡Ganaste!");
        label.setStyle("-fx-text-fill: white; -fx-font-size: 18;");
        root.getChildren().add(label);
        win.setScene(new javafx.scene.Scene(root, 300, 120));
        win.setTitle("Victoria");
        win.show();
    }

    public static void main(String[] args) {
        launch();
    }
}