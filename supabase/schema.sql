-- Ping Supabase Schema
-- Run this script inside the Supabase SQL Editor to configure tables, RLS policies,
-- Realtime publication, and Storage bucket policies for Ping.

create extension if not exists "pgcrypto";

-- 1. Profiles (extends auth.users)
create table if not exists public.profiles (
    id uuid primary key references auth.users (id) on delete cascade,
    name text not null,
    username text not null unique,
    email text not null default '',
    bio text not null default '',
    profile_pic_url text,
    is_online boolean not null default false,
    last_seen timestamptz not null default now(),
    created_at timestamptz not null default now()
);

-- 2. Statuses (Pings)
create table if not exists public.statuses (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    content text not null check (char_length(content) between 1 and 200),
    emoji text,
    image_url text,
    tags text[] not null default '{}',
    accent_color_hex bigint,
    created_at timestamptz not null default now()
);

create index if not exists idx_statuses_created_at on public.statuses (created_at desc);
create index if not exists idx_statuses_user_id on public.statuses (user_id);

-- 3. Reactions
create table if not exists public.reactions (
    id uuid primary key default gen_random_uuid(),
    status_id uuid not null references public.statuses (id) on delete cascade,
    user_id uuid not null references public.profiles (id) on delete cascade,
    emoji text not null,
    created_at timestamptz not null default now(),
    unique (status_id, user_id, emoji)
);

create index if not exists idx_reactions_status_id on public.reactions (status_id);

-- 4. Friendships
create table if not exists public.friendships (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    friend_id uuid not null references public.profiles (id) on delete cascade,
    created_at timestamptz not null default now(),
    check (user_id <> friend_id),
    unique (user_id, friend_id)
);

create index if not exists idx_friendships_user_id on public.friendships (user_id);

-- 5. Notifications
create table if not exists public.notifications (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references public.profiles (id) on delete cascade,
    type text not null default 'CUSTOM',
    message text not null,
    is_read boolean not null default false,
    actor_name text,
    related_status_id uuid references public.statuses (id) on delete set null,
    created_at timestamptz not null default now()
);

create index if not exists idx_notifications_user_id on public.notifications (user_id, created_at desc);

-- Enable Row Level Security
alter table public.profiles enable row level security;
alter table public.statuses enable row level security;
alter table public.reactions enable row level security;
alter table public.friendships enable row level security;
alter table public.notifications enable row level security;

-- Profiles policies
create policy "Profiles are viewable by authenticated users"
    on public.profiles for select
    to authenticated using (true);

create policy "Users can insert their own profile"
    on public.profiles for insert
    to authenticated with check (auth.uid() = id);

create policy "Users can update their own profile"
    on public.profiles for update
    to authenticated using (auth.uid() = id);

-- Statuses policies
create policy "Statuses are viewable by authenticated users"
    on public.statuses for select
    to authenticated using (true);

create policy "Users can insert their own statuses"
    on public.statuses for insert
    to authenticated with check (auth.uid() = user_id);

create policy "Users can delete their own statuses"
    on public.statuses for delete
    to authenticated using (auth.uid() = user_id);

-- Reactions policies
create policy "Reactions are viewable by authenticated users"
    on public.reactions for select
    to authenticated using (true);

create policy "Users can add their own reactions"
    on public.reactions for insert
    to authenticated with check (auth.uid() = user_id);

create policy "Users can remove their own reactions"
    on public.reactions for delete
    to authenticated using (auth.uid() = user_id);

-- Friendships policies
create policy "Users can view their own friendships"
    on public.friendships for select
    to authenticated using (auth.uid() = user_id);

create policy "Users can add their own friendships"
    on public.friendships for insert
    to authenticated with check (auth.uid() = user_id);

create policy "Users can remove their own friendships"
    on public.friendships for delete
    to authenticated using (auth.uid() = user_id);

-- Notifications policies
create policy "Users can view their own notifications"
    on public.notifications for select
    to authenticated using (auth.uid() = user_id);

create policy "Users can update their own notifications"
    on public.notifications for update
    to authenticated using (auth.uid() = user_id);

create policy "Users can delete their own notifications"
    on public.notifications for delete
    to authenticated using (auth.uid() = user_id);

-- Trigger: auto-create profile on signup
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer set search_path = public
as $$
declare
    derived_name text;
    derived_username text;
begin
    derived_name := coalesce(nullif(new.raw_user_meta_data ->> 'name', ''), split_part(new.email, '@', 1));
    derived_username := lower(coalesce(nullif(new.raw_user_meta_data ->> 'username', ''), split_part(new.email, '@', 1) || '_' || left(new.id::text, 4)));

    insert into public.profiles (id, name, username, email, is_online)
    values (new.id, derived_name, derived_username, coalesce(new.email, ''), true)
    on conflict (id) do nothing;

    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- Realtime publication for live feed updates
alter publication supabase_realtime add table public.statuses;

-- Storage bucket for status images & avatars
insert into storage.buckets (id, name, public)
values ('status-images', 'status-images', true)
on conflict (id) do nothing;

create policy "Public read access for status images"
    on storage.objects for select
    using (bucket_id = 'status-images');

create policy "Authenticated users can upload status images"
    on storage.objects for insert
    to authenticated
    with check (bucket_id = 'status-images');
