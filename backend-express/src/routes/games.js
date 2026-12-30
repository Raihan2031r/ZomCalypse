const express = require("express");
const { pool } = require("../config/db");
const { authenticateToken } = require("../middleware/auth");

const router = express.Router();

router.post("/save", authenticateToken, async (req, res) => {
  const {
    gameDifficulty = "NORMAL",
    zombiesKilled = 0,
    gameDay = 0,
    gameHour = 0,
    gameMinute = 0,
    spentScore = 0,
    playerHP = 100,
    playerEnergy = 100,
    playerSatiation = 100,
    playerHydration = 100,
    currentWeapon = null,
    playerPosition = { x: 0, y: 0 },
    inventoryItems = [],
    activeZombies = [],
  } = req.body || {};

  try {
    await pool.query(
      `INSERT INTO games (
        player_id,
        game_difficulty,
        zombies_killed,
        game_day,
        game_hour,
        game_minute,
        spent_score,
        player_hp,
        player_energy,
        player_satiation,
        player_hydration,
        current_weapon,
        player_position,
        inventory_items,
        active_zombies
      ) VALUES (
        $1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13::jsonb, $14::jsonb, $15::jsonb
      )`,
      [
        req.user.playerId,
        gameDifficulty,
        zombiesKilled,
        gameDay,
        gameHour,
        gameMinute,
        spentScore,
        playerHP,
        playerEnergy,
        playerSatiation,
        playerHydration,
        currentWeapon,
        JSON.stringify(playerPosition ?? { x: 0, y: 0 }),
        JSON.stringify(inventoryItems ?? []),
        JSON.stringify(activeZombies ?? []),
      ]
    );

    return res.json({ message: "Game state saved successfully to cloud!" });
  } catch (err) {
    console.error("Save game error:", err);
    return res.status(500).json({ error: "Failed to save game state" });
  }
});

router.get("/", authenticateToken, async (req, res) => {
  try {
    const result = await pool.query(
      `SELECT
        game_id,
        game_difficulty,
        zombies_killed,
        game_day,
        game_hour,
        game_minute,
        spent_score,
        player_hp,
        player_energy,
        player_satiation,
        player_hydration,
        current_weapon,
        player_position,
        inventory_items,
        active_zombies,
        created_at,
        updated_at
       FROM games
       WHERE player_id = $1
       ORDER BY updated_at DESC`,
      [req.user.playerId]
    );

    const saves = result.rows.map((game) => ({
      gameId: game.game_id,
      gameDifficulty: game.game_difficulty,
      zombiesKilled: game.zombies_killed,
      gameDay: game.game_day,
      gameHour: game.game_hour,
      gameMinute: game.game_minute,
      spentScore: game.spent_score,
      playerHP: game.player_hp,
      playerEnergy: game.player_energy,
      playerSatiation: game.player_satiation,
      playerHydration: game.player_hydration,
      currentWeapon: game.current_weapon,
      playerPosition: game.player_position,
      inventoryItems: game.inventory_items,
      activeZombies: game.active_zombies,
      createdAt: game.created_at,
      updatedAt: game.updated_at,
    }));

    return res.json(saves);
  } catch (err) {
    console.error("Get saves error:", err);
    return res.status(500).json({ error: "Failed to fetch cloud saves" });
  }
});

module.exports = router;
