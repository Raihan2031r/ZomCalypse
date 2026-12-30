require("dotenv").config();

const app = require("./app");

const PORT = Number(process.env.PORT || 8081);

app.listen(PORT, () => {
  console.log(`ZomCalypse Express backend listening on port ${PORT}`);
});
