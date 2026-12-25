-- RotinaFitness: Colunas de sync offline-first + Hardening de RLS e índices
-- Resolve avisos de segurança/performance do Supabase Advisors e alinha schema com Room

-- 1. Colunas adicionais para sincronização bidirecional completa com o app Android
alter table public.medications
  add column if not exists schedule_time text not null default '08:00';

alter table public.workout_set_logs
  add column if not exists date_key text not null default to_char(now() at time zone 'UTC', 'YYYY-MM-DD');

-- 2. Fixar search_path na função de trigger (resolve function_search_path_mutable)
create or replace function public.set_updated_at()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
  new.updated_at = now();
  return new;
end;
$$;

-- 3. Otimizar políticas RLS usando (select auth.uid()) para evitar reavaliação por linha
-- profiles
drop policy if exists "profiles_select_own" on public.profiles;
drop policy if exists "profiles_insert_own" on public.profiles;
drop policy if exists "profiles_update_own" on public.profiles;

create policy "profiles_select_own" on public.profiles
  for select to authenticated using ((select auth.uid()) = id);
create policy "profiles_insert_own" on public.profiles
  for insert to authenticated with check ((select auth.uid()) = id);
create policy "profiles_update_own" on public.profiles
  for update to authenticated using ((select auth.uid()) = id) with check ((select auth.uid()) = id);

-- exercises
drop policy if exists "exercises_select_public_or_own" on public.exercises;
drop policy if exists "exercises_insert_own" on public.exercises;
drop policy if exists "exercises_update_own" on public.exercises;
drop policy if exists "exercises_delete_own" on public.exercises;

create policy "exercises_select_public_or_own" on public.exercises
  for select using (created_by is null or (select auth.uid()) = created_by);
create policy "exercises_insert_own" on public.exercises
  for insert to authenticated with check ((select auth.uid()) = created_by);
create policy "exercises_update_own" on public.exercises
  for update to authenticated using ((select auth.uid()) = created_by) with check ((select auth.uid()) = created_by);
create policy "exercises_delete_own" on public.exercises
  for delete to authenticated using ((select auth.uid()) = created_by);

-- shared_workout_templates
drop policy if exists "shared_templates_select_valid" on public.shared_workout_templates;
drop policy if exists "shared_templates_insert_auth" on public.shared_workout_templates;
drop policy if exists "shared_templates_update_own" on public.shared_workout_templates;
drop policy if exists "shared_templates_delete_own" on public.shared_workout_templates;

create policy "shared_templates_select_valid" on public.shared_workout_templates
  for select using (expires_at is null or expires_at > now());
create policy "shared_templates_insert_auth" on public.shared_workout_templates
  for insert to authenticated with check ((select auth.uid()) = created_by);
create policy "shared_templates_update_own" on public.shared_workout_templates
  for update to authenticated using ((select auth.uid()) = created_by) with check ((select auth.uid()) = created_by);
create policy "shared_templates_delete_own" on public.shared_workout_templates
  for delete to authenticated using ((select auth.uid()) = created_by);

-- workout_plans
drop policy if exists "workout_plans_all_own" on public.workout_plans;
create policy "workout_plans_all_own" on public.workout_plans
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- workout_days
drop policy if exists "workout_days_all_own" on public.workout_days;
create policy "workout_days_all_own" on public.workout_days
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- workout_day_exercises
drop policy if exists "workout_day_exercises_all_own" on public.workout_day_exercises;
create policy "workout_day_exercises_all_own" on public.workout_day_exercises
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- workout_sessions
drop policy if exists "workout_sessions_all_own" on public.workout_sessions;
create policy "workout_sessions_all_own" on public.workout_sessions
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- workout_set_logs
drop policy if exists "workout_set_logs_all_own" on public.workout_set_logs;
create policy "workout_set_logs_all_own" on public.workout_set_logs
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- medications
drop policy if exists "medications_all_own" on public.medications;
create policy "medications_all_own" on public.medications
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- medication_schedules
drop policy if exists "medication_schedules_all_own" on public.medication_schedules;
create policy "medication_schedules_all_own" on public.medication_schedules
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- medication_logs
drop policy if exists "medication_logs_all_own" on public.medication_logs;
create policy "medication_logs_all_own" on public.medication_logs
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- water_logs
drop policy if exists "water_logs_all_own" on public.water_logs;
create policy "water_logs_all_own" on public.water_logs
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- routines
drop policy if exists "routines_all_own" on public.routines;
create policy "routines_all_own" on public.routines
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- routine_logs
drop policy if exists "routine_logs_all_own" on public.routine_logs;
create policy "routine_logs_all_own" on public.routine_logs
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

-- 4. Índices de chaves estrangeiras e delta sync por updated_at
create index if not exists idx_exercises_created_by on public.exercises(created_by);
create index if not exists idx_shared_templates_created_by on public.shared_workout_templates(created_by);
create index if not exists idx_workout_plans_user_updated on public.workout_plans(user_id, updated_at desc);
create index if not exists idx_workout_days_user_updated on public.workout_days(user_id, updated_at desc);
create index if not exists idx_workout_day_exercises_user_updated on public.workout_day_exercises(user_id, updated_at desc);
create index if not exists idx_workout_day_exercises_exercise on public.workout_day_exercises(exercise_id);
create index if not exists idx_workout_sessions_day on public.workout_sessions(day_id);
create index if not exists idx_workout_set_logs_session on public.workout_set_logs(session_id);
create index if not exists idx_workout_set_logs_workout_exercise on public.workout_set_logs(workout_exercise_id);
create index if not exists idx_workout_set_logs_user_updated on public.workout_set_logs(user_id, updated_at desc);
create index if not exists idx_medications_user_updated on public.medications(user_id, updated_at desc);
create index if not exists idx_medication_schedules_user on public.medication_schedules(user_id);
create index if not exists idx_medication_logs_medication on public.medication_logs(medication_id);
create index if not exists idx_medication_logs_user_updated on public.medication_logs(user_id, updated_at desc);
create index if not exists idx_water_logs_user_updated on public.water_logs(user_id, updated_at desc);
create index if not exists idx_routines_user_updated on public.routines(user_id, updated_at desc);
create index if not exists idx_routine_logs_user_updated on public.routine_logs(user_id, updated_at desc);
