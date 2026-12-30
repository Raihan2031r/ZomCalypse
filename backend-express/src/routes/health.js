const express = require("express");

const router = express.Router();

router.get("/info", (_req, res) => {
  res.json({
    status: "online",
    message: "Backend is running smoothly!",
    version: "1.0.0",
  });
});

module.exports = router;
