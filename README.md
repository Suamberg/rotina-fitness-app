# RotinaFitness (Android + Supabase + Antigravity IDE)

Aplicativo Android nativo em **Kotlin + Jetpack Compose (Material 3)** com arquitetura **Offline-First** (Room + DataStore + `AlarmManager` + `WorkManager`) e backend preparado para **Supabase** (PostgreSQL + `pg_trgm` + RLS + Edge Functions).

## O que está pronto neste projeto

1. **Tela Hoje**: Progresso de água (`+250 ml` / `+500 ml`), login/sync com Supabase, treino do dia, remédios com confirmação de dose (baixa automática de estoque e alerta de estoque baixo) e checklist da rotina com **sequências de dias consecutivos**.
2. **Treino, Catálogo & Guia de Exercícios**:
   - Divisões (`Treino A`, `B`, `C`), registro e **desfazer última série**, **PR de carga + 1RM estimado (Epley)** e **cronômetro de descanso ao vivo** (`-15s`, `+15s`, `Pular`) com **vibração dupla + notificação de alta prioridade** ao zerar.
   - **Catálogo explorável com 24 exercícios em PT-BR** (busca por nome/músculo, filtro por categoria e cadastro de exercícios personalizados).
   - **3 canais simples para importar fichas** (botão **Importar**, seletor de arquivo **`.txt` / `.json`** via `OpenDocument` ou compartilhamento direto de texto/arquivos do WhatsApp via `EXTRA_TEXT` e `EXTRA_STREAM`):
     1. **WhatsApp / Texto**: cole a mensagem do personal (ou use *Compartilhar → RotinaFitness* direto do WhatsApp). O parser reconhece divisões, séries, repetições, descanso e observações, e vincula cada exercício ao guia em português.
     2. **Código do Personal**: digite códigos como `TR-2026` / `INIC-01` ou códigos `PT-XXXX` publicados no Supabase (ou abra `rotinafitness://import/TR-2026`).
     3. **JSON canônico**: importação 100% offline.
   - **Compartilhar Ficha**: envie texto formatado de volta para o WhatsApp, copie o JSON canônico ou publique um código curto `PT-XXXX` no Supabase.
3. **Remédios de Uso Diário**: alarmes exatos via `AlarmManager.setExactAndAllowWhileIdle` (com verificação de `canScheduleExactAlarms()` + atalho para configurações no Android 12+), cancelamento automático ao arquivar, botão **Testar Alarme (5s)**, re-agendamento após reiniciar ou atualizar o app (`BOOT_COMPLETED` / `MY_PACKAGE_REPLACED`), controle de estoque e arquivamento.
4. **Consumo de Água**: meta ajustável, botões rápidos (`200 ml`, `300 ml`, `500 ml`), **sequência de metas batidas**, **resumo dos últimos 7 dias**, histórico diário com exclusão sincronizada, lembretes automáticos via `WorkManager` e **Widget nativo de tela inicial (`+250 ml` em 1 toque)**.
5. **Rotina & Hábitos**: checklist diário, cálculo de **streaks**, arquivamento e cadastro de novos hábitos.
6. **Backend Supabase (`supabase/`) & Sincronização**:
   - `supabase/migrations/20261225000001_initial_schema.sql` e `supabase/migrations/20261225000002_sync_columns_and_rls_optimization.sql` — schema completo, `pg_trgm`, `match_exercise_pt`, triggers `updated_at`, índices de sync e RLS otimizado.
   - `supabase/seed.sql` — 24 exercícios completos em PT-BR + fichas modelo `TR-2026` e `INIC-01`.
   - `supabase/functions/parse-workout/index.ts` — Edge Function para parsing remoto de treinos e resolução de código curto.
   - **Room v2 + Tombstones (`pending_deletions`)** + **Supabase Auth** (login/cadastro/Magic Link com armazenamento `AndroidKeyStore`) + **configuração dinâmica da chave Supabase direto no app** + `SupabaseSyncWorker` bidirecional (`WorkManager`).

## Como instalar direto no celular (Release `v1.2.0`)

1. Baixe o arquivo `RotinaFitness-v1.2.0.apk` na página de [Releases do GitHub](https://github.com/Suamberg/rotina-fitness-app/releases/tag/v1.2.0).
2. Abra o arquivo baixado no Android e autorize a instalação a partir da fonte selecionada (navegador/arquivos). Se o Android avisar conflito de assinatura com uma versão anterior (`v1.1.0`), desinstale a anterior antes de instalar a `v1.2.0`.
3. Conceda permissão de **Notificações** (Android 13+) e, na aba **Remédios**, ative **Alarmes Exatos** (Android 12+) e toque em **Testar Alarme (5s)** para validar com a tela bloqueada.
4. Opcional: toque no ícone de conta na tela **Hoje** e cole a `Publishable / Anon Key` do Supabase (`https://hqysrfrzughzxrnpvfms.supabase.co`) para ativar login, sincronização em nuvem e códigos `PT-XXXX` sem precisar recompilar o APK.
5. Todas as abas agora possuem botões de **Editar**, **Excluir** (com confirmação) e **Excluir todos / Limpar** (inclusive reset geral no menu `⋮` da tela **Hoje** e restauração dos 24 exercícios padrão no Catálogo).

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

> **Nota:** mesmo sem `SUPABASE_ANON_KEY` preenchida em `local.properties`, o app compila e funciona 100% offline com os 24 exercícios e os códigos de teste `TR-2026` e `INIC-01`, e permite inserir a chave pública diretamente na tela de conta no celular.
