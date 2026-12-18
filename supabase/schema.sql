-- IronSync (openGym-styled Manual PR & Body Weight Tracker) Supabase Postgres Schema
-- Run this script in the Supabase SQL Editor.

-- 1. Profiles (capped at 30 users max)
create table if not exists public.profiles (
  id uuid primary key references auth.users(id) on delete cascade,
  display_name text not null,
  avatar_color bigint not null default 4288931381, -- 0xFFA3E635
  preferred_unit text not null default 'KG' check (preferred_unit in ('KG', 'LB')),
  goal_weight_kg real,
  key_lifts_json text not null default '',
  workout_split_json text not null default '',
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

-- Safe column additions if upgrading an existing Supabase database
alter table public.profiles add column if not exists key_lifts_json text not null default '';
alter table public.profiles add column if not exists workout_split_json text not null default '';

-- 2. Custom Exercises (6,554 base exercises live offline in Room assets; only custom exercises sync)
create table if not exists public.custom_exercises (
  id text primary key,
  name text not null,
  body_part text not null default '',
  equipment text not null default '',
  target text not null default '',
  secondary_muscles text not null default '',
  category text not null default 'strength',
  description text not null default '',
  instructions text not null default '',
  created_by uuid not null references public.profiles(id) on delete cascade,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

-- 3. Manual PR Entries (every PR log entered by a user)
create table if not exists public.pr_entries (
  id text primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  exercise_id text not null,
  exercise_name text not null,
  weight_kg real not null default 0,
  reps smallint not null default 1,
  estimated_1rm_kg real not null default 0,
  note text not null default '',
  achieved_at bigint not null,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

create index if not exists idx_pr_entries_user_ex on public.pr_entries (user_id, exercise_id, achieved_at desc);

-- 4. Personal Records (materialized current best per user & exercise for instant Group Leaderboards)
create table if not exists public.personal_records (
  user_id uuid not null references public.profiles(id) on delete cascade,
  exercise_id text not null,
  exercise_name text not null,
  max_weight_kg real not null default 0,
  max_weight_reps smallint not null default 0,
  max_weight_date bigint not null default 0,
  best_1rm_kg real not null default 0,
  best_1rm_weight_kg real not null default 0,
  best_1rm_reps smallint not null default 0,
  best_1rm_date bigint not null default 0,
  max_reps smallint not null default 0,
  max_reps_weight_kg real not null default 0,
  max_reps_date bigint not null default 0,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint,
  primary key (user_id, exercise_id)
);

-- 5. Body Weight Logs (private per user for cross-device backup)
create table if not exists public.body_weights (
  id text primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  weight_kg real not null,
  note text not null default '',
  measured_at bigint not null,
  updated_at bigint not null default (extract(epoch from now()) * 1000)::bigint
);

create index if not exists idx_body_weights_user_date on public.body_weights (user_id, measured_at desc);

-- Auto-create profile on signup (capped at 30 active users max) and add Arpan Suryawanshi as default friend
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = ''
as $$
declare
  v_arpan_id uuid;
  v_existing_users integer := 0;
begin
  perform pg_advisory_xact_lock(hashtext('one_more_rep_user_cap_30'));

  select count(*)::int
  into v_existing_users
  from auth.users u
  where u.deleted_at is null
    and u.id <> new.id;

  if v_existing_users >= 30 then
    raise exception 'USER_LIMIT_REACHED: Maximum limit of 30 users reached'
      using errcode = 'P0001';
  end if;

  insert into public.profiles (id, display_name, email, avatar_color, updated_at)
  values (
    new.id,
    coalesce(
      nullif(new.raw_user_meta_data ->> 'full_name', ''),
      nullif(new.raw_user_meta_data ->> 'name', ''),
      nullif(new.raw_user_meta_data ->> 'display_name', ''),
      nullif(split_part(coalesce(new.email, ''), '@', 1), ''),
      'Lifter'
    ),
    lower(coalesce(new.email, '')),
    4288931381,
    (extract(epoch from now())::bigint * 1000)
  )
  on conflict (id) do update
  set email = case
    when excluded.email <> '' then excluded.email
    else public.profiles.email
  end;

  select p.id
  into v_arpan_id
  from public.profiles p
  where lower(p.email) = 'arpansuryawanshi1104@gmail.com'
  order by p.updated_at asc
  limit 1;

  if v_arpan_id is not null and new.id <> v_arpan_id then
    insert into public.crew_friends (user_id, friend_id, created_at)
    values (new.id, v_arpan_id, (extract(epoch from now())::bigint * 1000))
    on conflict (user_id, friend_id) do nothing;
  end if;

  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();

revoke all on function public.handle_new_user() from public, anon, authenticated;

-- Row Level Security: Shared Crew for PRs, Private for Body Weight
alter table public.profiles enable row level security;
alter table public.custom_exercises enable row level security;
alter table public.pr_entries enable row level security;
alter table public.personal_records enable row level security;
alter table public.body_weights enable row level security;

create policy "Crew can read profiles" on public.profiles
  for select to authenticated using (true);
create policy "Users insert own profile" on public.profiles
  for insert to authenticated with check ((select auth.uid()) = id);
create policy "Users update own profile" on public.profiles
  for update to authenticated using ((select auth.uid()) = id) with check ((select auth.uid()) = id);
create policy "Users delete own profile" on public.profiles
  for delete to authenticated using ((select auth.uid()) = id);

create policy "Crew can read custom exercises" on public.custom_exercises
  for select to authenticated using (true);
create policy "Users insert own custom exercises" on public.custom_exercises
  for insert to authenticated with check ((select auth.uid()) = created_by);
create policy "Users update own custom exercises" on public.custom_exercises
  for update to authenticated using ((select auth.uid()) = created_by) with check ((select auth.uid()) = created_by);
create policy "Users delete own custom exercises" on public.custom_exercises
  for delete to authenticated using ((select auth.uid()) = created_by);

create policy "Crew can read pr entries" on public.pr_entries
  for select to authenticated using (true);
create policy "Users insert own pr entries" on public.pr_entries
  for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "Users update own pr entries" on public.pr_entries
  for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "Users delete own pr entries" on public.pr_entries
  for delete to authenticated using ((select auth.uid()) = user_id);

create policy "Crew can read personal records" on public.personal_records
  for select to authenticated using (true);
create policy "Users insert own personal records" on public.personal_records
  for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "Users update own personal records" on public.personal_records
  for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "Users delete own personal records" on public.personal_records
  for delete to authenticated using ((select auth.uid()) = user_id);

create policy "Users manage own body weights" on public.body_weights
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);

alter publication supabase_realtime add table public.pr_entries;
alter publication supabase_realtime add table public.personal_records;
alter publication supabase_realtime add table public.profiles;
alter publication supabase_realtime add table public.crew_friends;
alter publication supabase_realtime add table public.body_weights;
alter publication supabase_realtime add table public.custom_exercises;
alter publication supabase_realtime add table public.app_releases;

-- 7. App Notifications (Admin-only broadcast table, looks strictly like app notifications)
create table if not exists public.app_notifications (
  id uuid primary key default gen_random_uuid(),
  title text not null check (length(trim(title)) between 1 and 120),
  body text not null check (length(trim(body)) between 1 and 500),
  created_at timestamptz not null default now()
);
create index if not exists idx_app_notifications_created_at on public.app_notifications (created_at desc);
alter table public.app_notifications enable row level security;
create policy "Anyone can read app notifications" on public.app_notifications
  for select to anon, authenticated using (true);
create policy "Admin can send app notifications" on public.app_notifications
  for insert to authenticated
  with check (lower(coalesce((select auth.jwt()) ->> 'email', '')) = 'arpansuryawanshi1104@gmail.com');
create policy "Admin can delete app notifications" on public.app_notifications
  for delete to authenticated
  using (lower(coalesce((select auth.jwt()) ->> 'email', '')) = 'arpansuryawanshi1104@gmail.com');
grant select on table public.app_notifications to anon, authenticated, service_role;
grant insert, delete on table public.app_notifications to authenticated, service_role;
alter publication supabase_realtime add table public.app_notifications;


grant usage on schema public to anon, authenticated, service_role;

grant select, insert, update, delete on table
  public.profiles,
  public.custom_exercises,
  public.pr_entries,
  public.personal_records,
  public.body_weights
to authenticated, service_role;

revoke all on table
  public.profiles,
  public.custom_exercises,
  public.pr_entries,
  public.personal_records,
  public.body_weights
from anon;


-- Crew friends + email search
alter table public.profiles add column if not exists email text not null default '';
alter table public.profiles add column if not exists avatar_photo text not null default '';

create table if not exists public.crew_friends (
  user_id uuid not null references public.profiles(id) on delete cascade,
  friend_id uuid not null references public.profiles(id) on delete cascade,
  created_at bigint not null default (extract(epoch from now())::bigint * 1000),
  primary key (user_id, friend_id),
  constraint crew_friends_no_self check (user_id <> friend_id)
);
alter table public.crew_friends enable row level security;

create policy "Users view own crew friends" on public.crew_friends for select to authenticated using ((select auth.uid()) = user_id);
create policy "Users add own crew friends" on public.crew_friends for insert to authenticated with check ((select auth.uid()) = user_id);
create policy "Users update own crew friends" on public.crew_friends for update to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
create policy "Users remove own crew friends" on public.crew_friends for delete to authenticated using ((select auth.uid()) = user_id);
grant select, insert, update, delete on table public.crew_friends to authenticated, service_role;

-- Body measurements
create table if not exists public.body_measurements (
  id text primary key,
  user_id uuid not null references public.profiles(id) on delete cascade,
  site_id text not null,
  value_cm real not null,
  note text not null default '',
  measured_at bigint not null,
  updated_at bigint not null default (extract(epoch from now())::bigint * 1000)
);
create index if not exists idx_body_measurements_user_site on public.body_measurements (user_id, site_id, measured_at desc);
alter table public.body_measurements enable row level security;
create policy "Users manage own body measurements" on public.body_measurements
  for all to authenticated using ((select auth.uid()) = user_id) with check ((select auth.uid()) = user_id);
grant select, insert, update, delete on table public.body_measurements to authenticated, service_role;
revoke all on table public.body_measurements from anon;

-- App Releases (supports public row id=1 and targeted admin row id=2)
create table if not exists public.app_releases (
  id smallint primary key default 1 check (id in (1, 2)),
  version_code integer not null check (version_code > 0),
  version_name text not null,
  apk_url text not null,
  release_notes text not null default '',
  is_mandatory boolean not null default false,
  target_email text,
  updated_at timestamptz not null default now()
);
alter table public.app_releases enable row level security;
create policy "Targeted or public release read" on public.app_releases
  for select to anon, authenticated
  using (
    target_email is null
    or lower(coalesce((select auth.jwt() ->> 'email'), '')) = lower(target_email)
  );
grant select on table public.app_releases to anon, authenticated;
grant select, insert, update, delete on table public.app_releases to service_role;
revoke insert, update, delete on table public.app_releases from anon, authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('app-releases', 'app-releases', true, 62914560, array['application/vnd.android.package-archive'])
on conflict (id) do nothing;
create policy "Public read app releases" on storage.objects
  for select to anon, authenticated using (bucket_id = 'app-releases');

-- Admin custom app notifications (global broadcast OR individual user target)
create table if not exists public.app_notifications (
  id uuid primary key default gen_random_uuid(),
  title text not null,
  body text not null,
  target_user_id uuid references public.profiles(id) on delete cascade,
  created_at timestamptz not null default now()
);
alter table public.app_notifications enable row level security;

create policy "Users can read global or own app notifications" on public.app_notifications
  for select to anon, authenticated
  using (
    target_user_id is null
    or (select auth.uid()) = target_user_id
    or lower(coalesce((select auth.jwt() ->> 'email'), '')) = 'arpansuryawanshi1104@gmail.com'
  );

create policy "Admin inserts app notifications" on public.app_notifications
  for insert to authenticated
  with check (lower(coalesce((select auth.jwt() ->> 'email'), '')) = 'arpansuryawanshi1104@gmail.com');

create policy "Admin deletes app notifications" on public.app_notifications
  for delete to authenticated
  using (lower(coalesce((select auth.jwt() ->> 'email'), '')) = 'arpansuryawanshi1104@gmail.com');

grant select on table public.app_notifications to anon;
grant select, insert, delete on table public.app_notifications to authenticated, service_role;

create or replace function public.admin_list_app_users()
returns table (
  id uuid,
  display_name text,
  email text,
  avatar_color bigint,
  avatar_photo text
)
language plpgsql
security invoker
set search_path = public
as $$
begin
  if lower(coalesce((select auth.jwt() ->> 'email'), '')) <> 'arpansuryawanshi1104@gmail.com' then
    raise exception 'forbidden' using errcode = '42501';
  end if;

  return query
  select p.id, p.display_name, p.email, p.avatar_color, p.avatar_photo
  from public.profiles p
  order by lower(p.display_name) asc, p.updated_at desc;
end;
$$;

revoke all on function public.admin_list_app_users() from public, anon;
grant execute on function public.admin_list_app_users() to authenticated, service_role;

create or replace function public.admin_database_usage_report()
returns jsonb
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_caller_email text := lower(coalesce((select auth.jwt() ->> 'email'), ''));
  v_db_total bigint := 0;
  v_public_total bigint := 0;
  v_auth_total bigint := 0;
  v_storage_schema bigint := 0;
  v_realtime_schema bigint := 0;
  v_storage_bucket bigint := 0;
  v_storage_files integer := 0;
  v_avatar_bytes bigint := 0;
  v_avatar_count integer := 0;
  v_users_count integer := 0;
  v_refresh_tokens_count integer := 0;
  v_refresh_tokens_recent integer := 0;
  v_oldest_user_at timestamptz;
  v_project_age_days double precision := 1.0;
  v_recent_window_days double precision := 1.0;
  v_recent_cutoff_ms bigint;
  v_pr_recent integer := 0;
  v_bw_recent integer := 0;
  v_bm_recent integer := 0;
  v_custom_recent integer := 0;
  v_notif_recent integer := 0;
  v_pr_total integer := 0;
  v_bw_total integer := 0;
  v_bm_total integer := 0;
  v_custom_total integer := 0;
  v_notif_total integer := 0;
  v_tables jsonb := '[]'::jsonb;
begin
  if v_caller_email <> 'arpansuryawanshi1104@gmail.com' then
    raise exception 'forbidden' using errcode = '42501';
  end if;

  v_db_total := pg_database_size(current_database());

  select coalesce(sum(pg_total_relation_size(c.oid)), 0)
    into v_public_total
    from pg_catalog.pg_class c
    join pg_catalog.pg_namespace n on n.oid = c.relnamespace
   where n.nspname = 'public' and c.relkind in ('r', 'm', 'p');

  select coalesce(sum(pg_total_relation_size(c.oid)), 0)
    into v_auth_total
    from pg_catalog.pg_class c
    join pg_catalog.pg_namespace n on n.oid = c.relnamespace
   where n.nspname = 'auth' and c.relkind in ('r', 'm', 'p');

  select coalesce(sum(pg_total_relation_size(c.oid)), 0)
    into v_storage_schema
    from pg_catalog.pg_class c
    join pg_catalog.pg_namespace n on n.oid = c.relnamespace
   where n.nspname = 'storage' and c.relkind in ('r', 'm', 'p');

  select coalesce(sum(pg_total_relation_size(c.oid)), 0)
    into v_realtime_schema
    from pg_catalog.pg_class c
    join pg_catalog.pg_namespace n on n.oid = c.relnamespace
   where n.nspname = 'realtime' and c.relkind in ('r', 'm', 'p');

  select coalesce(sum((o.metadata->>'size')::bigint), 0), count(*)::int
    into v_storage_bucket, v_storage_files
    from storage.objects o;

  select coalesce(sum(octet_length(p.avatar_photo)), 0),
         count(*) filter (where p.avatar_photo <> '')::int
    into v_avatar_bytes, v_avatar_count
    from public.profiles p;

  select count(*)::int, min(u.created_at)
    into v_users_count, v_oldest_user_at
    from auth.users u;

  select count(*)::int,
         count(*) filter (where rt.created_at >= now() - interval '7 days')::int
    into v_refresh_tokens_count, v_refresh_tokens_recent
    from auth.refresh_tokens rt;

  v_project_age_days := greatest(
    1.0,
    extract(epoch from (now() - coalesce(v_oldest_user_at, now() - interval '1 day'))) / 86400.0
  );
  v_recent_window_days := least(7.0, v_project_age_days);
  v_recent_cutoff_ms := (extract(epoch from (now() - interval '7 days')) * 1000)::bigint;

  select count(*)::int,
         count(*) filter (where e.updated_at >= v_recent_cutoff_ms)::int
    into v_pr_total, v_pr_recent
    from public.pr_entries e;

  select count(*)::int,
         count(*) filter (where bw.updated_at >= v_recent_cutoff_ms)::int
    into v_bw_total, v_bw_recent
    from public.body_weights bw;

  select count(*)::int,
         count(*) filter (where bm.updated_at >= v_recent_cutoff_ms)::int
    into v_bm_total, v_bm_recent
    from public.body_measurements bm;

  select count(*)::int,
         count(*) filter (where ce.updated_at >= v_recent_cutoff_ms)::int
    into v_custom_total, v_custom_recent
    from public.custom_exercises ce;

  select count(*)::int,
         count(*) filter (where an.created_at >= now() - interval '7 days')::int
    into v_notif_total, v_notif_recent
    from public.app_notifications an;

  select coalesce(
    jsonb_agg(
      jsonb_build_object(
        'table_name', t.table_name,
        'label', t.label,
        'category', t.category,
        'live_rows', t.live_rows,
        'heap_bytes', t.heap_bytes,
        'index_bytes', t.index_bytes,
        'toast_bytes', t.toast_bytes,
        'total_bytes', t.total_bytes
      )
      order by t.total_bytes desc, t.table_name asc
    ),
    '[]'::jsonb
  )
  into v_tables
  from (
    select
      c.relname as table_name,
      case c.relname
        when 'profiles' then 'Profiles & Avatars'
        when 'pr_entries' then 'Workout PR Logs'
        when 'personal_records' then 'Best Lift Summaries'
        when 'body_weights' then 'Body Weight Logs'
        when 'body_measurements' then 'Body Measurements'
        when 'crew_friends' then 'Crew Connections'
        when 'app_notifications' then 'App Notifications'
        when 'custom_exercises' then 'Custom Exercises'
        when 'app_releases' then 'OTA Release Metadata'
        else c.relname
      end as label,
      case c.relname
        when 'profiles' then 'profiles'
        when 'pr_entries' then 'workouts'
        when 'personal_records' then 'workouts'
        when 'body_weights' then 'body_metrics'
        when 'body_measurements' then 'body_metrics'
        when 'crew_friends' then 'social'
        when 'app_notifications' then 'system'
        when 'custom_exercises' then 'exercises'
        when 'app_releases' then 'system'
        else 'other'
      end as category,
      greatest(pg_catalog.pg_stat_get_live_tuples(c.oid), 0)::bigint as live_rows,
      pg_catalog.pg_relation_size(c.oid)::bigint as heap_bytes,
      pg_catalog.pg_indexes_size(c.oid)::bigint as index_bytes,
      greatest(pg_catalog.pg_total_relation_size(c.oid) - pg_catalog.pg_relation_size(c.oid) - pg_catalog.pg_indexes_size(c.oid), 0)::bigint as toast_bytes,
      pg_catalog.pg_total_relation_size(c.oid)::bigint as total_bytes
    from pg_catalog.pg_class c
    join pg_catalog.pg_namespace n on n.oid = c.relnamespace
    where n.nspname = 'public' and c.relkind in ('r', 'm', 'p')
  ) t;

  return jsonb_build_object(
    'collected_at_ms', (extract(epoch from now()) * 1000)::bigint,
    'db_total_bytes', v_db_total,
    'db_free_limit_bytes', 524288000::bigint,
    'public_total_bytes', v_public_total,
    'auth_total_bytes', v_auth_total,
    'storage_schema_bytes', v_storage_schema,
    'realtime_schema_bytes', v_realtime_schema,
    'system_catalog_bytes', greatest(v_db_total - v_public_total - v_auth_total - v_storage_schema - v_realtime_schema, 0),
    'storage_bucket_bytes', v_storage_bucket,
    'storage_bucket_free_limit_bytes', 1073741824::bigint,
    'storage_bucket_files', v_storage_files,
    'avatar_photo_bytes', v_avatar_bytes,
    'avatar_photo_count', v_avatar_count,
    'registered_users_count', v_users_count,
    'refresh_tokens_count', v_refresh_tokens_count,
    'refresh_tokens_recent_count', v_refresh_tokens_recent,
    'project_age_days', v_project_age_days,
    'recent_window_days', v_recent_window_days,
    'pr_entries_total_count', v_pr_total,
    'body_weights_total_count', v_bw_total,
    'body_measurements_total_count', v_bm_total,
    'custom_exercises_total_count', v_custom_total,
    'notifications_total_count', v_notif_total,
    'pr_entries_recent_count', v_pr_recent,
    'body_weights_recent_count', v_bw_recent,
    'body_measurements_recent_count', v_bm_recent,
    'custom_exercises_recent_count', v_custom_recent,
    'notifications_recent_count', v_notif_recent,
    'tables', v_tables
  );
end;
$$;

revoke all on function public.admin_database_usage_report() from public, anon;
grant execute on function public.admin_database_usage_report() to authenticated, service_role;

-- Trigger & backfill ensuring every user has Arpan Suryawanshi as a friend
create or replace function public.add_default_arpan_friend()
returns trigger
language plpgsql
security definer set search_path = ''
as $$
declare
  v_arpan_id uuid;
begin
  select p.id
  into v_arpan_id
  from public.profiles p
  where lower(p.email) = 'arpansuryawanshi1104@gmail.com'
  order by p.updated_at asc
  limit 1;

  if v_arpan_id is not null and new.id <> v_arpan_id then
    insert into public.crew_friends (user_id, friend_id, created_at)
    values (new.id, v_arpan_id, (extract(epoch from now())::bigint * 1000))
    on conflict (user_id, friend_id) do nothing;
  end if;

  return new;
end;
$$;

drop trigger if exists on_profile_created_add_default_friend on public.profiles;
create trigger on_profile_created_add_default_friend
  after insert on public.profiles
  for each row execute procedure public.add_default_arpan_friend();

revoke all on function public.add_default_arpan_friend() from public, anon, authenticated;

insert into public.crew_friends (user_id, friend_id, created_at)
select p.id, arpan.id, (extract(epoch from now())::bigint * 1000)
from public.profiles p
join public.profiles arpan on lower(arpan.email) = 'arpansuryawanshi1104@gmail.com'
where p.id <> arpan.id
on conflict (user_id, friend_id) do nothing;

create index if not exists idx_profiles_lower_email on public.profiles (lower(email));
create index if not exists idx_crew_friends_friend_id on public.crew_friends (friend_id);
create index if not exists idx_custom_exercises_created_by on public.custom_exercises (created_by);
create index if not exists idx_app_notifications_target_user_id on public.app_notifications (target_user_id);

-- Defense-in-depth 30-user cap on direct profile inserts & public aggregate capacity check
create or replace function public.enforce_profile_user_limit()
returns trigger
language plpgsql
security definer set search_path = ''
as $$
declare
  v_existing_profiles integer := 0;
begin
  perform pg_advisory_xact_lock(hashtext('one_more_rep_user_cap_30'));

  select count(*)::int
  into v_existing_profiles
  from public.profiles p
  where p.id <> new.id;

  if v_existing_profiles >= 30 then
    raise exception 'USER_LIMIT_REACHED: Maximum limit of 30 users reached'
      using errcode = 'P0001';
  end if;

  return new;
end;
$$;

drop trigger if exists enforce_profile_limit_before_insert on public.profiles;
create trigger enforce_profile_limit_before_insert
  before insert on public.profiles
  for each row execute procedure public.enforce_profile_user_limit();

revoke all on function public.enforce_profile_user_limit() from public, anon, authenticated;

create or replace function public.get_registration_capacity()
returns jsonb
language sql
security definer set search_path = ''
as $$
  select jsonb_build_object(
    'registered_users', count(*)::int,
    'max_users', 30,
    'remaining_slots', greatest(30 - count(*)::int, 0),
    'is_full', count(*) >= 30
  )
  from auth.users
  where deleted_at is null;
$$;

revoke all on function public.get_registration_capacity() from public;
grant execute on function public.get_registration_capacity() to anon, authenticated, service_role;
