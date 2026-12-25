---
name: supabase-mcp-setup
description: >-
  Provisiona o banco de dados, seed em PT-BR, políticas RLS e a Edge Function parse-workout
  no Supabase usando as ferramentas do MCP do Supabase, e grava SUPABASE_URL e SUPABASE_ANON_KEY
  no arquivo local.properties do projeto Android. Use esta skill quando o usuário pedir para
  configurar, aplicar migrations ou conectar este projeto ao Supabase no Antigravity IDE.
---

# Configuração do Supabase via MCP

Siga estes passos em ordem quando o servidor MCP do Supabase (`https://mcp.supabase.com/mcp`) estiver conectado e autenticado:

## Pré-requisito
1. Confirme se as ferramentas do MCP do Supabase estão disponíveis na sessão (`list_projects`, `apply_migration`, `execute_sql`, `deploy_edge_function`, `get_project_url`, `get_publishable_keys`).
2. Se não estiverem disponíveis, oriente o usuário a abrir `...` > **MCP Servers** no painel lateral do Antigravity IDE (ou copiar `mcp_config.example.json` para `~/.gemini/config/mcp_config.json`), autenticar o servidor `https://mcp.supabase.com/mcp` e reiniciar/abrir uma nova conversa.

## Passos de Provisionamento

1. **Identificar ou criar o projeto Supabase**:
   - Liste projetos existentes com `list_projects` e peça confirmação do `project_id` alvo (ou crie um novo projeto caso o usuário solicite).

2. **Aplicar a migration inicial**:
   - Leia [20261225000001_initial_schema.sql](../../../supabase/migrations/20261225000001_initial_schema.sql).
   - Chame `apply_migration` com:
     - `name`: `initial_schema`
     - `query`: conteúdo completo do arquivo SQL.

3. **Popular o catálogo de exercícios e fichas modelo**:
   - Leia [seed.sql](../../../supabase/seed.sql).
   - Execute com `execute_sql` para popular os 16 exercícios em português (`public.exercises`) e os templates `TR-2026` e `INIC-01` (`public.shared_workout_templates`).

4. **Publicar a Edge Function `parse-workout`**:
   - Leia [index.ts](../../../supabase/functions/parse-workout/index.ts).
   - Chame `deploy_edge_function` com:
     - `name`: `parse-workout`
     - `verify_jwt`: `false` (ou `true` se o app exigir login antes da importação)
     - arquivo `index.ts` com o conteúdo lido.

5. **Configurar credenciais locais do Android**:
   - Obtenha a URL com `get_project_url` e a chave pública (`anon`/`publishable`) com `get_publishable_keys`.
   - **Nunca** grave `service_role` key no app Android.
   - Atualize (ou crie) `local.properties` na raiz do projeto preservando `sdk.dir`:
     ```properties
     sdk.dir=/opt/android-sdk
     SUPABASE_URL=<url-do-projeto>
     SUPABASE_ANON_KEY=<chave-anon-publica>
     ```

6. **Validar**:
   - Rode via `execute_sql`: `select count(*) from public.exercises;` (esperado: `16`) e `select share_code from public.shared_workout_templates order by share_code;` (esperado: `INIC-01`, `TR-2026`).
   - Rode no terminal: `./gradlew testDebugUnitTest assembleDebug` e confirme `BUILD SUCCESSFUL`.
