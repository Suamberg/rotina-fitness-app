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

## Fase 6 (Concluída — Hardening para Celular Físico & Release `v1.1.0`)
- [x] **Manifesto & Receivers para Android 12–15**: `HydrationWidgetProvider` e `BootCompletedReceiver` exportados (`android:exported="true"`); reagendamento automático de alarmes e sync também em `MY_PACKAGE_REPLACED` ao atualizar o APK.
- [x] **Compartilhamento de arquivos `.txt`/`.json` via WhatsApp**: `MainActivity` lê `Intent.EXTRA_STREAM` (até 256 KB UTF-8) quando `EXTRA_TEXT` estiver vazio.
- [x] **Alarmes Exatos & Teste Rápido**: verificação de `canScheduleExactAlarms()` com aviso/atalho para configurações do Android 12+, cancelamento real do alarme ao arquivar remédio, reagendamento condicionado a `isActive`, `PendingIntent` abrindo o app e botão **Testar Alarme (5s)** em `MedicationScreen`.
- [x] **Vibração & Notificação no Fim do Descanso (`RestTimerNotifier`)**: alerta duplo de vibração + notificação de alta prioridade no canal `REST_TIMER` quando o cronômetro zera.
- [x] **Configuração Dinâmica do Supabase no Celular**: fallback público de `SUPABASE_URL` (`https://hqysrfrzughzxrnpvfms.supabase.co`), `SupabaseRuntimeConfig` cifrado via AES-256-GCM no `AndroidKeyStore`, e formulário em `AuthDialog` para inserir a `Publishable / Anon Key` sem recompilar o APK.
- [x] **Qualidade & Zero Warnings**: `Icons.AutoMirrored.Filled.Logout` no `AuthDialog`, novos testes unitários em `RuntimeConfigAndMigrationTest` e bump para `v1.1.0` (`versionCode = 2`).
- [x] **Distribuição Direta no Celular**: GitHub Release `v1.1.0` com `RotinaFitness-v1.1.0.apk` pronto para download direto e instalação.

## Fase 7 (Concluída — Edição, Exclusão Individual e "Excluir Todos" `v1.2.0`)
- [x] **Seed Inicial Idempotente (`initialSeedCompleted`)**: garante que fichas, remédios, hábitos e exercícios excluídos pelo usuário nunca sejam recriados ao reabrir o app.
- [x] **CRUD Completo + Exclusão em Lote com Tombstones**: editar, excluir individualmente e excluir todos (com confirmação destrutiva) para Fichas de Treino (incluindo criação manual), Divisões (`Treino A/B/C`), Exercícios da divisão, Séries de hoje, Catálogo (com botão **Restaurar padrão (24)**), Remédios (cancelando alarmes), Hábitos (com dias da semana `Seg..Dom`), Registros de Água (`Limpar hoje` / `Limpar tudo` + volume/bebida personalizados + meta/janela configuráveis) e reset geral na tela **Hoje**.
- [x] **Sincronização Segura nas 9 Tabelas**: filtro de `pending_deletions` + checagem de FK pai no `PULL` (`workout_days` e `workout_day_exercises`).
- [x] **Release `v1.2.0` (`versionCode = 3`)**: diálogos reutilizáveis em `CrudDialogs.kt`, novos testes em `CrudAndTombstoneTest.kt` e publicação automática no GitHub Releases.

## Fase 8 (Concluída — Atualizador Interno OTA & Assinatura Permanente `v1.3.0`)
- [x] **Assinatura Permanente no CI (`consistentRelease`)**: keystore PKCS12 armazenada nos segredos criptografados do repositório (`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`) e aplicada tanto em `release` quanto em `debug` no GitHub Actions.
- [x] **Motor de Atualização OTA (`AppUpdateManager.kt`)**: consulta `releases/latest` no GitHub, compara versões semver (`VersionComparator`), baixa o APK com streaming e barra de progresso em tempo real, valida assinatura mágica ZIP/APK e hash `SHA-256` e abre o instalador nativo via `FileProvider`.
- [x] **UI no App (`UpdateAppDialog` + Banner na `TodayScreen`)**: checagem silenciosa ao abrir o app, card de destaque quando houver nova versão, menu **`⋮` → Atualizar aplicativo**, permissão `REQUEST_INSTALL_PACKAGES` guiada com retomada automática no `ON_RESUME` e botão **Reinstalar APK atual**.
- [x] **Testes & Build `v1.3.0` (`versionCode = 4`)**: `AppUpdaterTest.kt` + build `assembleRelease` e `assembleDebug` assinados.

## Fase 9 (Concluída — Revisão Completa UI/UX Pro Max `v1.4.0`)
- [x] **Design System 3 Camadas (`Theme.kt` + `ProMaxComponents.kt`)**: tokens semânticos estendidos (`water`, `success`, `streak`), escalas completas de tipografia (numerais tabulares) e formas, edge-to-edge com ícones de barra de status/navegação sincronizados e seletor de tema persistido (`Automático / Claro / Escuro`).
- [x] **Navegação & Micro-interações (`MainActivity.kt`)**: ícones `Filled`/`Outlined`, `BadgedBox` (doses pendentes e aviso de atualização), `Crossfade` entre abas e `GlobalRestTimerBar` persistente acima da barra inferior quando o cronômetro está rodando em outra aba.
- [x] **Telas Renovadas**: Command Center na `TodayScreen` (anel de progresso diário, saudação, sync pill, listas ordenadas), ergonomia de uma mão na `WorkoutScreen` (steppers `-2,5/+2,5 kg` e `-1/+1 rep`, bolinhas de séries, menus `⋮`, catálogo `LazyColumn`, guia numerado), medidor circular + gráfico vertical 7 dias na `HydrationScreen`, adesão/FAB estendido/empty states em `MedicationScreen` e `RoutineScreen`.
- [x] **Formulários, Auth e Widget**: presets rápidos de horário/descanso em `CrudDialogs.kt`, alternância de visibilidade de senha/chave em `AuthDialog.kt`, widget de água arredondado com barra de progresso (`widget_hydration.xml`), e testes unitários em `UiFormattingAndMetricsTest.kt`.

## Próximas Evoluções Sugeridas (Backlog)
- Configurar Redirect URL `rotinafitness://auth/callback` no painel Authentication > URL Configuration do Supabase para habilitar o retorno direto de Magic Links em dispositivos reais.
- Re-executar `supabase/seed.sql` no projeto Supabase (`hqysrfrzughzxrnpvfms`) via MCP/SQL Editor para sincronizar os 8 novos exercícios (passando de 16 para 24 na nuvem).
- Adicionar testes instrumentados (`androidTest`) para fluxos Compose e migrações Room (`MIGRATION_1_2`).
- Adicionar mídias/ilustrações licenciadas (CC0/próprias) para os exercícios no Supabase Storage.
