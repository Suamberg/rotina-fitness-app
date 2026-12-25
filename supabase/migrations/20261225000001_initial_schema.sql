-- RotinaFitness: Schema Inicial (PostgreSQL + pg_trgm + RLS)
-- Aplicável diretamente via Supabase MCP (apply_migration) ou Supabase CLI

create extension if not exists pgcrypto;
create extension if not exists pg_trgm;

-- Trigger reutilizável para manter updated_at sincronizado (delta sync offline-first)
create or replace function public.set_updated_at()
returns trigger
language plpgsql
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- =============================================================================
-- 1. PERFIL E METAS DO USUÁRIO
-- =============================================================================
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null default '',
  body_weight_kg numeric(5,2),
  daily_water_goal_ml integer not null default 2500 check (daily_water_goal_ml between 500 and 10000),
  wake_time time not null default '07:00',
  sleep_time time not null default '22:30',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_profiles_updated_at on public.profiles;
create trigger trg_profiles_updated_at
  before update on public.profiles
  for each row execute function public.set_updated_at();

alter table public.profiles enable row level security;

create policy "profiles_select_own" on public.profiles
  for select using (auth.uid() = id);
create policy "profiles_insert_own" on public.profiles
  for insert with check (auth.uid() = id);
create policy "profiles_update_own" on public.profiles
  for update using (auth.uid() = id) with check (auth.uid() = id);

-- =============================================================================
-- 2. GUIA / CATÁLOGO DE EXERCÍCIOS (PT-BR)
-- =============================================================================
create table if not exists public.exercises (
  id uuid primary key default gen_random_uuid(),
  slug text not null unique,
  name_pt text not null,
  aliases_pt text[] not null default '{}',
  category text not null default 'strength',
  equipment text not null default 'Peso corporal',
  primary_muscles text[] not null default '{}',
  secondary_muscles text[] not null default '{}',
  instructions_pt jsonb not null default '[]'::jsonb,
  common_mistakes_pt jsonb not null default '[]'::jsonb,
  media_url text,
  created_by uuid references auth.users(id) on delete set null,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_exercises_name_pt_trgm
  on public.exercises using gin (lower(name_pt) gin_trgm_ops);

drop trigger if exists trg_exercises_updated_at on public.exercises;
create trigger trg_exercises_updated_at
  before update on public.exercises
  for each row execute function public.set_updated_at();

alter table public.exercises enable row level security;

create policy "exercises_select_public_or_own" on public.exercises
  for select using (created_by is null or auth.uid() = created_by);
create policy "exercises_insert_own" on public.exercises
  for insert with check (auth.uid() = created_by);
create policy "exercises_update_own" on public.exercises
  for update using (auth.uid() = created_by) with check (auth.uid() = created_by);
create policy "exercises_delete_own" on public.exercises
  for delete using (auth.uid() = created_by);

-- Função de fuzzy matching em PT-BR (nome + aliases_pt)
create or replace function public.match_exercise_pt(search_term text)
returns table (
  id uuid,
  slug text,
  name_pt text,
  equipment text,
  primary_muscles text[],
  score real
)
language sql
stable
security invoker
set search_path = public
as $$
  select
    e.id,
    e.slug,
    e.name_pt,
    e.equipment,
    e.primary_muscles,
    greatest(
      similarity(lower(e.name_pt), lower(trim(search_term))),
      coalesce(
        (
          select max(similarity(lower(alias), lower(trim(search_term))))
          from unnest(e.aliases_pt) as alias
        ),
        0::real
      ),
      case
        when lower(e.name_pt) like '%' || lower(trim(search_term)) || '%' then 0.85::real
        when exists (
          select 1 from unnest(e.aliases_pt) as alias
          where lower(alias) = lower(trim(search_term))
        ) then 0.98::real
        else 0::real
      end
    )::real as score
  from public.exercises e
  where e.created_by is null or e.created_by = auth.uid()
  order by score desc
  limit 5;
$$;

-- =============================================================================
-- 3. TEMPLATES COMPARTILHÁVEIS (CÓDIGO CURTO DO PERSONAL, EX: TR-2026)
-- =============================================================================
create table if not exists public.shared_workout_templates (
  id uuid primary key default gen_random_uuid(),
  share_code text not null unique,
  title text not null,
  trainer_name text not null default 'Personal Trainer',
  payload jsonb not null,
  created_by uuid references auth.users(id) on delete set null,
  expires_at timestamptz,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

drop trigger if exists trg_shared_templates_updated_at on public.shared_workout_templates;
create trigger trg_shared_templates_updated_at
  before update on public.shared_workout_templates
  for each row execute function public.set_updated_at();

alter table public.shared_workout_templates enable row level security;

create policy "shared_templates_select_valid" on public.shared_workout_templates
  for select using (expires_at is null or expires_at > now());
create policy "shared_templates_insert_auth" on public.shared_workout_templates
  for insert with check (auth.uid() = created_by);
create policy "shared_templates_update_own" on public.shared_workout_templates
  for update using (auth.uid() = created_by) with check (auth.uid() = created_by);
create policy "shared_templates_delete_own" on public.shared_workout_templates
  for delete using (auth.uid() = created_by);

-- =============================================================================
-- 4. FICHAS DE TREINO DO ALUNO E SESSÕES
-- =============================================================================
create table if not exists public.workout_plans (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  trainer_name text not null default 'Personal Trainer',
  source_type text not null default 'whatsapp' check (source_type in ('manual', 'whatsapp', 'share_code', 'json')),
  source_code text,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_workout_plans_user on public.workout_plans(user_id);

drop trigger if exists trg_workout_plans_updated_at on public.workout_plans;
create trigger trg_workout_plans_updated_at
  before update on public.workout_plans
  for each row execute function public.set_updated_at();

alter table public.workout_plans enable row level security;

create policy "workout_plans_all_own" on public.workout_plans
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create table if not exists public.workout_days (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  plan_id uuid not null references public.workout_plans(id) on delete cascade,
  label text not null,
  name text not null,
  weekdays integer[] not null default '{}',
  sort_order integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_workout_days_plan on public.workout_days(plan_id);

drop trigger if exists trg_workout_days_updated_at on public.workout_days;
create trigger trg_workout_days_updated_at
  before update on public.workout_days
  for each row execute function public.set_updated_at();

alter table public.workout_days enable row level security;

create policy "workout_days_all_own" on public.workout_days
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create table if not exists public.workout_day_exercises (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  day_id uuid not null references public.workout_days(id) on delete cascade,
  exercise_id uuid references public.exercises(id) on delete set null,
  exercise_slug text,
  raw_name text not null,
  sets integer not null default 3 check (sets between 1 and 20),
  reps text not null default '10-12',
  rest_seconds integer not null default 60 check (rest_seconds between 0 and 600),
  trainer_notes text not null default '',
  sort_order integer not null default 0,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_workout_day_exercises_day on public.workout_day_exercises(day_id);

drop trigger if exists trg_workout_day_exercises_updated_at on public.workout_day_exercises;
create trigger trg_workout_day_exercises_updated_at
  before update on public.workout_day_exercises
  for each row execute function public.set_updated_at();

alter table public.workout_day_exercises enable row level security;

create policy "workout_day_exercises_all_own" on public.workout_day_exercises
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create table if not exists public.workout_sessions (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  day_id uuid references public.workout_days(id) on delete set null,
  started_at timestamptz not null default now(),
  finished_at timestamptz,
  notes text not null default '',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_workout_sessions_user on public.workout_sessions(user_id, started_at desc);

drop trigger if exists trg_workout_sessions_updated_at on public.workout_sessions;
create trigger trg_workout_sessions_updated_at
  before update on public.workout_sessions
  for each row execute function public.set_updated_at();

alter table public.workout_sessions enable row level security;

create policy "workout_sessions_all_own" on public.workout_sessions
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create table if not exists public.workout_set_logs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  session_id uuid references public.workout_sessions(id) on delete cascade,
  workout_exercise_id uuid references public.workout_day_exercises(id) on delete set null,
  set_number integer not null check (set_number >= 1),
  reps_completed integer not null check (reps_completed >= 0),
  weight_kg numeric(6,2) not null default 0 check (weight_kg >= 0),
  completed_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_workout_set_logs_exercise on public.workout_set_logs(user_id, workout_exercise_id, completed_at desc);

drop trigger if exists trg_workout_set_logs_updated_at on public.workout_set_logs;
create trigger trg_workout_set_logs_updated_at
  before update on public.workout_set_logs
  for each row execute function public.set_updated_at();

alter table public.workout_set_logs enable row level security;

create policy "workout_set_logs_all_own" on public.workout_set_logs
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- =============================================================================
-- 5. REMÉDIOS DE USO DIÁRIO E CONTROLE DE ESTOQUE
-- =============================================================================
create table if not exists public.medications (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  dosage text not null,
  instructions text not null default '',
  stock_count integer not null default 30 check (stock_count >= 0),
  low_stock_threshold integer not null default 5 check (low_stock_threshold >= 0),
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_medications_user on public.medications(user_id);

drop trigger if exists trg_medications_updated_at on public.medications;
create trigger trg_medications_updated_at
  before update on public.medications
  for each row execute function public.set_updated_at();

alter table public.medications enable row level security;

create policy "medications_all_own" on public.medications
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create table if not exists public.medication_schedules (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  medication_id uuid not null references public.medications(id) on delete cascade,
  time_of_day time not null,
  weekdays integer[] not null default '{1,2,3,4,5,6,7}',
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_med_schedules_med on public.medication_schedules(medication_id);

drop trigger if exists trg_medication_schedules_updated_at on public.medication_schedules;
create trigger trg_medication_schedules_updated_at
  before update on public.medication_schedules
  for each row execute function public.set_updated_at();

alter table public.medication_schedules enable row level security;

create policy "medication_schedules_all_own" on public.medication_schedules
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create table if not exists public.medication_logs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  medication_id uuid not null references public.medications(id) on delete cascade,
  status text not null default 'taken' check (status in ('taken', 'skipped', 'snoozed')),
  date_key text not null,
  taken_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_medication_logs_user_date on public.medication_logs(user_id, date_key);

drop trigger if exists trg_medication_logs_updated_at on public.medication_logs;
create trigger trg_medication_logs_updated_at
  before update on public.medication_logs
  for each row execute function public.set_updated_at();

alter table public.medication_logs enable row level security;

create policy "medication_logs_all_own" on public.medication_logs
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- =============================================================================
-- 6. CONSUMO DE ÁGUA (HIDRATAÇÃO)
-- =============================================================================
create table if not exists public.water_logs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  amount_ml integer not null check (amount_ml between 20 and 5000),
  beverage_type text not null default 'Água',
  date_key text not null,
  logged_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_water_logs_user_date on public.water_logs(user_id, date_key);

drop trigger if exists trg_water_logs_updated_at on public.water_logs;
create trigger trg_water_logs_updated_at
  before update on public.water_logs
  for each row execute function public.set_updated_at();

alter table public.water_logs enable row level security;

create policy "water_logs_all_own" on public.water_logs
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

-- =============================================================================
-- 7. ROTINA E HÁBITOS DIÁRIOS
-- =============================================================================
create table if not exists public.routines (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  title text not null,
  description text not null default '',
  frequency_days integer[] not null default '{1,2,3,4,5,6,7}',
  reminder_time time,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists idx_routines_user on public.routines(user_id);

drop trigger if exists trg_routines_updated_at on public.routines;
create trigger trg_routines_updated_at
  before update on public.routines
  for each row execute function public.set_updated_at();

alter table public.routines enable row level security;

create policy "routines_all_own" on public.routines
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);

create table if not exists public.routine_logs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  routine_id uuid not null references public.routines(id) on delete cascade,
  date_key text not null,
  completed boolean not null default true,
  completed_at timestamptz not null default now(),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (routine_id, date_key)
);

create index if not exists idx_routine_logs_user_date on public.routine_logs(user_id, date_key);

drop trigger if exists trg_routine_logs_updated_at on public.routine_logs;
create trigger trg_routine_logs_updated_at
  before update on public.routine_logs
  for each row execute function public.set_updated_at();

alter table public.routine_logs enable row level security;

create policy "routine_logs_all_own" on public.routine_logs
  for all using (auth.uid() = user_id) with check (auth.uid() = user_id);
