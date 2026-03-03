package httpserver;

import java.util.List;

public record GameState(int secretNumber, List<Integer> guesses, boolean gameOver) {}
