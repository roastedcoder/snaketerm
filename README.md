# Snake Terminal

A terminal-native Snake game written in Java 21 using Lanterna.

## Requirements
- Java 21+
- Maven 3.8+
- A terminal that supports interactive keyboard input

## Run
```bash
mvn clean compile exec:java -Dexec.mainClass=dev.suraj.snake.Main
```

If Maven doesn't recognize `exec:java`, add the exec plugin invocation:
```bash
mvn org.codehaus.mojo:exec-maven-plugin:3.5.0:java -Dexec.mainClass=dev.suraj.snake.Main
```

## Controls
- Arrow keys: move
- Space: pause / resume
- R: restart after game over
- Q or Esc: quit

The terminal is restored when the application exits.
