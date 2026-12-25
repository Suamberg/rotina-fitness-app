# RotinaFitness — Regras do Workspace (Antigravity IDE)

Este projeto é um aplicativo Android nativo (**Kotlin + Jetpack Compose + Material 3**) focado em acompanhamento unificado de **rotina diária, treino com guia de exercícios baseado na ficha do personal trainer, consumo de água e medicamentos de uso diário**, integrado ao **Supabase** (PostgreSQL + RLS + Edge Functions) com arquitetura **Offline-First**.

## Princípios de Arquitetura

1. **Offline-First / Single Source of Truth**:
   - Toda leitura de UI vem de `Flow` exposto pelo **Room** (`data/local/AppDao.kt`).
   - Toda escrita grava primeiro no Room com `pendingSync = true` e `updatedAt = System.currentTimeMillis()`.
   - O `SupabaseRestClient` sincroniza em segundo plano quando `SUPABASE_URL` e `SUPABASE_ANON_KEY` estiverem configurados em `local.properties`.
   - Se o Supabase ainda não estiver configurado, o app opera 100% offline sem lançar exceções, usando o catálogo local (`ExerciseCatalogSeed`).

2. **Separação de Camadas**:
   - `domain/model/`: Modelos de domínio e DTOs `@Serializable` (sem dependências de UI/Android sempre que possível).
   - `domain/importer/`: `WhatsAppWorkoutParser` e `ExerciseFuzzyMatcher` em Kotlin puro para facilitar testes unitários na JVM.
   - `data/local/`: Entidades Room, DAOs, `AppDatabase` e `UserPreferencesStore` (DataStore).
   - `data/remote/`: `SupabaseRestClient` baseado em Ktor + OkHttp + `kotlinx.serialization`.
   - `data/repository/`: `FitnessRepository` unificando persistência local, seed idempotente e sync remoto.
   - `notifications/`: `AlarmManager` exato (medicamentos, com verificação segura de `canScheduleExactAlarms()` para Android 12+) e `WorkManager` (lembretes de água dentro da janela acordada).
   - `ui/`: Jetpack Compose Material 3 (`TodayScreen`, `WorkoutScreen`, `MedicationScreen`, `HydrationScreen`, `RoutineScreen`).

3. **Regras de Banco (Supabase)**:
   - Todas as tabelas de usuário em `public` devem ter **Row Level Security (RLS)** habilitado com política `auth.uid() = user_id` (ou `auth.uid() = id` em `profiles`).
   - Catálogo `public.exercises`: leitura pública para registros globais (`created_by is null`); escrita apenas pelo dono (`auth.uid() = created_by`).
   - Toda nova tabela sincronizável deve possuir `updated_at timestamptz default now()` com trigger `public.set_updated_at()`.
   - Nunca commitar chaves reais, service_role keys ou `local.properties`.

4. **Comandos de Build e Verificação**:
   - Testes unitários: `./gradlew testDebugUnitTest`
   - Build APK Debug: `./gradlew assembleDebug`
   - Ambos juntos: `./gradlew testDebugUnitTest assembleDebug`

5. **Automação Supabase via MCP**:
   - Use a skill `.agents/skills/supabase-mcp-setup/SKILL.md` sempre que o usuário pedir para conectar, provisionar, migrar ou popular o banco no Supabase.

6. **Continuidade de Sessão (`TASKS.md`)**:
   - Ao iniciar qualquer nova sessão neste repositório, leia imediatamente `TASKS.md` e `.agents/skills/supabase-mcp-setup/SKILL.md` para retomar a próxima tarefa pendente na ordem definida.

