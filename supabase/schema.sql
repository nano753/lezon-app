-- ============================================================================
-- LEZON — Schema completo para Supabase (PostgreSQL + Auth + Row Level Security)
-- Execute este script no SQL Editor do seu painel do Supabase.
-- ============================================================================

create extension if not exists pgcrypto;

-- 1. PERFIS (conta pertence à pessoa, sem depender do chip do celular)
create table if not exists public.perfis (
  id uuid primary key references auth.users(id) on delete cascade,
  usuario text unique not null,
  nome text not null,
  foto_url text not null default '',
  cor_avatar text not null default 'lime',
  bio text not null default '',
  cidade text not null default 'Portel/PA',
  verificado boolean not null default false,
  bloqueado boolean not null default false,
  criado_em timestamptz not null default now(),
  constraint usuario_formato check (usuario ~ '^[a-z0-9._]{2,24}$')
);

-- 2. ADMINISTRADORES (tabela separada para impedir auto-promoção via perfil)
create table if not exists public.administradores (
  user_id uuid primary key references public.perfis(id) on delete cascade,
  criado_em timestamptz not null default now()
);

create or replace function public.is_admin(uid uuid)
returns boolean
language sql
security definer
stable
set search_path = public
as $$
  select exists(select 1 from public.administradores where user_id = uid);
$$;

-- Impede que usuário comum altere 'verificado' ou 'bloqueado' no próprio perfil
create or replace function public.protect_perfil_flags()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
  if not public.is_admin(auth.uid()) then
    new.verificado := old.verificado;
    new.bloqueado := old.bloqueado;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_protect_perfil_flags on public.perfis;
create trigger trg_protect_perfil_flags
  before update on public.perfis
  for each row execute function public.protect_perfil_flags();

-- Cria o perfil automaticamente após cadastro no Supabase Auth
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
  v_nome text;
  v_usuario text;
  v_cidade text;
begin
  v_nome := coalesce(nullif(trim(new.raw_user_meta_data->>'nome'), ''), split_part(new.email, '@', 1));
  v_usuario := lower(regexp_replace(coalesce(nullif(trim(new.raw_user_meta_data->>'usuario'), ''), 'user_' || substr(new.id::text, 1, 8)), '[^a-z0-9._]', '', 'g'));
  v_cidade := coalesce(nullif(trim(new.raw_user_meta_data->>'cidade'), ''), 'Portel/PA');

  insert into public.perfis (id, usuario, nome, cidade, bio, cor_avatar)
  values (
    new.id,
    v_usuario,
    v_nome,
    v_cidade,
    'Nova conta na LEZON 📍 ' || v_cidade,
    'purple'
  )
  on conflict (id) do nothing;
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute function public.handle_new_user();

-- 3. VIDEOS (arquivos de vídeo ficam no Cloudflare R2; aqui fica apenas o endereço)
create table if not exists public.videos (
  id uuid primary key default gen_random_uuid(),
  dono_id uuid not null references public.perfis(id) on delete cascade,
  legenda text not null,
  hashtags text[] not null default '{}',
  video_url text not null,
  capa_url text not null default '',
  audio text not null default 'Áudio original do vídeo',
  visibilidade text not null default 'public' check (visibilidade in ('public', 'followers', 'private')),
  texto_sobre_video text not null default '',
  adesivo text not null default '',
  filtro_saturacao int not null default 100,
  filtro_brilho int not null default 100,
  filtro_contraste int not null default 100,
  tamanho_mb int not null default 0,
  compartilhamentos int not null default 0,
  removido boolean not null default false,
  criado_em timestamptz not null default now()
);

-- 4. CURTIDAS
create table if not exists public.curtidas (
  video_id uuid not null references public.videos(id) on delete cascade,
  usuario_id uuid not null references public.perfis(id) on delete cascade,
  criado_em timestamptz not null default now(),
  primary key (video_id, usuario_id)
);

-- 5. COMENTARIOS
create table if not exists public.comentarios (
  id uuid primary key default gen_random_uuid(),
  video_id uuid not null references public.videos(id) on delete cascade,
  autor_id uuid not null references public.perfis(id) on delete cascade,
  texto text not null,
  criado_em timestamptz not null default now()
);

-- 6. SEGUIDORES
create table if not exists public.seguidores (
  seguidor_id uuid not null references public.perfis(id) on delete cascade,
  seguido_id uuid not null references public.perfis(id) on delete cascade,
  criado_em timestamptz not null default now(),
  primary key (seguidor_id, seguido_id),
  constraint sem_auto_seguir check (seguidor_id <> seguido_id)
);

-- 7. VIDEOS_SALVOS
create table if not exists public.videos_salvos (
  video_id uuid not null references public.videos(id) on delete cascade,
  usuario_id uuid not null references public.perfis(id) on delete cascade,
  criado_em timestamptz not null default now(),
  primary key (video_id, usuario_id)
);

-- 8. MENSAGENS
create table if not exists public.mensagens (
  id uuid primary key default gen_random_uuid(),
  remetente_id uuid not null references public.perfis(id) on delete cascade,
  destinatario_id uuid not null references public.perfis(id) on delete cascade,
  texto text not null,
  lida boolean not null default false,
  criado_em timestamptz not null default now(),
  constraint sem_auto_mensagem check (remetente_id <> destinatario_id)
);

-- 9. DENUNCIAS
create table if not exists public.denuncias (
  id uuid primary key default gen_random_uuid(),
  video_id uuid not null references public.videos(id) on delete cascade,
  denunciante_id uuid not null references public.perfis(id) on delete cascade,
  motivo text not null,
  detalhes text not null default '',
  status text not null default 'pendente' check (status in ('pendente', 'resolvida')),
  criado_em timestamptz not null default now()
);

-- RPC seguro para incrementar compartilhamentos de vídeos visíveis
create or replace function public.incrementar_compartilhamento(p_video_id uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.videos v
  set compartilhamentos = v.compartilhamentos + 1
  where v.id = p_video_id
    and not v.removido
    and not exists (select 1 from public.perfis p where p.id = v.dono_id and p.bloqueado)
    and (
      v.visibilidade = 'public'
      or v.dono_id = auth.uid()
      or public.is_admin(auth.uid())
      or (
        v.visibilidade = 'followers'
        and exists (
          select 1 from public.seguidores s
          where s.seguidor_id = auth.uid() and s.seguido_id = v.dono_id
        )
      )
    );
end;
$$;

grant execute on function public.incrementar_compartilhamento(uuid) to authenticated;

-- ============================================================================
-- ROW LEVEL SECURITY (RLS)
-- ============================================================================
alter table public.perfis enable row level security;
alter table public.administradores enable row level security;
alter table public.videos enable row level security;
alter table public.curtidas enable row level security;
alter table public.comentarios enable row level security;
alter table public.seguidores enable row level security;
alter table public.videos_salvos enable row level security;
alter table public.mensagens enable row level security;
alter table public.denuncias enable row level security;

-- PERFIS
drop policy if exists "perfis_select_todos" on public.perfis;
create policy "perfis_select_todos" on public.perfis
  for select using (true);

drop policy if exists "perfis_insert_proprio" on public.perfis;
create policy "perfis_insert_proprio" on public.perfis
  for insert with check (auth.uid() = id);

drop policy if exists "perfis_update_proprio_ou_admin" on public.perfis;
create policy "perfis_update_proprio_ou_admin" on public.perfis
  for update using (auth.uid() = id or public.is_admin(auth.uid()))
  with check (auth.uid() = id or public.is_admin(auth.uid()));

-- ADMINISTRADORES
drop policy if exists "admins_select_proprio_ou_admin" on public.administradores;
create policy "admins_select_proprio_ou_admin" on public.administradores
  for select using (auth.uid() = user_id or public.is_admin(auth.uid()));

-- VIDEOS
drop policy if exists "videos_select_visiveis" on public.videos;
create policy "videos_select_visiveis" on public.videos
  for select using (
    public.is_admin(auth.uid())
    or (
      not removido
      and not exists (select 1 from public.perfis p where p.id = dono_id and p.bloqueado)
      and (
        visibilidade = 'public'
        or dono_id = auth.uid()
        or (
          visibilidade = 'followers'
          and exists (
            select 1 from public.seguidores s
            where s.seguidor_id = auth.uid() and s.seguido_id = dono_id
          )
        )
      )
    )
  );

drop policy if exists "videos_insert_dono" on public.videos;
create policy "videos_insert_dono" on public.videos
  for insert with check (
    auth.uid() = dono_id
    and not exists (select 1 from public.perfis p where p.id = auth.uid() and p.bloqueado)
  );

drop policy if exists "videos_update_dono_ou_admin" on public.videos;
create policy "videos_update_dono_ou_admin" on public.videos
  for update using (auth.uid() = dono_id or public.is_admin(auth.uid()))
  with check (auth.uid() = dono_id or public.is_admin(auth.uid()));

drop policy if exists "videos_delete_dono_ou_admin" on public.videos;
create policy "videos_delete_dono_ou_admin" on public.videos
  for delete using (auth.uid() = dono_id or public.is_admin(auth.uid()));

-- CURTIDAS
drop policy if exists "curtidas_select_todos" on public.curtidas;
create policy "curtidas_select_todos" on public.curtidas
  for select using (true);

drop policy if exists "curtidas_insert_proprio" on public.curtidas;
create policy "curtidas_insert_proprio" on public.curtidas
  for insert with check (auth.uid() = usuario_id);

drop policy if exists "curtidas_delete_proprio" on public.curtidas;
create policy "curtidas_delete_proprio" on public.curtidas
  for delete using (auth.uid() = usuario_id);

-- COMENTARIOS
drop policy if exists "comentarios_select_visiveis" on public.comentarios;
create policy "comentarios_select_visiveis" on public.comentarios
  for select using (
    exists (select 1 from public.videos v where v.id = video_id)
  );

drop policy if exists "comentarios_insert_proprio" on public.comentarios;
create policy "comentarios_insert_proprio" on public.comentarios
  for insert with check (
    auth.uid() = autor_id
    and not exists (select 1 from public.perfis p where p.id = auth.uid() and p.bloqueado)
  );

drop policy if exists "comentarios_delete_autor_ou_admin" on public.comentarios;
create policy "comentarios_delete_autor_ou_admin" on public.comentarios
  for delete using (auth.uid() = autor_id or public.is_admin(auth.uid()));

-- SEGUIDORES
drop policy if exists "seguidores_select_todos" on public.seguidores;
create policy "seguidores_select_todos" on public.seguidores
  for select using (true);

drop policy if exists "seguidores_insert_proprio" on public.seguidores;
create policy "seguidores_insert_proprio" on public.seguidores
  for insert with check (auth.uid() = seguidor_id);

drop policy if exists "seguidores_delete_proprio" on public.seguidores;
create policy "seguidores_delete_proprio" on public.seguidores
  for delete using (auth.uid() = seguidor_id);

-- VIDEOS_SALVOS
drop policy if exists "salvos_select_proprio" on public.videos_salvos;
create policy "salvos_select_proprio" on public.videos_salvos
  for select using (auth.uid() = usuario_id);

drop policy if exists "salvos_insert_proprio" on public.videos_salvos;
create policy "salvos_insert_proprio" on public.videos_salvos
  for insert with check (auth.uid() = usuario_id);

drop policy if exists "salvos_delete_proprio" on public.videos_salvos;
create policy "salvos_delete_proprio" on public.videos_salvos
  for delete using (auth.uid() = usuario_id);

-- MENSAGENS (somente entre os participantes)
drop policy if exists "mensagens_select_participantes" on public.mensagens;
create policy "mensagens_select_participantes" on public.mensagens
  for select using (auth.uid() = remetente_id or auth.uid() = destinatario_id);

drop policy if exists "mensagens_insert_remetente" on public.mensagens;
create policy "mensagens_insert_remetente" on public.mensagens
  for insert with check (
    auth.uid() = remetente_id
    and not exists (select 1 from public.perfis p where p.id = auth.uid() and p.bloqueado)
  );

drop policy if exists "mensagens_update_destinatario" on public.mensagens;
create policy "mensagens_update_destinatario" on public.mensagens
  for update using (auth.uid() = destinatario_id)
  with check (auth.uid() = destinatario_id);

-- DENUNCIAS (somente administradores veem todas e resolvem; autor pode enviar/ver as próprias)
drop policy if exists "denuncias_select_admin_ou_autor" on public.denuncias;
create policy "denuncias_select_admin_ou_autor" on public.denuncias
  for select using (public.is_admin(auth.uid()) or auth.uid() = denunciante_id);

drop policy if exists "denuncias_insert_proprio" on public.denuncias;
create policy "denuncias_insert_proprio" on public.denuncias
  for insert with check (auth.uid() = denunciante_id);

drop policy if exists "denuncias_update_admin" on public.denuncias;
create policy "denuncias_update_admin" on public.denuncias
  for update using (public.is_admin(auth.uid()))
  with check (public.is_admin(auth.uid()));
