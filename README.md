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


## Versão 7.0 — polimento e rapidez

- Abertura com splash curta (teto aproximado de 1,2s) e pré-carga em segundo plano; último feed público conhecido fica em cache local e aparece instantâneo, atualizando atrás sem travar a entrada. Cache não guarda vídeos privados nem curtidas/salvos de uma conta.
- Deslogado cai em **Entrar**, com **Cadastrar** embaixo. Cadastro em 5 etapas estilo Facebook: nome+sobrenome → data de nascimento (13+) → @usuário obrigatório com conferência de disponibilidade → e-mail+senha → foto opcional. Nascimento fica só nos metadados da conta, não no perfil público. Foto escolhida sobe para o R2 e vira foto do perfil; se o e-mail precisar de confirmação, a foto fica guardada no aparelho e é aplicada no primeiro login.
- Publicar vídeo em segundo plano: janelinha flutuante no canto superior direito com miniatura, porcentagem em círculo e etapa real do envio ao R2; dá para navegar enquanto sobe, sucesso é discreto, erro mostra **Tentar de novo** sem perder o vídeo/rascunho.
- Feed com pré-carga da página vizinha (pausada/muda), lote inicial e ampliação conforme desce; curtir, salvar, seguir e comentar respondem na hora (otimista) e confirmam no servidor sem recarregar tudo, desfazendo se falhar.
- Compartilhar usa o link oficial atual `https://lezon-r2.lfagundes192168.workers.dev/baixar` e cita o @ do autor e o @nano.
- Mantidos câmera v6, painel do dono, selo verificado, perfis oficiais e visual da LEZON. Nenhum botão falso e nenhum número inventado.

### LEZON estilo Instagram (identidade própria)

A v7 organiza a LEZON como rede social completa no formato que o Nano pediu, sem copiar nome, logo ou marca do Instagram:

- **Entra de verdade nesta v7:** login/cadastro em etapas, feed de publicações com stories reais no topo, reels/vídeos curtos em tela cheia, explorar/buscar, perfil completo (publicações, seguidores, seguindo, destaques das próprias hashtags), notificações reais (comentários nos seus vídeos, novos seguidores, mensagens não lidas e denúncias para o dono), mensagens direct, curtidas/comentários/compartilhamentos/salvar, efeitos/filtros do editor, verificação, configurações (inclui conta privada pela visibilidade dos vídeos e bloqueio/denúncia) e painel administrativo do dono.
- **Próxima etapa, sem botão falso:** transmissão ao vivo, chamadas de voz/vídeo, loja/perfil comercial completo, anúncios pagos, painel profissional com métricas avançadas e monetização. Isso exige servidor e regras próprias (live/chamada em tempo real, pagamentos e moderação de anúncios) e só entra quando funcionar de verdade.
