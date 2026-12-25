// Supabase Edge Function: parse-workout
// Recebe { text?: string, shareCode?: string, trainerName?: string }
// Converte mensagens livres do WhatsApp ou busca template por código curto no Postgres
// e faz fuzzy matching em português usando public.match_exercise_pt.

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.47.10";

interface ImportedExercise {
  raw_name: string;
  matched_exercise_slug: string | null;
  sets: number;
  reps: string;
  rest_seconds: number;
  trainer_notes: string;
}

interface ImportedDay {
  label: string;
  name: string;
  weekdays: number[];
  exercises: ImportedExercise[];
}

interface WorkoutImportPayload {
  title: string;
  trainer_name: string;
  days: ImportedDay[];
}

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
};

const dayHeaderRegex = /^(?:treino|ficha|dia)\s*([a-z0-9]+)(?:\s*[-:–]\s*(.*))?$/i;
const setsRepsRegex = /(\d{1,2})\s*(?:x|×|séries?\s*(?:de)?|series?\s*(?:de)?)\s*([0-9]+(?:\s*[-–a]\s*[0-9]+)?s?|falha|amrap)/i;
const restRegex = /(?:desc(?:anso)?\.?\s*)?(\d{1,3})\s*(s|seg|segundos?|min)\b/i;

function parseDays(rawText: string, trainerName: string): WorkoutImportPayload {
  const lines = rawText
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line.length > 0);

  const days: ImportedDay[] = [];
  let currentDay: ImportedDay | null = null;
  let planTitle = "Ficha Importada";

  for (const rawLine of lines) {
    const cleanLine = rawLine.replace(/^[*•\-–\d.)\s]+/, "").trim();
    const headerMatch = cleanLine.match(dayHeaderRegex);

    if (headerMatch) {
      const label = headerMatch[1].toUpperCase();
      const name = (headerMatch[2] || `Treino ${label}`).trim();
      currentDay = { label, name, weekdays: [], exercises: [] };
      days.push(currentDay);
      continue;
    }

    const setsMatch = cleanLine.match(setsRepsRegex);
    if (!setsMatch) {
      if (days.length === 0 && cleanLine.length >= 4 && cleanLine.length <= 60) {
        planTitle = cleanLine;
      }
      continue;
    }

    if (!currentDay) {
      currentDay = { label: "A", name: "Treino Geral", weekdays: [], exercises: [] };
      days.push(currentDay);
    }

    const sets = Number(setsMatch[1]);
    const reps = setsMatch[2].replace(/\s+/g, "").replace("–", "-");

    // Extrair notas após "obs:", "|" ou " - " após a faixa de séries/reps
    let trainerNotes = "";
    let workingLine = cleanLine;
    const obsSplit = workingLine.split(/\bobs\.?:\s*/i);
    if (obsSplit.length > 1) {
      workingLine = obsSplit[0].trim();
      trainerNotes = obsSplit.slice(1).join(" ").trim();
    } else if (workingLine.includes("|")) {
      const parts = workingLine.split("|");
      workingLine = parts[0].trim();
      trainerNotes = parts.slice(1).join(" ").trim();
    } else {
      const idx = setsMatch.index ?? 0;
      const tail = workingLine.slice(idx + setsMatch[0].length);
      const dashIdx = tail.search(/\s[-–]\s/);
      if (dashIdx >= 0) {
        trainerNotes = tail.slice(dashIdx + 3).trim();
        workingLine = workingLine.slice(0, idx + setsMatch[0].length + dashIdx).trim();
      }
    }

    // Extrair descanso fora da parte de reps (ex: 3x45s 45s -> descanso é o segundo 45s)
    const afterSets = workingLine.slice((setsMatch.index ?? 0) + setsMatch[0].length);
    const restMatch = afterSets.match(restRegex);
    let restSeconds = 60;
    if (restMatch) {
      const val = Number(restMatch[1]);
      restSeconds = restMatch[2].toLowerCase().startsWith("min") ? val * 60 : val;
    }

    const rawName = workingLine
      .slice(0, setsMatch.index ?? workingLine.length)
      .replace(/[-–:(\s]+$/, "")
      .trim();

    if (rawName.length >= 2) {
      currentDay.exercises.push({
        raw_name: rawName,
        matched_exercise_slug: null,
        sets,
        reps,
        rest_seconds: restSeconds,
        trainer_notes: trainerNotes,
      });
    }
  }

  return {
    title: planTitle,
    trainer_name: trainerName,
    days,
  };
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const body = await req.json();
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
    const authHeader = req.headers.get("Authorization") ?? "";

    const supabase = createClient(supabaseUrl, supabaseAnonKey, {
      global: { headers: authHeader ? { Authorization: authHeader } : {} },
    });

    if (body.shareCode) {
      const code = String(body.shareCode).trim().toUpperCase();
      const { data, error } = await supabase
        .from("shared_workout_templates")
        .select("payload")
        .eq("share_code", code)
        .maybeSingle();

      if (error) throw error;
      if (!data) {
        return new Response(JSON.stringify({ error: `Código ${code} não encontrado.` }), {
          status: 404,
          headers: { ...corsHeaders, "Content-Type": "application/json" },
        });
      }

      return new Response(JSON.stringify(data.payload), {
        status: 200,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const rawText = String(body.text ?? "").trim();
    if (!rawText) {
      return new Response(JSON.stringify({ error: "Envie 'text' ou 'shareCode'." }), {
        status: 400,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }

    const payload = parseDays(rawText, String(body.trainerName ?? "Personal Trainer"));

    for (const day of payload.days) {
      for (const exercise of day.exercises) {
        const { data: matches } = await supabase.rpc("match_exercise_pt", {
          search_term: exercise.raw_name,
        });
        if (matches && matches.length > 0 && matches[0].score >= 0.35) {
          exercise.matched_exercise_slug = matches[0].slug;
        }
      }
    }

    return new Response(JSON.stringify(payload), {
      status: 200,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  } catch (err) {
    return new Response(JSON.stringify({ error: String(err) }), {
      status: 500,
      headers: { ...corsHeaders, "Content-Type": "application/json" },
    });
  }
});
