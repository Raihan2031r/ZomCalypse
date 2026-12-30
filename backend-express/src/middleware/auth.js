const jwt = require("jsonwebtoken");
const { pool } = require("../config/db");

function getJwtSecret() {
  const secret = process.env.JWT_SECRET;
  if (!secret) {
    throw new Error("JWT_SECRET environment variable is not set");
  }
  return secret;
}

function getJwtExpiresInSeconds() {
  const raw = Number(process.env.JWT_EXPIRATION || 86400000);
  if (!Number.isFinite(raw) || raw <= 0) {
    return 86400;
  }
  return Math.floor(raw / 1000);
}

function generateToken(username) {
  return jwt.sign({ sub: username }, getJwtSecret(), {
    algorithm: "HS256",
    expiresIn: getJwtExpiresInSeconds(),
  });
}

async function authenticateToken(req, res, next) {
  const authHeader = req.headers.authorization;
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    return res.status(401).json({ error: "Missing or invalid Authorization header" });
  }

  const token = authHeader.slice(7);

  try {
    const payload = jwt.verify(token, getJwtSecret(), { algorithms: ["HS256"] });
    const username = payload.sub;
    if (!username) {
      return res.status(401).json({ error: "Invalid token payload" });
    }

    const result = await pool.query(
      "SELECT player_id, username, created_at, updated_at FROM players WHERE username = $1",
      [username]
    );

    if (result.rows.length === 0) {
      return res.status(401).json({ error: "Player not found" });
    }

    const row = result.rows[0];
    req.user = {
      playerId: row.player_id,
      username: row.username,
      createdAt: row.created_at,
      updatedAt: row.updated_at,
    };

    return next();
  } catch (err) {
    return res.status(401).json({ error: "Invalid or expired token" });
  }
}

module.exports = {
  authenticateToken,
  generateToken,
};
