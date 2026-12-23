-- SkinLog optional community. Run once in the Supabase SQL editor (or `supabase db push`).

create table public.community_posts (
    id          uuid primary key default gen_random_uuid(),
    user_id     uuid not null default auth.uid() references auth.users (id) on delete cascade,
    author_name text not null check (char_length(btrim(author_name)) between 1 and 40),
    body        text not null check (char_length(btrim(body)) between 1 and 1000),
    created_at  timestamptz not null default now()
);
create index community_posts_created_idx on public.community_posts (created_at desc);

create table public.post_reports (
    id          uuid primary key default gen_random_uuid(),
    post_id     uuid not null references public.community_posts (id) on delete cascade,
    reporter_id uuid not null default auth.uid() references auth.users (id) on delete cascade,
    created_at  timestamptz not null default now(),
    unique (post_id, reporter_id)
);

alter table public.community_posts enable row level security;
alter table public.post_reports enable row level security;

create policy "members read posts" on public.community_posts
    for select to authenticated using (true);
create policy "members create own posts" on public.community_posts
    for insert to authenticated with check (user_id = auth.uid());
create policy "members delete own posts" on public.community_posts
    for delete to authenticated using (user_id = auth.uid());
-- Reports are write-only for members; review them in the Supabase dashboard.
create policy "members report posts" on public.post_reports
    for insert to authenticated with check (reporter_id = auth.uid());

revoke all on public.community_posts, public.post_reports from anon, authenticated;
grant select, delete on public.community_posts to authenticated;
grant insert (author_name, body) on public.community_posts to authenticated;
grant insert (post_id) on public.post_reports to authenticated;
