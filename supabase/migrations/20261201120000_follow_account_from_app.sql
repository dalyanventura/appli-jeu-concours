-- Let the app add a followed account. The table stays read-only for the publishable key: the only
-- write path is this function, which validates the name, never re-enables a refused account
-- (enabled = false) and caps additions, since anyone holding the APK holds the publishable key.
-- Each followed account costs 1 Business Discovery call per run (max 60 per run, in rotation).

alter table public.accounts
    add column added_from_app boolean not null default false;

create or replace function public.follow_account(p_username text) returns text
language plpgsql
security definer
set search_path = ''
as $$
declare
    v_username text := lower(btrim(coalesce(p_username, '')));
    v_existing boolean;
begin
    v_username := ltrim(v_username, '@');
    if v_username !~ '^[a-z0-9._]{1,30}$' then
        return 'invalid';
    end if;

    select enabled into v_existing from public.accounts where username = v_username;
    if found then
        return case when v_existing then 'already_followed' else 'refused' end;
    end if;

    if (select count(*) from public.accounts where enabled) >= 200 then
        return 'limit_reached';
    end if;
    if (select count(*) from public.accounts
        where added_from_app and added_at > now() - interval '1 hour') >= 10 then
        return 'rate_limited';
    end if;

    insert into public.accounts (username, note, added_from_app)
    values (v_username, 'ajouté depuis l''app', true)
    on conflict (username) do nothing;
    delete from public.account_suggestions where username = v_username;
    return 'added';
end;
$$;

revoke execute on function public.follow_account(text) from public;
grant execute on function public.follow_account(text) to anon, authenticated;
