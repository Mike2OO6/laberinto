package Java;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.GridPane;
import javafx.scene.Scene;
import javafx.scene.paint.Color;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.util.*;
import javafx.scene.shape.Rectangle;

public class GameController {

    private final char[][] grid;
    private final GridPane gridPane;
    private final Player player;
    private final int cellSize;
    private final int[][] golpesRecibidos;
    private boolean gameOver = false;
    private boolean victory = false;

    // Visión 4x4
    private Rectangle[][] cellViews;
    private boolean[][] visible;
    private static final int VIEW_OFF_MIN = -2;
    private static final int VIEW_OFF_MAX = 1;

    // Energía
    private final int maxEnergy = 100;
    private int energy = 100;
    private int movesSinceEnergyTick = 0;
    private final int energyPer10Moves = 10;
    private final int energyOnCollision = 15;
    private int collisionCount = 0;
    private long lastMoveAtMs = System.currentTimeMillis();
    private Timeline energyRegenLoop;

    // UI Energía
    private ProgressBar energyBar;
    private Label energyLabel;
    private Label collisionsLabel;

    // Llave / puerta
    private boolean hasKey = false;

    private Runnable onWin;

    public GameController(char[][] grid, GridPane gridPane, int cellSize, Rectangle[][] cellViews) {
        this.grid = grid;
        this.gridPane = gridPane;
        this.cellSize = cellSize;
        this.cellViews = cellViews;
        this.visible = new boolean[grid.length][grid[0].length];
        this.golpesRecibidos = new int[grid.length][grid[0].length];

        player = new Player(0, 0, cellSize);
        gridPane.add(player.getAvatar(), 0, 0);

        revealWindow(player.getX(), player.getY());
        repaintVisibility();

        startEnergyRegenLoop();
        updateEnergyUI();
    }

    public GameController(char[][] grid, GridPane gridPane, int cellSize) {
        this.grid = grid;
        this.gridPane = gridPane;
        this.cellSize = cellSize;
        this.golpesRecibidos = new int[grid.length][grid[0].length];

        player = new Player(0, 0, cellSize);
        gridPane.add(player.getAvatar(), 0, 0);

        startEnergyRegenLoop();
        updateEnergyUI();
    }

    public void setOnWin(Runnable onWin) { this.onWin = onWin; }
    public void setEnergyUI(ProgressBar bar, Label energyLabel, Label collisionsLabel) {
        this.energyBar = bar; this.energyLabel = energyLabel; this.collisionsLabel = collisionsLabel; updateEnergyUI();
    }

    private void updateEnergyUI() {
        if (energyBar != null) energyBar.setProgress(Math.max(0.0, Math.min(1.0, energy / (double) maxEnergy)));
        if (energyLabel != null) energyLabel.setText(energy + " / " + maxEnergy);
        if (collisionsLabel != null) collisionsLabel.setText("Choques: " + collisionCount + "/4");
    }

    private void startEnergyRegenLoop() {
        energyRegenLoop = new Timeline(new KeyFrame(Duration.millis(500), e -> {
            long now = System.currentTimeMillis();
            if (now - lastMoveAtMs >= 800 && energy < maxEnergy) {
                energy = Math.min(maxEnergy, energy + 2);
                updateEnergyUI();
            }
        }));
        energyRegenLoop.setCycleCount(Timeline.INDEFINITE);
        energyRegenLoop.play();
    }

    private boolean isValidMove(int x, int y) {
        if (!(x >= 0 && y >= 0 && x < grid.length && y < grid[0].length)) return false;
        char cell = grid[x][y];
        if (cell == 'p') return false;
        if (cell == 'n' && !hasKey) return false; // puerta naranja
        return true;
    }

    public void handleKeyPress(KeyCode code) {
        if (gameOver || victory) return;

        if (code == KeyCode.E) { showInventoryWindow(); return; }
        if (code == KeyCode.W || code == KeyCode.A) { interactuarConObjeto(); return; }
        if (code == KeyCode.S) { golpearBloqueRojo(); return; }

        if (isMovementKey(code) && energy <= 0) { System.out.println("Sin energía. Espera para recargar."); return; }

        int newX = player.getX(), newY = player.getY();
        if (code == KeyCode.UP) newX--;
        else if (code == KeyCode.DOWN) newX++;
        else if (code == KeyCode.LEFT) newY--;
        else if (code == KeyCode.RIGHT) newY++;
        else return;

        lastMoveAtMs = System.currentTimeMillis();

        if (isValidMove(newX, newY)) {
            // Mover
            player.moveTo(newX, newY);
            GridPane.setRowIndex(player.getAvatar(), newX);
            GridPane.setColumnIndex(player.getAvatar(), newY);

            if (cellViews != null) { revealWindow(newX, newY); repaintVisibility(); }

            // Energía por pasos
            movesSinceEnergyTick++;
            if (movesSinceEnergyTick >= 10) { energy = Math.max(0, energy - energyPer10Moves); movesSinceEnergyTick = 0; updateEnergyUI(); }

            char celda = grid[newX][newY];

            // Llave
            if (celda == 'k') {
                hasKey = true;
                player.agregarItem("Llave");
                grid[newX][newY] = 'c';
                repaintCellIfVisible(newX, newY, 'c');
                System.out.println("Has recogido una llave.");
            }

            // Puerta naranja
            if (celda == 'n' && hasKey) {
                hasKey = false;
                player.removerItem("Llave");
                grid[newX][newY] = 'c';
                repaintCellIfVisible(newX, newY, 'c');
                System.out.println("Puerta abierta con la llave.");
            }

            // Trampa
            if (celda == 't') {
                int[] posibles = {10, 20, 30, 40, 50};
                int daño = posibles[new Random().nextInt(posibles.length)];
                player.takeDamage(daño);
                if (player.getLives() <= 0) { gameOver = true; mostrarVentanaFinal("Perdiste. Vidas agotadas."); return; }
            }

            // Portal verde
            if (celda == 'g') {
                int[] target = pickPortalDestination(newX, newY);
                if (target != null) {
                    teleportTo(target[0], target[1]);
                    System.out.println("Teletransportado a (" + target[0] + "," + target[1] + ")");
                }
            }

            // Meta
            if (celda == 'l' && !victory && !gameOver) { victory = true; if (onWin != null) onWin.run(); return; }

        } else {
            // Choque: consume energía y cuenta
            collisionCount++;
            energy = Math.max(0, energy - energyOnCollision);
            updateEnergyUI();
            if (collisionCount >= 4) {
                player.takeDamage(1000); // fuerza perder una vida
                collisionCount = 0;
                updateEnergyUI();
                if (player.getLives() <= 0) { gameOver = true; mostrarVentanaFinal("Perdiste. Vidas agotadas."); return; }
            }
            System.out.println("Choque. Energía: " + energy + ". Choques: " + collisionCount + "/4");
        }
    }

    // Elige un destino para el portal: otra esquina, centro o cerca de la meta
    private int[] pickPortalDestination(int x, int y) {
        List<String> modes = Arrays.asList("corner", "center", "near_goal");
        Collections.shuffle(modes);
        for (String m : modes) {
            int[] t = switch (m) {
                case "corner" -> pickCornerTarget(x, y);
                case "center" -> new int[]{grid.length / 2, grid[0].length / 2};
                default -> new int[]{Math.max(0, grid.length - 2), Math.max(0, grid[0].length - 2)}; // cerca meta
            };
            int[] walkable = nearestWalkable(t[0], t[1]);
            if (walkable != null) return walkable;
        }
        return null;
    }

    // Esquina distinta a la actual: elige una esquina aleatoria
    private int[] pickCornerTarget(int x, int y) {
        List<int[]> corners = new ArrayList<>();
        corners.add(new int[]{0, 0});
        corners.add(new int[]{0, grid[0].length - 1});
        corners.add(new int[]{grid.length - 1, 0});
        corners.add(new int[]{grid.length - 1, grid[0].length - 1});
        // evita misma celda exacta
        corners.removeIf(c -> c[0] == x && c[1] == y);
        Collections.shuffle(corners);
        return corners.get(0);
    }

    // Busca la casilla caminable más cercana a un destino deseado
    private int[] nearestWalkable(int tx, int ty) {
        if (!inBounds(tx, ty)) return null;
        boolean[][] vis = new boolean[grid.length][grid[0].length];
        Deque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{tx, ty});
        vis[tx][ty] = true;
        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int r = cur[0], c = cur[1];
            char cell = grid[r][c];
            if (isWalkableForTeleport(cell)) return new int[]{r, c};
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                if (inBounds(nr, nc) && !vis[nr][nc]) {
                    vis[nr][nc] = true;
                    q.add(new int[]{nr, nc});
                }
            }
        }
        return null;
    }

    private boolean isWalkableForTeleport(char cell) {
        // Evita paredes y puertas cerradas; permite meta y caminos y también portal/objeto/llave/trampa
        return cell != 'p' && cell != 'n';
    }

    private boolean inBounds(int r, int c) { return r >= 0 && c >= 0 && r < grid.length && c < grid[0].length; }

    private void teleportTo(int tx, int ty) {
        // Mueve avatar y ajusta visión
        GridPane.setRowIndex(player.getAvatar(), tx);
        GridPane.setColumnIndex(player.getAvatar(), ty);
        // Ajusta estado interno del jugador
        // Nota: no contamos esto como "paso" para energía; si prefieres, puedes sumar pasos
        // player.moveTo(tx, ty); // Si quieres contar paso, descomenta
        // En su lugar, solo teletransportamos posición:
        // Forzamos coords internas:
        try {
            java.lang.reflect.Field fx = Player.class.getDeclaredField("x");
            java.lang.reflect.Field fy = Player.class.getDeclaredField("y");
            fx.setAccessible(true); fy.setAccessible(true);
            fx.setInt(player, tx); fy.setInt(player, ty);
        } catch (Exception ignored) {}

        if (cellViews != null) { revealWindow(tx, ty); repaintVisibility(); }
    }

    private boolean isMovementKey(KeyCode code) {
        return code == KeyCode.UP || code == KeyCode.DOWN || code == KeyCode.LEFT || code == KeyCode.RIGHT;
    }

    private void repaintCellIfVisible(int x, int y, char type) {
        if (cellViews != null && visible != null && visible[x][y]) {
            cellViews[x][y].setFill(mapColor(type));
        }
    }

    private void revealWindow(int cx, int cy) {
        if (visible == null) return;
        for (int dx = VIEW_OFF_MIN; dx <= VIEW_OFF_MAX; dx++) {
            for (int dy = VIEW_OFF_MIN; dy <= VIEW_OFF_MAX; dy++) {
                int rx = cx + dx, ry = cy + dy;
                if (rx >= 0 && ry >= 0 && rx < grid.length && ry < grid[0].length) {
                    visible[rx][ry] = true;
                }
            }
        }
    }

    private void repaintVisibility() {
        if (cellViews == null || visible == null) return;
        for (int i = 0; i < grid.length; i++) {
            for (int j = 0; j < grid[0].length; j++) {
                Rectangle cell = cellViews[i][j];
                if (cell == null) continue;
                if (visible[i][j]) cell.setFill(mapColor(grid[i][j]));
                else cell.setFill(Color.BLACK);
            }
        }
    }

    private Color mapColor(char type) {
        return switch (type) {
            case 'c' -> Color.WHITE;
            case 'p' -> Color.GRAY;
            case 'l' -> Color.GOLD;
            case 't' -> Color.RED;
            case 'o' -> Color.BLUE;
            case 'k' -> Color.DARKGOLDENROD; // llave
            case 'n' -> Color.ORANGE;        // puerta
            case 'g' -> Color.LIMEGREEN;     // portal
            default -> Color.BLACK;
        };
    }

    private void golpearBloqueRojo() {
        int x = player.getX();
        int y = player.getY();
        int[][] vecinos = {{-1,0},{1,0},{0,-1},{0,1}};
        for (int[] dir : vecinos) {
            int nx = x + dir[0], ny = y + dir[1];
            if (nx >= 0 && ny >= 0 && nx < grid.length && ny < grid[0].length) {
                if (grid[nx][ny] == 't') {
                    if (player.getGolpes() > 0) {
                        golpesRecibidos[nx][ny]++;
                        player.usarGolpe();
                        if (golpesRecibidos[nx][ny] >= 3) {
                            grid[nx][ny] = 'c';
                            repaintCellIfVisible(nx, ny, 'c');
                        }
                    } else {
                        System.out.println("No tienes golpes disponibles.");
                    }
                    return;
                }
            }
        }
    }

    private void interactuarConObjeto() {
        int x = player.getX(), y = player.getY();
        int[][] vecinos = {{-1,0},{1,0},{0,-1},{0,1}};
        for (int[] d : vecinos) {
            int nx = x + d[0], ny = y + d[1];
            if (nx < 0 || ny < 0 || nx >= grid.length || ny >= grid[0].length) continue;
            if (grid[nx][ny] == 'o') {
                mostrarVentanaRecompensa();
                grid[nx][ny] = 'c';
                repaintCellIfVisible(nx, ny, 'c');
                return;
            }
        }
        System.out.println("No hay nada para interactuar aquí.");
    }

    // ----- Inventario (idéntico a versión previa con fix de refresh) -----
    public void showInventoryWindow() {
        Stage inventoryStage = new Stage();
        inventoryStage.setTitle("Inventario del Jugador");

        VBox root = new VBox(10);
        root.setStyle("-fx-padding: 15; -fx-background-color: #222;");

        Label saludLabel = new Label("Salud: " + player.getHealth());
        Label vidaLabel = new Label("Vidas: " + player.getLives());
        Label pasosLabel = new Label("Pasos: " + player.getSteps());
        Label golpesLabel = new Label("Golpes: " + player.getGolpes());

        saludLabel.setStyle("-fx-text-fill: white;");
        vidaLabel.setStyle("-fx-text-fill: white;");
        pasosLabel.setStyle("-fx-text-fill: white;");
        golpesLabel.setStyle("-fx-text-fill: white;");

        GridPane inventoryGrid = new GridPane();
        inventoryGrid.setHgap(5);
        inventoryGrid.setVgap(5);

        int cols = 10, rows = 5;
        final Runnable[] refresh = new Runnable[1];
        refresh[0] = () -> {
            inventoryGrid.getChildren().clear();
            List<String> items = player.getInventory();
            for (int i = 0; i < cols * rows; i++) {
                Label itemLabel;
                if (i < items.size()) {
                    String texto = items.get(i);
                    itemLabel = new Label(texto);
                    itemLabel.setOnMouseClicked(ev -> {
                        if (texto.startsWith("Poción de ")) {
                            try {
                                String numStr = texto.substring("Poción de ".length()).trim();
                                int amount = Integer.parseInt(numStr);
                                boolean used = player.usePotion(amount);
                                if (used) { saludLabel.setText("Salud: " + player.getHealth()); refresh[0].run(); }
                            } catch (NumberFormatException ex) {
                                System.out.println("No se pudo parsear la poción: " + texto);
                            }
                        } else if (texto.equals("Llave")) {
                            System.out.println("La llave se usa automáticamente al abrir una puerta.");
                        }
                    });
                } else {
                    itemLabel = new Label(" ");
                }
                itemLabel.setPrefSize(90, 24);
                itemLabel.setStyle("-fx-border-color: gray; -fx-background-color: #444; -fx-text-fill: white; -fx-padding: 2 4;");
                inventoryGrid.add(itemLabel, i % cols, i / cols);
            }
            saludLabel.setText("Salud: " + player.getHealth());
            vidaLabel.setText("Vidas: " + player.getLives());
            pasosLabel.setText("Pasos: " + player.getSteps());
            golpesLabel.setText("Golpes: " + player.getGolpes());
        };
        refresh[0].run();

        root.getChildren().addAll(saludLabel, vidaLabel, pasosLabel, golpesLabel, inventoryGrid);

        Scene scene = new Scene(root);
        inventoryStage.setScene(scene);
        inventoryStage.show();
    }

    private void mostrarVentanaRecompensa() {
        Stage stage = new Stage();
        VBox root = new VBox(10);
        root.setStyle("-fx-padding: 20; -fx-background-color: #222;");

        Label label = new Label("Obteniendo recompensa...");
        label.setStyle("-fx-text-fill: white; -fx-font-size: 16;");
        root.getChildren().add(label);

        Scene scene = new Scene(root, 300, 100);
        stage.setScene(scene);
        stage.setTitle("Recompensa");
        stage.show();

        Timeline timeline = new Timeline();
        Random rand = new Random();

        for (int i = 0; i < 20; i++) {
            timeline.getKeyFrames().add(new KeyFrame(Duration.millis(i * 100), e -> {
                int tipo = rand.nextInt(2);
                if (tipo == 0) label.setText("Poción de vida: " + (rand.nextBoolean() ? "20" : "80"));
                else label.setText("Golpes extra: " + (2 + rand.nextInt(9)));
            }));
        }

        timeline.setOnFinished(e -> {
            int tipoFinal = rand.nextInt(2);
            if (tipoFinal == 0) { int vida = rand.nextBoolean() ? 20 : 80; player.agregarPosion("Poción de " + vida); }
            else { int golpes = 2 + rand.nextInt(9); player.agregarGolpes(golpes); }
            stage.close();
        });

        timeline.play();
    }

    private void mostrarVentanaFinal(String mensaje) {
        Stage stage = new Stage();
        VBox root = new VBox(10);
        root.setStyle("-fx-padding: 20; -fx-background-color: #222;");
        Label label = new Label(mensaje);
        label.setStyle("-fx-text-fill: white; -fx-font-size: 18;");
        root.getChildren().add(label);
        Scene scene = new Scene(root, 300, 120);
        stage.setScene(scene);
        stage.setTitle("Resultado");
        stage.show();
    }
}