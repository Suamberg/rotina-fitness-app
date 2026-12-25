# Roteiro de Tarefas — RotinaFitness

Este arquivo orienta automaticamente qualquer nova sessão aberta no projeto **RotinaFitness** (Antigravity App/Web ou Antigravity IDE).

---

## Tarefa 1 (Imediata — Supabase MCP)
Provisionar o backend completo usando a skill `.agents/skills/supabase-mcp-setup/SKILL.md`:
1. Confirmar disponibilidade das ferramentas do MCP do Supabase (`list_projects`, `apply_migration`, `execute_sql`, `deploy_edge_function`, `get_project_url`, `get_publishable_keys`).
   - Se o MCP ainda não estiver conectado nesta sessão, exibir `<plugin-card catalog-id="supabase"></plugin-card>` em sua própria linha e aguardar o usuário conectar/reiniciar a sessão.
2. Aplicar `supabase/migrations/20261225000001_initial_schema.sql` via `apply_migration` (`name: "initial_schema"`).
3. Popular `supabase/seed.sql` via `execute_sql` (16 exercícios em PT-BR + fichas modelo `TR-2026` e `INIC-01`).
4. Publicar `supabase/functions/parse-workout/index.ts` via `deploy_edge_function` (`name: "parse-workout"`, `verify_jwt: false`).
5. Obter `SUPABASE_URL` e `SUPABASE_ANON_KEY` (nunca `service_role` key) e gravar em `local.properties` preservando `sdk.dir=/opt/android-sdk`.
6. Validar no Postgres (`select count(*) from public.exercises;` = `16` e `share_code` em `public.shared_workout_templates` = `INIC-01`, `TR-2026`) e rodar `./gradlew testDebugUnitTest assembleDebug`.

## Tarefa 2 (Autenticação Supabase Auth)
- Adicionar tela/fluxo de login e cadastro por e-mail/senha ou magic link no app Android usando `/auth/v1` via `Ktor` (`SupabaseRestClient`).
- Persistir sessão (`access_token`, `refresh_token`, `user_id`) de forma segura e enviar `Authorization: Bearer <access_token>` nas requisições autenticadas para atender às políticas RLS (`auth.uid() = user_id`).

## Tarefa 3 (Sincronização Bidirecional Completa)
- Expandir `SupabaseRestClient` e agendar um worker periódico no `WorkManager` para sincronizar (`push` de registros com `pendingSync = true` e `pull` por `updated_at`) as tabelas:
  - `workout_plans`, `workout_days`, `workout_day_exercises`, `workout_set_logs`
  - `medications`, `medication_logs`
  - `routines`, `routine_logs`
  - `water_logs` (já possui push inicial)

## Tarefa 4 (Qualidade & CI/CD)
- Criar workflow GitHub Actions (`.github/workflows/android-ci.yml`) executando `./gradlew testDebugUnitTest assembleDebug` a cada push e pull request na branch `main`.
