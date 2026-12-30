const express = require("express");
const { pool } = require("../config/db");
const { authenticateToken } = require("../middleware/auth");

const router = express.Router();

router.post("/", authenticateToken, async (req, res) => {
  const { value = 0, zombies_killed = 0, days_Passed = 0 } = req.body || {};

  try {
    await pool.query(
      `INSERT INTO scores (player_id, total_score, zombies_killed, days_survived)
       VALUES ($1, $2, $3, $4)`,
      [req.user.playerId, value, zombies_killed, days_Passed]
    );

    return res.json({ message: "Score berhasil disimpan ke Database!" });
  } catch (err) {
    console.error("Submit score error:", err);
    return res.status(500).json({ error: "Failed to submit score" });
  }
});

module.exports = router;
