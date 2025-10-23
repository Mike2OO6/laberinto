package Java;

import javafx.application.Application;
import javafx.stage.Stage;

public class Main extends Application {
    @Override
    public void start(Stage stage) {
        Java.com.labyrinth.controller.MazeApp app = new Java.com.labyrinth.controller.MazeApp();
        app.start(stage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}