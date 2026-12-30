const express = require("express");
const bcrypt = require("bcryptjs");
const { pool } = require("../config/db");
const { generateToken } = require("../middleware/auth");

const router = express.Router();

router.post("/signup", async (req, res) => {
  const { username, password } = req.body || {};

  if (!username || !password) {
    return res.status(400).json({ error: "Username dan password wajib diisi!" });
  }

  try {
    const existing = await pool.query(
      "SELECT 1 FROM players WHERE username = $1",
      [username]
    );

    if (existing.rows.length > 0) {
      return res.status(400).json({ error: "Username sudah digunakan!" });
    }

    const hashedPassword = await bcrypt.hash(password, 10);
    const result = await pool.query(
      `INSERT INTO players (username, password)
       VALUES ($1, $2)
       RETURNING player_id, username, created_at, updated_at`,
      [username, hashedPassword]
    );

    const player = result.rows[0];
    return res.json({
      playerId: player.player_id,
      username: player.username,
      createdAt: player.created_at,
      updatedAt: player.updated_at,
    });
  } catch (err) {
    console.error("Signup error:", err);
    return res.status(400).json({ error: err.message });
  }
});

router.post("/login", async (req, res) => {
  const { username, password } = req.body || {};

  if (!username || !password) {
    return res.status(400).json({ error: "Username atau Password salah!" });
  }

  try {
    const result = await pool.query(
      "SELECT player_id, username, password FROM players WHERE username = $1",
      [username]
    );

    if (result.rows.length === 0) {
      return res.status(400).json({ error: "Username atau Password salah!" });
    }

    const player = result.rows[0];
    const isMatch = await bcrypt.compare(password, player.password);
    if (!isMatch) {
      return res.status(400).json({ error: "Username atau Password salah!" });
    }

    const token = generateToken(player.username);
    return res.json({ token });
  } catch (err) {
    console.error("Login error:", err);
    return res.status(400).json({ error: "Username atau Password salah!" });
  }
});

module.exports = router;
