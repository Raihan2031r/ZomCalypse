const express = require("express");
const { pool } = require("../config/db");
const { authenticateToken } = require("../middleware/auth");

const router = express.Router();

// Public leaderboard endpoint matching Spring Boot SecurityConfiguration
router.get("/leaderboard/high-score", async (req, res) => {
  const parsedLimit = Number.parseInt(req.query.limit, 10);
  const limit = Number.isFinite(parsedLimit) && parsedLimit > 0 ? parsedLimit : 5;

  try {
    const result = await pool.query(
      `SELECT p.username, s.total_score
       FROM scores s
       JOIN players p ON s.player_id = p.player_id
       ORDER BY s.total_score DESC
       LIMIT $1`,
      [limit]
    );

    const leaderboard = result.rows.map((row) => ({
      player: { username: row.username },
      value: row.total_score,
    }));

    return res.json(leaderboard);
  } catch (err) {
    console.error("Leaderboard error:", err);
    return res.status(500).json({ error: "Failed to fetch leaderboard" });
  }
});

router.get("/me", authenticateToken, (req, res) => {
  return res.json(req.user);
});

router.get("/", authenticateToken, async (_req, res) => {
  try {
    const result = await pool.query(
      "SELECT player_id, username, created_at, updated_at FROM players ORDER BY created_at DESC"
    );

    const players = result.rows.map((row) => ({
      playerId: row.player_id,
      username: row.username,
      createdAt: row.created_at,
      updatedAt: row.updated_at,
    }));

    return res.json(players);
  } catch (err) {
    console.error("Get players error:", err);
    return res.status(500).json({ error: "Failed to fetch players" });
  }
});

module.exports = router;
