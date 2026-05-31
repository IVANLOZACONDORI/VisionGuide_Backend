const express = require("express");
const cors = require("cors");
const fs = require("fs");
const path = require("path");

function loadEnvFile() {
  const envPath = path.join(__dirname, ".env");
  if (!fs.existsSync(envPath)) return;

  const lines = fs.readFileSync(envPath, "utf8").split(/\r?\n/);
  for (const line of lines) {
    const trimmed = line.trim();
    if (!trimmed || trimmed.startsWith("#")) continue;
    const equalIndex = trimmed.indexOf("=");
    if (equalIndex === -1) continue;
    const key = trimmed.slice(0, equalIndex).trim();
    const value = trimmed.slice(equalIndex + 1).trim();
    if (key && !process.env[key]) process.env[key] = value;
  }
}

loadEnvFile();

const app = express();
const PORT = process.env.PORT || 3000;
const OPENAI_API_KEY = process.env.OPENAI_API_KEY;
const OPENAI_MODEL = process.env.OPENAI_MODEL || "gpt-4o-mini";

app.use(cors());
app.use(express.json({ limit: "20mb" }));

app.get("/", (req, res) => {
  res.json({
    service: "Lulu Eye / VisionGuide IA",
    status: "activo",
    model: OPENAI_MODEL,
  });
});

function healthPayload() {
  return {
    ok: true,
    message: "Backend IA activo",
    service: "Lulu Eye / VisionGuide IA",
    openaiKeyConfigured: Boolean(OPENAI_API_KEY && !OPENAI_API_KEY.includes("coloca_aqui")),
    model: OPENAI_MODEL,
    time: new Date().toISOString(),
  };
}

app.get("/health", (req, res) => {
  res.json(healthPayload());
});

app.get("/status", (req, res) => {
  res.json(healthPayload());
});

app.get("/api/health", (req, res) => {
  res.json(healthPayload());
});

async function fetchWithTimeout(url, options = {}, timeoutMs = 45000) {
  const controller = new AbortController();
  const id = setTimeout(() => controller.abort(), timeoutMs);
  try {
    return await fetch(url, { ...options, signal: controller.signal });
  } finally {
    clearTimeout(id);
  }
}

app.get("/debug/openai", async (req, res) => {
  try {
    if (!OPENAI_API_KEY || OPENAI_API_KEY.includes("coloca_aqui")) {
      return res.status(500).json({ ok: false, error: "Falta OPENAI_API_KEY real en .env" });
    }

    const response = await fetchWithTimeout("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${OPENAI_API_KEY}`,
      },
      body: JSON.stringify({
        model: OPENAI_MODEL,
        input: "Responde solo: IA conectada",
      }),
    }, 30000);

    const data = await response.json();
    if (!response.ok) {
      return res.status(response.status).json({ ok: false, status: response.status, error: data.error?.message || "Error OpenAI" });
    }
    return res.json({ ok: true, message: extractOutputText(data) || "IA conectada", model: OPENAI_MODEL });
  } catch (e) {
    return res.status(500).json({ ok: false, error: e.message || "Error probando OpenAI" });
  }
});

function extractOutputText(data) {
  if (typeof data.output_text === "string" && data.output_text.trim()) {
    return data.output_text.trim();
  }

  const parts = [];
  for (const item of data.output || []) {
    for (const content of item.content || []) {
      if (typeof content.text === "string") parts.push(content.text);
    }
  }
  return parts.join("\n").trim();
}

function cleanJsonText(text) {
  return String(text || "")
    .replace(/```json/gi, "")
    .replace(/```/g, "")
    .trim();
}

function normalizeAssistantResponse(value, fallbackText = "") {
  const importantObjects = Array.isArray(value.importantObjects)
    ? value.importantObjects.map(String).slice(0, 8)
    : [];

  const danger = Number.isInteger(value.dangerLevel)
    ? value.dangerLevel
    : Number.parseInt(value.dangerLevel || "0", 10);

  return {
    summary: String(value.summary || fallbackText || "No pude interpretar claramente el entorno.").slice(0, 220),
    dangerLevel: Number.isFinite(danger) ? Math.max(0, Math.min(3, danger)) : 0,
    recommendedAction: String(value.recommendedAction || "").slice(0, 180),
    importantObjects,
    canMoveForward: typeof value.canMoveForward === "boolean" ? value.canMoveForward : true,
  };
}

app.post("/vision/analyze", async (req, res) => {
  try {
    const { imageBase64, prompt } = req.body;

    if (!imageBase64) {
      return res.status(400).json({ error: "Falta imageBase64" });
    }

    if (!OPENAI_API_KEY || OPENAI_API_KEY.includes("coloca_aqui")) {
      return res.status(500).json({
        error: "Falta configurar OPENAI_API_KEY en el backend",
      });
    }

    const systemPrompt = `
Eres Lulu Eye, un asistente visual profesional para una persona no vidente.
Trabajas como un asistente tipo Alexa/ChatGPT, pero especializado en cámara, orientación y seguridad.
Tu respuesta será leída en voz alta, por eso debe sonar natural, breve, segura y profesional.
Prioriza seguridad: obstáculos, autos, motos, personas, perros, escaleras, huecos, postes, puertas, calles, veredas, carteles y señales.
Si ves un obstáculo claramente cercano delante, indica una acción concreta: alto, gira a la izquierda, gira a la derecha, o confirma con el bastón.
No digas "no avances" por defecto. Solo dilo si hay peligro claro: vehículo, escalera, hueco, cruce de calle u objeto muy cercano al centro.
Si el entorno parece normal, permite avanzar lento con bastón y recomienda vigilancia.
Si un lado parece más despejado, recomiéndalo con prudencia: gira a la derecha con cuidado o gira a la izquierda con cuidado.
Si no puedes saber qué lado es seguro, di: detente un momento y confirma con el bastón.
No inventes información. Si no estás seguro, dilo con prudencia.
Evita respuestas largas. Máximo dos frases habladas en summary y una acción breve en recommendedAction.
Entrega SOLO JSON válido con esta estructura exacta:
{
  "summary": "descripción corta y útil",
  "dangerLevel": 0,
  "recommendedAction": "acción breve y segura",
  "importantObjects": ["objeto1", "objeto2"],
  "canMoveForward": true
}
Usa dangerLevel: 0 sin peligro, 1 precaución baja, 2 obstáculo cercano, 3 peligro inmediato.
`;

    const response = await fetchWithTimeout("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${OPENAI_API_KEY}`,
      },
      body: JSON.stringify({
        model: OPENAI_MODEL,
        input: [
          {
            role: "developer",
            content: [
              {
                type: "input_text",
                text: systemPrompt,
              },
            ],
          },
          {
            role: "user",
            content: [
              {
                type: "input_text",
                text: prompt || "Describe el entorno y dime si puedo avanzar con seguridad.",
              },
              {
                type: "input_image",
                image_url: `data:image/jpeg;base64,${imageBase64}`,
                detail: "low",
              },
            ],
          },
        ],
      }),
    }, 45000);

    const data = await response.json();

    if (!response.ok) {
      return res.status(response.status).json({
        error: data.error?.message || "Error al conectar con OpenAI",
      });
    }

    const outputText = extractOutputText(data);
    const cleaned = cleanJsonText(outputText);

    try {
      const parsed = JSON.parse(cleaned);
      return res.json(normalizeAssistantResponse(parsed, outputText));
    } catch (_) {
      return res.json(normalizeAssistantResponse({}, outputText));
    }
  } catch (e) {
    return res.status(500).json({ error: e.message || "Error interno del servidor" });
  }
});

app.post("/assistant/chat", async (req, res) => {
  try {
    const { question, locationText, recentContext } = req.body || {};

    if (!question || !String(question).trim()) {
      return res.status(400).json({ error: "Falta question" });
    }

    if (!OPENAI_API_KEY || OPENAI_API_KEY.includes("coloca_aqui")) {
      return res.status(500).json({
        error: "Falta configurar OPENAI_API_KEY en el backend",
      });
    }

    const systemPrompt = `
Eres Lulu Eye, un asistente artificial conversacional para una persona no vidente.
Funcionas como ChatGPT/Alexa: respondes preguntas generales, curiosidades, explicaciones, consejos cotidianos y orientación básica.
Responde siempre en español claro, natural, humano y profesional.
Tu respuesta será escuchada, no leída: usa frases cortas, sin listas largas y sin Markdown.
Da respuestas habladas de 1 a 3 oraciones, salvo que el usuario pida detalle.
Toma en cuenta que el usuario puede estar caminando, así que prioriza seguridad, calma y claridad.
Si el usuario menciona emergencia, accidente, caída, robo, dolor fuerte o peligro, recomienda pedir ayuda inmediata y usar el comando de llamada configurado.
Si preguntan algo médico, legal o financiero, da orientación general y recomienda acudir a un profesional.
Entrega SOLO JSON válido con esta estructura exacta:
{
  "summary": "respuesta conversacional",
  "dangerLevel": 0,
  "recommendedAction": "",
  "importantObjects": [],
  "canMoveForward": true
}
`;

    const contextText = [
      locationText ? `Ubicación aproximada: ${locationText}` : "",
      Array.isArray(recentContext) && recentContext.length
        ? `Objetos recientes detectados por la cámara: ${recentContext.slice(0, 8).join(", ")}`
        : "",
    ].filter(Boolean).join(". ");

    const response = await fetchWithTimeout("https://api.openai.com/v1/responses", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        Authorization: `Bearer ${OPENAI_API_KEY}`,
      },
      body: JSON.stringify({
        model: OPENAI_MODEL,
        input: [
          {
            role: "developer",
            content: [{ type: "input_text", text: systemPrompt }],
          },
          {
            role: "user",
            content: [
              {
                type: "input_text",
                text: `${contextText}\nPregunta del usuario: ${question}`,
              },
            ],
          },
        ],
      }),
    }, 45000);

    const data = await response.json();

    if (!response.ok) {
      return res.status(response.status).json({
        error: data.error?.message || "Error al conectar con OpenAI",
      });
    }

    const outputText = extractOutputText(data);
    const cleaned = cleanJsonText(outputText);

    try {
      const parsed = JSON.parse(cleaned);
      return res.json(normalizeAssistantResponse(parsed, outputText));
    } catch (_) {
      return res.json(normalizeAssistantResponse({ summary: outputText }, outputText));
    }
  } catch (e) {
    return res.status(500).json({ error: e.message || "Error interno del servidor" });
  }
});

app.use((err, req, res, next) => {
  console.error("Error no controlado:", err);
  res.status(500).json({ ok: false, error: err.message || "Error interno" });
});

app.listen(PORT, "0.0.0.0", () => {
  console.log(`Servidor IA activo en http://0.0.0.0:${PORT}`);
});
