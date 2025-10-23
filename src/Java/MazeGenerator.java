package Java;

import java.util.Random;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

public class MazeGenerator {

    private final int rows;
    private final int cols;
    private final char[][] grid;
    private final Random rand = new Random();

    public MazeGenerator(int rows, int cols) {
        this.rows = rows;
        this.cols = cols;
        this.grid = new char[rows][cols];
        generateMaze();
    }

    private void generateMaze() {
        // 1) Todo pared
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                grid[i][j] = 'p';
            }
        }

        // 2) Laberinto DFS (perfect maze)
        carve(0, 0);

        // 3) Inicio y meta
        grid[0][0] = 'c';
        grid[rows - 1][cols - 1] = 'l';

        // 4) Colocar llave y puerta sobre el camino resoluble
        placeKeyAndDoorOnPath();

        // 5) Decoración (trampas, objetos, portales)
        decorate();
    }

    private void carve(int r, int c) {
        grid[r][c] = 'c';
        List<int[]> dirs = new ArrayList<>();
        dirs.add(new int[]{-1, 0});
        dirs.add(new int[]{1, 0});
        dirs.add(new int[]{0, -1});
        dirs.add(new int[]{0, 1});
        Collections.shuffle(dirs, rand);

        for (int[] d : dirs) {
            int nr = r + d[0] * 2;
            int nc = c + d[1] * 2;
            if (inside(nr, nc) && grid[nr][nc] == 'p') {
                grid[r + d[0]][c + d[1]] = 'c';
                carve(nr, nc);
            }
        }
    }

    private boolean inside(int r, int c) {
        return r >= 0 && c >= 0 && r < rows && c < cols;
    }

    private void placeKeyAndDoorOnPath() {
        List<int[]> path = shortestPath();
        if (path.isEmpty()) return;

        int len = path.size();
        if (len < 5) return;

        int doorIdx = Math.max(3, (int)(len * 0.7));
        if (doorIdx >= len - 1) doorIdx = len - 2;

        int keyIdx = Math.max(1, (int)(len * 0.3));
        if (keyIdx >= doorIdx) keyIdx = Math.max(1, doorIdx - 2);

        int[] keyPos = path.get(keyIdx);
        int[] doorPos = path.get(doorIdx);

        if (!isStartOrGoal(keyPos[0], keyPos[1])) grid[keyPos[0]][keyPos[1]] = 'k';
        if (!isStartOrGoal(doorPos[0], doorPos[1])) grid[doorPos[0]][doorPos[1]] = 'n';
    }

    private boolean isStartOrGoal(int r, int c) {
        return (r == 0 && c == 0) || (r == rows - 1 && c == cols - 1);
    }

    private List<int[]> shortestPath() {
        int[][] prevR = new int[rows][cols];
        int[][] prevC = new int[rows][cols];
        boolean[][] vis = new boolean[rows][cols];
        for (int i = 0; i < rows; i++) for (int j = 0; j < cols; j++) { prevR[i][j] = -1; prevC[i][j] = -1; }

        Deque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{0, 0});
        vis[0][0] = true;

        int[][] dirs = {{-1,0},{1,0},{0,-1},{0,1}};
        while (!q.isEmpty()) {
            int[] cur = q.poll();
            int r = cur[0], c = cur[1];
            if (r == rows - 1 && c == cols - 1) break;
            for (int[] d : dirs) {
                int nr = r + d[0], nc = c + d[1];
                if (inside(nr, nc) && !vis[nr][nc] && (grid[nr][nc] == 'c' || grid[nr][nc] == 'l')) {
                    vis[nr][nc] = true;
                    prevR[nr][nc] = r;
                    prevC[nr][nc] = c;
                    q.add(new int[]{nr, nc});
                }
            }
        }

        List<int[]> path = new ArrayList<>();
        int r = rows - 1, c = cols - 1;
        if (!vis[r][c]) return path;

        while (!(r == 0 && c == 0)) {
            path.add(new int[]{r, c});
            int pr = prevR[r][c], pc = prevC[r][c];
            r = pr; c = pc;
        }
        path.add(new int[]{0, 0});
        Collections.reverse(path);
        return path;
    }

    private void decorate() {
        // Trampas, objetos y PORTALES 'g' (1–2 portales)
        int portalsPlaced = 0;
        int maxPortals = 2;

        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                if (isStartOrGoal(i, j)) continue;
                char cur = grid[i][j];
                if (cur == 'c') {
                    int r = rand.nextInt(100);
                    if (r < 6) {
                        grid[i][j] = 't';
                    } else if (r < 10) {
                        grid[i][j] = 'o';
                    } else if (r < 12 && portalsPlaced < maxPortals) {
                        grid[i][j] = 'g'; // portal verde
                        portalsPlaced++;
                    }
                }
            }
        }
    }

    public char[][] getGrid() {
        return grid;
    }
}