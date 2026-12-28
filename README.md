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

## Versão 8.0 — Atividade e Ranking (atualização da mesma LEZON)

Atualização do mesmo aplicativo, não um app novo: mesmo banco Supabase, mesmo Cloudflare R2 (`lezon-videos` / worker `lezon-r2`), mesmas contas, `@nano` administrador/verificado e mesmos dados. Nada foi apagado, pausado ou trocado de conta.

### O que mudou

- **Nova aba Atividade** na barra inferior (e na barra lateral em telas largas), sem remover Início, Explorar, Criar, Reels, Mensagens, Perfil ou o Painel do administrador: modalidades **Caminhada, Corrida e Ciclismo** com cronômetro local (Iniciar/Pausar/Continuar/Zerar). Aviso claro na tela: sem GPS, sem distância e ainda não salva no banco nem entra no ranking nesta versão.
- **Nova tela Ranking**, acessível pelo troféu no topo do Início e pelo cartão na tela Atividade: filtros **Geral, Caminhada, Corrida e Ciclismo**. Nas modalidades de esporte, estado vazio honesto (“ainda não há atividades validadas”) — nenhum km ou tempo inventado. Em **Geral**, ranking real da rede a partir dos dados do banco, rotulado como tal, com filtros **Curtidas, Vídeos e Seguidores** (top 20, contas bloqueadas fora, tocar abre o perfil).
- **Tema** ajustado para o verde-limão do código novo (`#C7F36B` sobre fundo escuro esverdeado `#0D110E`, painéis `#151C17`/`#1C261F`), mantendo roxo/rosa/azul da identidade da LEZON.
- `versionCode 8` / `versionName 8.0`; verificador de atualização interno alinhado para a versão 8; workflow de build publica a release `v8.0`.

### O que continua igual

- Login/cadastro reais no mesmo Supabase, feed, Reels, Explorar, Criar vídeo (upload para o mesmo R2), Mensagens, Notificações, Perfil, Configurações e Painel do administrador, com o mesmo `applicationId` (`com.aistudio.lezon.ptlxyz`).
- Assinatura: o workflow gera uma chave de debug nova a cada build (como nas versões anteriores), então a v8 pode não instalar por cima da v7 — se o Android recusar, desinstale a v7 e instale a v8; os dados ficam no banco e a conta entra com o mesmo login.
