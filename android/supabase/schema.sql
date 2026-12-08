-- Vampire Familiar 2: new tables (prefixed vf_), side by side with the old web app's tables.
-- Paste it all in Supabase → SQL Editor → Run. Safe to run again after updates.
-- Reuses auth.users and the existing storage buckets (avatars, items).

create table if not exists vf_chronicles (
  id uuid primary key default gen_random_uuid(),
  master_id uuid not null references auth.users(id) on delete cascade,
  name text not null,
  house_rules jsonb not null default '{"halveBashingForVampires": true}',
  created_at timestamptz not null default now()
);

create table if not exists vf_chronicle_members (
  chronicle_id uuid references vf_chronicles(id) on delete cascade,
  user_id uuid references auth.users(id) on delete cascade,
  primary key (chronicle_id, user_id)
);

create table if not exists vf_characters (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  chronicle_id uuid references vf_chronicles(id) on delete set null,
  name text not null default '',
  clan text not null,
  kind text not null default 'PLAYER',          -- PLAYER | NPC | ENEMY
  sheet jsonb not null,                          -- core.model.Character
  updated_at timestamptz not null default now(),
  created_at timestamptz not null default now()
);

create table if not exists vf_items (
  id uuid primary key default gen_random_uuid(),
  owner_id uuid not null default auth.uid() references auth.users(id) on delete cascade,
  chronicle_id uuid references vf_chronicles(id) on delete cascade,
  data jsonb not null,                           -- core weapon/item definition
  created_at timestamptz not null default now()
);

create table if not exists vf_maps (
  id uuid primary key default gen_random_uuid(),
  chronicle_id uuid not null references vf_chronicles(id) on delete cascade,
  name text not null,
  image_path text not null,                      -- storage: maps/<chronicle>/<id>.jpg
  north double precision not null, south double precision not null,
  east double precision not null, west double precision not null,
  width_m double precision not null, height_m double precision not null,
  locations jsonb not null default '[]',         -- [{id, icon, name, note, x_m, y_m, hidden}]
  created_at timestamptz not null default now()
);

create table if not exists vf_sessions (
  id uuid primary key default gen_random_uuid(),
  chronicle_id uuid not null references vf_chronicles(id) on delete cascade,
  code text not null unique,                     -- 6 letters players type to join
  map_id uuid references vf_maps(id) on delete set null,
  map_published boolean not null default false,
  combat jsonb not null default '{"active": false, "round": 0, "order": [], "current": 0}',
  created_at timestamptz not null default now()
);

create table if not exists vf_tokens (
  id uuid primary key default gen_random_uuid(),
  session_id uuid not null references vf_sessions(id) on delete cascade,
  character_id uuid not null references vf_characters(id) on delete cascade,
  x_m double precision not null default 0,
  y_m double precision not null default 0,
  side text not null default 'ALLY',             -- ALLY | ENEMY | NEUTRAL
  hidden boolean not null default false,
  unique (session_id, character_id)
);

create table if not exists vf_events (                -- combat / journal log
  id bigint generated always as identity primary key,
  session_id uuid not null references vf_sessions(id) on delete cascade,
  author_id uuid default auth.uid(),
  kind text not null,                            -- roll | damage | blood | willpower | discipline | move | note
  payload jsonb not null,
  created_at timestamptz not null default now()
);

-- Helpers ---------------------------------------------------------------
create or replace function vf_is_master(c uuid) returns boolean language sql stable security definer as $$
  select exists(select 1 from vf_chronicles where id = c and master_id = auth.uid())
$$;
create or replace function vf_is_member(c uuid) returns boolean language sql stable security definer as $$
  select vf_is_master(c) or exists(select 1 from vf_chronicle_members where chronicle_id = c and user_id = auth.uid())
$$;

-- RLS -------------------------------------------------------------------
alter table vf_chronicles enable row level security;
alter table vf_chronicle_members enable row level security;
alter table vf_characters enable row level security;
alter table vf_items enable row level security;
alter table vf_maps enable row level security;
alter table vf_sessions enable row level security;
alter table vf_tokens enable row level security;
alter table vf_events enable row level security;

drop policy if exists "chronicles read" on vf_chronicles;
create policy "chronicles read" on vf_chronicles for select using (vf_is_member(id));
drop policy if exists "chronicles write" on vf_chronicles;
create policy "chronicles write" on vf_chronicles for all using (master_id = auth.uid()) with check (master_id = auth.uid());

drop policy if exists "members read" on vf_chronicle_members;
create policy "members read" on vf_chronicle_members for select using (vf_is_member(chronicle_id));
drop policy if exists "members join" on vf_chronicle_members;
create policy "members join" on vf_chronicle_members for insert with check (user_id = auth.uid());
drop policy if exists "members manage" on vf_chronicle_members;
create policy "members manage" on vf_chronicle_members for delete using (vf_is_master(chronicle_id) or user_id = auth.uid());

-- Owners always; members of the chronicle can see (map tokens need it); master edits everything in it.
drop policy if exists "characters read" on vf_characters;
create policy "characters read" on vf_characters for select
  using (owner_id = auth.uid() or (chronicle_id is not null and vf_is_member(chronicle_id)));
drop policy if exists "characters insert" on vf_characters;
create policy "characters insert" on vf_characters for insert with check (owner_id = auth.uid());
drop policy if exists "characters update" on vf_characters;
create policy "characters update" on vf_characters for update
  using (owner_id = auth.uid() or (chronicle_id is not null and vf_is_master(chronicle_id)));
drop policy if exists "characters delete" on vf_characters;
create policy "characters delete" on vf_characters for delete
  using (owner_id = auth.uid() or (chronicle_id is not null and vf_is_master(chronicle_id)));

drop policy if exists "items read" on vf_items;
create policy "items read" on vf_items for select using (owner_id = auth.uid() or (chronicle_id is not null and vf_is_member(chronicle_id)));
drop policy if exists "items write" on vf_items;
create policy "items write" on vf_items for all using (owner_id = auth.uid()) with check (owner_id = auth.uid());

drop policy if exists "maps read" on vf_maps;
create policy "maps read" on vf_maps for select using (vf_is_master(chronicle_id) or exists (
  select 1 from vf_sessions s where s.map_id = vf_maps.id and s.map_published and vf_is_member(s.chronicle_id)));
drop policy if exists "maps write" on vf_maps;
create policy "maps write" on vf_maps for all using (vf_is_master(chronicle_id)) with check (vf_is_master(chronicle_id));

-- Any signed-in user can look up a session by code to join it.
drop policy if exists "sessions read" on vf_sessions;
create policy "sessions read" on vf_sessions for select using (auth.uid() is not null);
drop policy if exists "sessions write" on vf_sessions;
create policy "sessions write" on vf_sessions for all using (vf_is_master(chronicle_id)) with check (vf_is_master(chronicle_id));

drop policy if exists "tokens read" on vf_tokens;
create policy "tokens read" on vf_tokens for select using (exists (
  select 1 from vf_sessions s where s.id = session_id and (vf_is_master(s.chronicle_id) or (vf_is_member(s.chronicle_id) and not hidden))));
drop policy if exists "tokens master" on vf_tokens;
create policy "tokens master" on vf_tokens for all using (exists (
  select 1 from vf_sessions s where s.id = session_id and vf_is_master(s.chronicle_id)));
drop policy if exists "tokens move own" on vf_tokens;
create policy "tokens move own" on vf_tokens for update using (exists (
  select 1 from vf_characters c where c.id = character_id and c.owner_id = auth.uid()));

drop policy if exists "events read" on vf_events;
create policy "events read" on vf_events for select using (exists (
  select 1 from vf_sessions s where s.id = session_id and vf_is_member(s.chronicle_id)));
drop policy if exists "events write" on vf_events;
create policy "events write" on vf_events for insert with check (exists (
  select 1 from vf_sessions s where s.id = session_id and vf_is_member(s.chronicle_id)));

drop policy if exists "tokens join own" on vf_tokens;
create policy "tokens join own" on vf_tokens for insert with check (
  exists (select 1 from vf_characters c where c.id = character_id and c.owner_id = auth.uid())
  and exists (select 1 from vf_sessions s where s.id = session_id and vf_is_member(s.chronicle_id))
);

-- Realtime ---------------------------------------------------------------
do $$
declare t text;
begin
  foreach t in array array['vf_characters','vf_sessions','vf_tokens','vf_events','vf_maps'] loop
    if not exists (select 1 from pg_publication_tables where pubname = 'supabase_realtime' and tablename = t) then
      execute format('alter publication supabase_realtime add table %I', t);
    end if;
  end loop;
end $$;

-- Storage bucket for captured maps (avatars/items buckets already exist).
insert into storage.buckets (id, name, public) values ('maps', 'maps', false) on conflict do nothing;
drop policy if exists "maps storage read" on storage.objects;
create policy "maps storage read" on storage.objects for select using (bucket_id = 'maps' and auth.uid() is not null);
drop policy if exists "maps storage write" on storage.objects;
create policy "maps storage write" on storage.objects for insert with check (bucket_id = 'maps' and auth.uid() is not null);
drop policy if exists "maps storage delete" on storage.objects;
create policy "maps storage delete" on storage.objects for delete using (bucket_id = 'maps' and auth.uid() is not null);

-- Avatar and item images (buckets from the old app; created here if missing).
insert into storage.buckets (id, name, public) values ('avatars', 'avatars', true), ('items', 'items', true) on conflict do nothing;
drop policy if exists "vf images write" on storage.objects;
create policy "vf images write" on storage.objects for insert with check (bucket_id in ('avatars', 'items') and auth.uid() is not null);
drop policy if exists "vf images update" on storage.objects;
create policy "vf images update" on storage.objects for update using (bucket_id in ('avatars', 'items') and auth.uid() is not null);
