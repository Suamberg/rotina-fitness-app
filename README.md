# RotinaFitness (Android + Supabase + Antigravity IDE)

Aplicativo Android nativo em **Kotlin + Jetpack Compose (Material 3)** com arquitetura **Offline-First** (Room + DataStore + `AlarmManager` + `WorkManager`) e backend preparado para **Supabase** (PostgreSQL + `pg_trgm` + RLS + Edge Functions).

## O que está pronto neste projeto

1. **Tela Hoje**: Progresso de água (`+250 ml` / `+500 ml`), treino do dia, remédios com confirmação de dose (baixa automática de estoque e alerta de estoque baixo) e checklist da rotina diária.
2. **Treino & Guia de Exercícios**:
   - Divisões (`Treino A`, `B`, `C`), registro de séries/carga (`kg`)/repetições e **cronômetro de descanso ao vivo** (`-15s`, `+15s`, `Pular`).
   - Botão **Guia de Execução e Postura** com recomendação do personal em destaque, músculos primários/secundários, equipamento, passo a passo numerado e erros comuns.
   - **3 canais simples para importar fichas** (botão **Importar** ou compartilhamento direto do Android):
     1. **WhatsApp / Texto**: cole a mensagem do personal (ou use *Compartilhar → RotinaFitness* direto do WhatsApp). O parser reconhece divisões, séries, repetições, descanso e observações, e vincula cada exercício ao guia em português.
     2. **Código do Personal**: digite códigos como `TR-2026` ou `INIC-01` (ou abra o deep link `rotinafitness://import/TR-2026`).
     3. **JSON canônico**: importação 100% offline.
3. **Remédios de Uso Diário**: alarmes exatos via `AlarmManager.setExactAndAllowWhileIdle` (com fallback seguro no Android 12+ caso a permissão não esteja concedida), re-agendamento após reiniciar o aparelho (`BOOT_COMPLETED`) e controle de estoque.
4. **Consumo de Água**: meta ajustável, botões rápidos (`200 ml`, `300 ml`, `500 ml`), histórico diário e lembretes automáticos via `WorkManager` respeitando janela acordada e parando ao atingir a meta.
5. **Rotina & Hábitos**: checklist diário e cadastro de novos hábitos.
6. **Backend Supabase (`supabase/`)**:
   - `supabase/migrations/20261225000001_initial_schema.sql` — schema completo, `pg_trgm`, `match_exercise_pt`, triggers `updated_at` e RLS em todas as tabelas.
   - `supabase/seed.sql` — 16 exercícios completos em PT-BR + fichas modelo `TR-2026` e `INIC-01`.
   - `supabase/functions/parse-workout/index.ts` — Edge Function para parsing remoto de treinos e resolução de código curto.

## Como usar no Antigravity IDE e conectar o MCP do Supabase

1. Abra a pasta `rotina-fitness-app/` no **Antigravity IDE**. O editor reconhece automaticamente:
   - `AGENTS.md` (regras de arquitetura);
   - `.agents/skills/supabase-mcp-setup/SKILL.md` (runbook de provisionamento do Supabase);
   - `.vscode/tasks.json` (atalhos de build e testes).
2. No painel lateral do agente, clique em **`...` > MCP Servers** (ou copie `mcp_config.example.json` para `~/.gemini/config/mcp_config.json`) e adicione/autentique o servidor oficial do Supabase:
   ```json
   {
     "mcpServers": {
       "supabase": {
         "url": "https://mcp.supabase.com/mcp"
       }
     }
   }
   ```
3. Inicie uma nova conversa no Antigravity IDE dentro deste workspace e peça:
   > *"Use a skill `supabase-mcp-setup` para aplicar a migration, popular o seed, publicar a Edge Function `parse-workout` e preencher `local.properties`."*

## Como compilar e testar localmente

Pré-requisitos: JDK 17+ e Android SDK (API 35).

```bash
./gradlew testDebugUnitTest assembleDebug
```

O APK de depuração será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

> **Nota:** mesmo sem `SUPABASE_URL` e `SUPABASE_ANON_KEY` preenchidos em `local.properties`, o app compila e funciona 100% offline com os 16 exercícios e os códigos de teste `TR-2026` e `INIC-01`.
