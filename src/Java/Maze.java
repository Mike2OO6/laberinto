package Java;

import java.util.Random;

public class Maze {

    private static final int SIZE = 25;
    private final char[][] grid = new char[SIZE][SIZE];
    private final Random rand = new Random();

    public Maze() {
        generateMaze();
    }

    private void generateMaze() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                grid[i][j] = randomCell();
            }
        }
        grid[0][0] = 'c';              // punto de inicio
        grid[SIZE - 1][SIZE - 1] = 'P'; // puerta de salida
    }

    private char randomCell() {
        int r = rand.nextInt(100);
        if (r < 60) return 'c';   // 60% camino
        else if (r < 80) return 'p'; // 20% pared
        else if (r < 85) return 'l'; // 5% llave
        else if (r < 90) return 't'; // 5% trampa
        else return 'o';             // 10% objeto especial
    }

    public void printMaze() {
        for (char[] row : grid) {
            for (char cell : row) {
                System.out.print(cell + " ");
            }
            System.out.println();
        }
    }

    public char[][] getGrid() {
        return grid;
    }
}
