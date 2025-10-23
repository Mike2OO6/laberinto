package Java;



import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;

public class InicioController {

    @FXML
    private Label startLabel;

    @FXML
    private void onKeyPressed(KeyEvent event) throws Exception {
        cargarJuego(event.getSource());
    }

    @FXML
    private void onStartClicked(MouseEvent event) throws Exception {
        cargarJuego(event.getSource());
    }

    private void cargarJuego(Object source) throws Exception {
        Parent root = FXMLLoader.load(getClass().getResource("/juego.fxml"));
        Stage stage = (Stage) ((javafx.scene.Node) source).getScene().getWindow();
        stage.setScene(new Scene(root, 800, 600));
        stage.setTitle("Juego");
        stage.show();
    }
}

