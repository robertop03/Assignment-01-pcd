package model;

import java.util.List;

public record GameSnapshot(
        List<Ball> balls,
        int humanScore,
        int botScore,
        boolean gameOver,
        String winner,
        Player currentTurn,
        boolean shotInProgress
) {}