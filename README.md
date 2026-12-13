# LEZON — Aplicativo Android de Vídeos Curtos

A **LEZON** é uma rede social brasileira de vídeos curtos que nasce em **Portel, no Pará**: primeiro a cidade, depois a região do Marajó, depois o Brasil.

Este projeto é a versão nativa para **Android** construída com **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Media3 ExoPlayer**, **Supabase (Auth + PostgreSQL + RLS)**, **Cloudflare R2** (armazenamento de vídeos) e **DataStore**.

## Funcionalidades implementadas

- **Autenticação real com Supabase Auth (`AuthModalScreen`)**: cadastro e login com e-mail e senha, recuperação de senha, sessão persistente e `@usuário` único sem depender de chip.
- **Feed vertical em tela cheia (`FeedScreen`)**: dados vindos do Supabase com abas **Seguindo** e **Para você**, reprodução com ExoPlayer, curtir, comentar, salvar, compartilhar, denunciar e seguir/deixar de seguir gravando no banco.
- **Descobrir (`DiscoverScreen`)**: busca por pessoas, `#hashtags` e vídeos, chips em alta e grade de vídeos.
- **Criar vídeo (`CreateVideoScreen`)**: seleção de vídeo via **Android Photo Picker** (sem permissões amplas de armazenamento), upload direto para o **Cloudflare R2** via URL assinada (`PUT`), salvando apenas o endereço público no Supabase (`videos.video_url`).
- **Mensagens (`MessagesScreen`)**: conversas entre participantes protegidas por RLS, envio em tempo real no Supabase e seleção de nova conversa.
- **Perfil (`ProfileScreen`)**: contadores vindos do banco (`Seguindo`, `Seguidores`, `Curtidas`), edição salva de nome, `@usuário`, cidade, foto (`https://`), bio e cor do avatar.
- **Painel do administrador (`AdminScreen`)**: totais reais de usuários, vídeos ativos, curtidas, comentários e denúncias, fila de moderação e bloqueio/desbloqueio de usuários.

## Configuração

1. Execute `supabase/schema.sql` no **SQL Editor** do Supabase.
2. Adicione `SUPABASE_URL`, `SUPABASE_ANON_KEY` (somente a chave pública `anon`) e opcionalmente `R2_SIGN_ENDPOINT` no painel **Secrets** do AI Studio.
3. Use `supabase/r2-signer-example.ts` como modelo de Edge Function para gerar URLs assinadas do Cloudflare R2 sem expor chaves secretas no aplicativo.
