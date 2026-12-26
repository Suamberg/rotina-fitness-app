# Roteiro de Tarefas — RotinaFitness

Este arquivo orienta automaticamente qualquer nova sessão aberta no projeto **RotinaFitness** (Antigravity App/Web ou Antigravity IDE).

---

## Tarefa 1 (Concluída — Supabase MCP)
- [x] Projeto Supabase criado e ativo: `rotina-fitness` (`hqysrfrzughzxrnpvfms`, região `sa-east-1`).
- [x] Migration inicial aplicada (`supabase/migrations/20261225000001_initial_schema.sql`) + migration de otimização RLS/índices e colunas de sync (`supabase/migrations/20261225000002_sync_columns_and_rls_optimization.sql`).
- [x] Seed aplicado (`public.exercises` = `16` exercícios em PT-BR; `public.shared_workout_templates` = `INIC-01`, `TR-2026`).
- [x] Edge Function `parse-workout` publicada (`verify_jwt: false`) e validada via HTTP 200.
- [x] `local.properties` configurado localmente (fora do Git) com `sdk.dir`, `SUPABASE_URL` e chave pública publishable (`SUPABASE_ANON_KEY`).
- [x] Validado `./gradlew testDebugUnitTest assembleDebug` com sucesso.

## Tarefa 2 (Concluída — Autenticação Supabase Auth)
- [x] Fluxo de login, cadastro por e-mail/senha e Magic Link (`rotinafitness://auth/callback`) implementado via `/auth/v1` em `SupabaseRestClient` + `AuthDialog` (acessível no topo da `TodayScreen`).
- [x] Persistência segura da sessão (`access_token`, `refresh_token`, `user_id`, `email`, `expires_at`) com criptografia AES-256-GCM no `AndroidKeyStore` (`SecureAuthSessionStore`) e refresh automático de token expirado.
- [x] Envio de `Authorization: Bearer <access_token>` nas requisições autenticadas para atender às políticas RLS (`(select auth.uid()) = user_id`), mantendo modo 100% offline-first quando deslogado.

## Tarefa 3 (Concluída — Sincronização Bidirecional Completa)
- [x] `SupabaseRestClient`, `SyncMappers`, `AppDao` e `FitnessRepository` expandidos com push (`pendingSync = true`) e delta pull (`updated_at > lastSyncIso` com resolução Last-Write-Wins) em ordem topológica para todas as 9 tabelas:
  - `workout_plans`, `workout_days`, `workout_day_exercises`, `workout_set_logs`
  - `medications`, `medication_logs`
  - `routines`, `routine_logs`
  - `water_logs`
- [x] Worker periódico e sob demanda no `WorkManager` (`SupabaseSyncWorker`, a cada 30 min com `NetworkType.CONNECTED` e reagendado no boot).

## Tarefa 4 (Concluída — Qualidade & CI/CD)
- [x] Workflow GitHub Actions criado em `.github/workflows/android-ci.yml` executando `./gradlew testDebugUnitTest assembleDebug` em `push` e `pull_request` para `main`, com upload do relatório de testes e APK debug.

## Fase 5 (Concluída — Evolução de Produto, Tombstones e Widget)
- [x] **Exclusão Sincronizada (Room v2 `MIGRATION_1_2` + `pending_deletions`)**: exclusões de `water_logs`, `medication_logs` desmarcados e `workout_set_logs` desfeitos são enfileiradas para `DELETE` no Supabase antes do `pull`, evitando ressurreição de dados.
- [x] **Ciclo Personal ↔ Aluno completo**: seletor de arquivos `.txt`/`.json` (`OpenDocument`) na importação, folha **Compartilhar Ficha** (texto formatado para WhatsApp, cópia de JSON canônico e publicação de código curto `PT-XXXX` em `shared_workout_templates` no Supabase) e ação **Desfazer última série**.
- [x] **Catálogo explorável (24 exercícios PT-BR) + PR / 1RM (Epley)**: busca por nome/músculo, filtro por categoria, criação de exercícios personalizados e histórico de PR/1RM/últimas séries por exercício.
- [x] **Sequências reais (Streaks) & Resumo semanal de água**: cálculo de dias consecutivos nos hábitos e na meta de hidratação + barras dos últimos 7 dias na tela de Água.
- [x] **Arquivamento de remédios/hábitos** sincronizado via `is_active = false`.
- [x] **Widget nativo de tela inicial (`HydrationWidgetProvider`)**: exibe `Água Hoje` e registra `+250 ml` em 1 toque.
- [x] **Testes unitários (`FitnessCalculatorsTest`)** cobrindo streaks, 1RM Epley, round-trip WhatsApp export → parse e unicidade dos 24 exercícios.

## Próximas Evoluções Sugeridas (Backlog)
- Configurar Redirect URL `rotinafitness://auth/callback` no painel Authentication > URL Configuration do Supabase para habilitar o retorno direto de Magic Links em dispositivos reais.
- Re-executar `supabase/seed.sql` no projeto Supabase (`hqysrfrzughzxrnpvfms`) via MCP/SQL Editor para sincronizar os 8 novos exercícios (passando de 16 para 24 na nuvem).
- Adicionar testes instrumentados (`androidTest`) para fluxos Compose e migrações Room (`MIGRATION_1_2`).
- Adicionar mídias/ilustrações licenciadas (CC0/próprias) para os exercícios no Supabase Storage.
