-- Chispa shared Supabase schema (Android + Web PWA)
-- Run this SQL in your Supabase project SQL Editor before enabling cloud sync.
-- Row Level Security (RLS) ensures every authenticated user can only read/write their own rows.

create table if not exists public.tutor_memories (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    local_id bigint,
    content text not null,
    category text not null check (category in ('RECURRING_ERROR', 'TOPIC', 'PROGRESS', 'PREFERENCE')),
    study_language_code text not null default 'en-GB',
    created_at_epoch_ms bigint not null default (extract(epoch from now()) * 1000)::bigint,
    created_at timestamptz not null default now(),
    unique (user_id, study_language_code, content)
);

create index if not exists idx_tutor_memories_user_created
    on public.tutor_memories (user_id, created_at_epoch_ms desc);

alter table public.tutor_memories enable row level security;

drop policy if exists "Users read own memories" on public.tutor_memories;
create policy "Users read own memories"
    on public.tutor_memories for select
    using (auth.uid() = user_id);

drop policy if exists "Users insert own memories" on public.tutor_memories;
create policy "Users insert own memories"
    on public.tutor_memories for insert
    with check (auth.uid() = user_id);

drop policy if exists "Users update own memories" on public.tutor_memories;
create policy "Users update own memories"
    on public.tutor_memories for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

drop policy if exists "Users delete own memories" on public.tutor_memories;
create policy "Users delete own memories"
    on public.tutor_memories for delete
    using (auth.uid() = user_id);

-- Isolated per-language progress (XP, streak, CEFR level)
create table if not exists public.language_progress (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references auth.users(id) on delete cascade,
    language_code text not null,
    cefr_level text not null default 'A1' check (cefr_level in ('A1', 'A2', 'B1', 'B2', 'C1', 'C2')),
    xp_total integer not null default 0 check (xp_total >= 0),
    streak_days integer not null default 0 check (streak_days >= 0),
    last_active_date text,
    updated_at_epoch_ms bigint not null default (extract(epoch from now()) * 1000)::bigint,
    updated_at timestamptz not null default now(),
    unique (user_id, language_code)
);

create index if not exists idx_language_progress_user
    on public.language_progress (user_id);

alter table public.language_progress enable row level security;

drop policy if exists "Users read own progress" on public.language_progress;
create policy "Users read own progress"
    on public.language_progress for select
    using (auth.uid() = user_id);

drop policy if exists "Users insert own progress" on public.language_progress;
create policy "Users insert own progress"
    on public.language_progress for insert
    with check (auth.uid() = user_id);

drop policy if exists "Users update own progress" on public.language_progress;
create policy "Users update own progress"
    on public.language_progress for update
    using (auth.uid() = user_id)
    with check (auth.uid() = user_id);

drop policy if exists "Users delete own progress" on public.language_progress;
create policy "Users delete own progress"
    on public.language_progress for delete
    using (auth.uid() = user_id);
