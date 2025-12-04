import express from "express";
import cors from "cors";
import multer from "multer";

import { classifyTikTok } from "./controllers/classifyController.js";

const upload = multer();  // memory storage

const app = express();
app.use(cors());
app.use(express.json({ limit: "20mb" }));

app.post("/classify", upload.single("file"), (req, res, next) => {
  console.log("BODY:", req.body);
  console.log("FILE:", req.file);
  next();
}, classifyTikTok);

app.listen(8080, "0.0.0.0", () => {
  console.log("Server running on 0.0.0.0:8080");
});
