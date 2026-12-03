
package dev.suraj.snake;

import com.googlecode.lanterna.TerminalSize;
import com.googlecode.lanterna.TextColor;
import com.googlecode.lanterna.input.KeyStroke;
import com.googlecode.lanterna.input.KeyType;
import com.googlecode.lanterna.screen.Screen;
import com.googlecode.lanterna.screen.TerminalScreen;
import com.googlecode.lanterna.terminal.DefaultTerminalFactory;
import com.googlecode.lanterna.graphics.TextGraphics;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Random;

public final class Main {
    private static final int WIDTH = 34;
    private static final int HEIGHT = 18;
    private static final Random RANDOM = new Random();

    private enum Difficulty {
        EASY(200),
        MEDIUM(125),
        HARD(75);

        final long tickMs;

        Difficulty(long tickMs) {
            this.tickMs = tickMs;
        }
    }

    private Difficulty difficulty = Difficulty.MEDIUM;
    private boolean started = false;

    private enum Direction {
        UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

        final int dx;
        final int dy;

        Direction(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        boolean opposite(Direction other) {
            return dx + other.dx == 0 && dy + other.dy == 0;
        }
    }

    private record Point(int x, int y) {}

    private final Deque<Point> snake = new ArrayDeque<>();
    private Direction direction = Direction.RIGHT;
    private Direction queuedDirection = Direction.RIGHT;
    private Point food;
    private int score;
    private boolean paused;
    private boolean gameOver;

    public static void main(String[] args) throws IOException {
        new Main().run();
    }

    private void run() throws IOException {
        DefaultTerminalFactory factory = new DefaultTerminalFactory();
        factory.setInitialTerminalSize(new TerminalSize(90, 30));

        try (Screen screen = new TerminalScreen(factory.createTerminal())) {
            screen.startScreen();
            screen.setCursorPosition(null);

            if (!selectDifficulty(screen)) {
                return;
            }

            reset();

            boolean quit = false;
            long lastTick = System.currentTimeMillis();

            while (!quit) {
                KeyStroke key;

                while ((key = screen.pollInput()) != null) {
                    if (key.getKeyType() == KeyType.Escape) {
                        quit = true;
                    } else if (key.getKeyType() == KeyType.ArrowUp) {
                        setDirection(Direction.UP);
                    } else if (key.getKeyType() == KeyType.ArrowDown) {
                        setDirection(Direction.DOWN);
                    } else if (key.getKeyType() == KeyType.ArrowLeft) {
                        setDirection(Direction.LEFT);
                    } else if (key.getKeyType() == KeyType.ArrowRight) {
                        setDirection(Direction.RIGHT);
                    } else if (key.getKeyType() == KeyType.Character
                            && key.getCharacter() != null) {

                        char c = Character.toLowerCase(key.getCharacter());

                        switch (c) {
                            case 'w' -> setDirection(Direction.UP);
                            case 's' -> setDirection(Direction.DOWN);
                            case 'a' -> setDirection(Direction.LEFT);
                            case 'd' -> setDirection(Direction.RIGHT);
                            case ' ' -> paused = !paused;
                            case 'q' -> quit = true;
                            case 'r' -> {
                                if (gameOver) {
                                    started = false;

                                    if (!selectDifficulty(screen)) {
                                        quit = true;
                                    } else {
                                        reset();
                                        lastTick = System.currentTimeMillis();
                                    }
                                }
                            }
                        }
                    }
                }

                long now = System.currentTimeMillis();

                if (!paused && !gameOver
                        && now - lastTick >= difficulty.tickMs) {
                    update();
                    lastTick = now;
                }

                render(screen);
                screen.refresh();

                try {
                    Thread.sleep(12);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            screen.stopScreen();
        }
    }

    private void reset() {
        snake.clear();

        int y = HEIGHT / 2;

        snake.add(new Point(WIDTH / 2, y));
        snake.add(new Point(WIDTH / 2 - 1, y));
        snake.add(new Point(WIDTH / 2 - 2, y));

        direction = queuedDirection = Direction.RIGHT;
        score = 0;
        paused = false;
        gameOver = false;

        spawnFood();
    }

    private void setDirection(Direction next) {
        if (!next.opposite(direction)) {
            queuedDirection = next;
        }
    }

    private void update() {
        direction = queuedDirection;

        Point head = snake.peekFirst();
        Point next = new Point(
                head.x + direction.dx,
                head.y + direction.dy
        );

        boolean eating = next.equals(food);

        if (next.x < 0 || next.x >= WIDTH
                || next.y < 0 || next.y >= HEIGHT) {
            gameOver = true;
            return;
        }

        // Moving into the current tail cell is safe when the tail moves away.
        Point tail = snake.peekLast();

        for (Point part : snake) {
            if (part.equals(next) && (eating || !part.equals(tail))) {
                gameOver = true;
                return;
            }
        }

        snake.addFirst(next);

        if (eating) {
            score += 10;
            spawnFood();
        } else {
            snake.removeLast();
        }
    }

    private void spawnFood() {
        if (snake.size() >= WIDTH * HEIGHT) {
            gameOver = true;
            return;
        }

        Point candidate;

        do {
            candidate = new Point(
                    RANDOM.nextInt(WIDTH),
                    RANDOM.nextInt(HEIGHT)
            );
        } while (snake.contains(candidate));

        food = candidate;
    }

    private void render(Screen screen) {
        screen.clear();

        TextGraphics g = screen.newTextGraphics();
        TerminalSize size = screen.getTerminalSize();

        int boardWidth = WIDTH * 2;
        int left = Math.max(1, (size.getColumns() - boardWidth - 2) / 2);
        int top = Math.max(1, (size.getRows() - (HEIGHT + 5)) / 2);

        g.setBackgroundColor(TextColor.ANSI.BLACK);
        g.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);

        g.putString(left, top, "S N A K E");
        g.putString(left + 13, top, "SCORE: " + score);
        g.putString(left, top + 1,
                "Arrows/WASD: move   Space: pause   Q/Esc: quit");

        int boardY = top + 3;

        // Top border
        g.putString(left, boardY,
                "+" + "-".repeat(boardWidth) + "+");

        // Side borders
        for (int y = 0; y < HEIGHT; y++) {
            g.putString(left, boardY + 1 + y, "|");
            g.putString(left + boardWidth + 1, boardY + 1 + y, "|");
        }

        // Bottom border
        g.putString(left, boardY + HEIGHT + 1,
                "+" + "-".repeat(boardWidth) + "+");

        // Food
        if (food != null) {
            g.setForegroundColor(TextColor.ANSI.RED_BRIGHT);
            g.putString(
                    left + 1 + food.x * 2,
                    boardY + 1 + food.y,
                    "()"
            );
        }

        // Snake
        boolean first = true;

        for (Point p : snake) {
            g.setForegroundColor(
                    first
                            ? TextColor.ANSI.YELLOW_BRIGHT
                            : TextColor.ANSI.GREEN_BRIGHT
            );

            g.putString(
                    left + 1 + p.x * 2,
                    boardY + 1 + p.y,
                    "[]"
            );

            first = false;
        }

        // Status
        g.setForegroundColor(TextColor.ANSI.CYAN_BRIGHT);

        if (gameOver) {
            g.putString(left, boardY + HEIGHT + 3,
                    "GAME OVER | Score: " + score + " | Press R to restart");
        } else if (paused) {
            g.putString(left, boardY + HEIGHT + 3,
                    "PAUSED | Press Space to resume");
        } else {
            g.putString(left, boardY + HEIGHT + 3,
                    "Eat food to grow. Avoid walls and yourself.");
        }

        if (size.getColumns() < boardWidth + 8
                || size.getRows() < HEIGHT + 8) {
            g.setForegroundColor(TextColor.ANSI.YELLOW_BRIGHT);
            g.putString(1, size.getRows() - 1,
                    "Enlarge terminal to at least 80 columns x 26 rows.");
        }
    }

    private boolean selectDifficulty(Screen screen) throws IOException {
        int selected = 1;

        while (!started) {
            screen.clear();

            TextGraphics g = screen.newTextGraphics();
            TerminalSize size = screen.getTerminalSize();

            int centerX = size.getColumns() / 2;
            int centerY = size.getRows() / 2;

            g.setForegroundColor(TextColor.ANSI.GREEN_BRIGHT);
            g.putString(centerX - 7, centerY - 5, "S N A K E");

            g.setForegroundColor(TextColor.ANSI.WHITE_BRIGHT);
            g.putString(centerX - 9, centerY - 2, "SELECT DIFFICULTY");

            String[] modes = {"EASY", "MEDIUM", "HARD"};

            for (int i = 0; i < modes.length; i++) {
                g.setForegroundColor(
                        selected == i
                                ? TextColor.ANSI.YELLOW
                                : TextColor.ANSI.WHITE_BRIGHT
                );

                g.putString(
                        centerX - 4,
                        centerY + i,
                        (selected == i ? "> " : "  ") + modes[i]
                );
            }

            g.setForegroundColor(TextColor.ANSI.CYAN_BRIGHT);
            g.putString(centerX - 12, centerY + 5,
                    "UP/DOWN: Select   ENTER: Start");

            screen.refresh();

            KeyStroke key = screen.readInput();

            if (key == null) {
                continue;
            }

            if (key.getKeyType() == KeyType.ArrowUp) {
                selected = (selected + 2) % 3;
            } else if (key.getKeyType() == KeyType.ArrowDown) {
                selected = (selected + 1) % 3;
            } else if (key.getKeyType() == KeyType.Enter) {
                difficulty = Difficulty.values()[selected];
                started = true;
            } else if (key.getKeyType() == KeyType.Escape
                    || (key.getKeyType() == KeyType.Character
                    && key.getCharacter() != null
                    && Character.toLowerCase(key.getCharacter()) == 'q')) {
                return false;
            }
        }

        return true;
    }
}
