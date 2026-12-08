# Lumio — launcher para Android TV / Google TV

Tela inicial própria para a TV, com:

- **4 layouts trocáveis** em Configurações › Tela inicial: Grade de apps, Linhas estilo streaming, Barra lateral + prévia e Ambiente + dock.
- **Escolha dos apps da tela principal**, em Configurações › Apps na tela principal: mostrar todos, ou só os que você ligar, na ordem que quiser.
- **Fundo personalizável** no layout Ambiente + dock: animado, cor sólida ou foto.
- **Filmes e séries (TMDB)**: mais assistidos da semana ou lançamentos. Ao clicar em um título, abre a janela **Onde assistir** com os serviços e o tipo de oferta (assinatura, aluguel, compra). A partir dela você abre o app, vai para a loja se ele não estiver instalado, vê o trailer, adiciona à sua lista, marca como assistido ou escolhe o app preferido.
- **Jogos (ESPN, sem chave)**: você pesquisa e segue times. A aba Jogos mostra todos os próximos jogos deles, incluindo amistosos. Dá para filtrar por Campeonatos, Copas e Amistosos. Em Configurações › Jogos você escolhe se o botão "Jogos" abre essa aba ou um app específico.
- **Atualizações pelo GitHub**: o app consulta a última Release do repositório, baixa o APK e chama o instalador do Android. Fica em Configurações › Atualizações, com opção de verificar automaticamente ao ligar.

## 1. Chaves das APIs

Copie `secrets.properties.example` para `secrets.properties` e preencha:

| Chave | Onde conseguir | Para quê |
|---|---|---|
| `TMDB_API_KEY` | themoviedb.org › Configurações › API (chave v3) | Filmes, séries, onde assistir, trailers |
| `GITHUB_REPO` | o seu repositório, no formato `dono/repositorio` | Verificação de atualizações |

O repositório também pode ser preenchido depois, dentro do app.

Os jogos vêm dos endpoints públicos da ESPN e **não precisam de chave**. Esses endpoints não são oficiais, então a ESPN pode mudá-los sem aviso. Se a aba Jogos parar de mostrar partidas, veja o item 4.

## 2. Rodar na TV

1. Abra a pasta no **Android Studio** (Ladybug ou mais novo) e espere o Gradle sincronizar.
2. Na TV, ative **Opções do desenvolvedor › Depuração USB/ADB**. Depois, no computador, rode `adb connect IP_DA_TV`.
3. Clique em **Run**.
4. Para usar como tela inicial, vá em Configurações › Sistema › "Definir Lumio como tela inicial". Em algumas TVs Google TV a troca da tela inicial é limitada pelo fabricante.

## Fire TV Stick

- O app roda nos Fire Stick com **Fire OS**, que é baseado em Android. Para confirmar, veja em Configurações › Minha Fire TV › Sobre. Os modelos com **Vega OS**, como o Fire TV Stick 4K Select, não rodam apps Android.
- Para instalar: ative **Apps de fontes desconhecidas** e a **Depuração ADB** em Minha Fire TV › Opções do desenvolvedor. Depois rode `adb connect IP_DO_FIRESTICK` e instale o APK. Outra opção é usar o app Downloader.
- A Amazon **não deixa trocar a tela inicial**. Por isso, em Configurações › Sistema há duas opções:
  - **Abrir o Lumio ao ligar o Fire Stick:** quando o aparelho é ligado na tomada ou reiniciado.
  - **Abrir também ao sair do modo de espera:** quando você liga a TV pelo controle. É o caso mais comum, porque o Fire Stick quase nunca desliga de verdade.
- No Fire OS 8, essas opções precisam da permissão "Exibir sobre outros apps". Se o botão do app não abrir a tela dessa permissão, rode no computador:
  `adb shell appops set com.lumio.tv SYSTEM_ALERT_WINDOW allow`
- O botão **Home** do controle continua levando para a tela da Amazon. O Lumio volta a aparecer na próxima vez que a TV for ligada.

## 3. Publicar atualizações (GitHub)

O workflow `.github/workflows/release.yml` gera o APK e cria a Release sempre que você envia uma tag:

```bash
git tag v0.2.0
git push origin v0.2.0
```

Antes da primeira vez, cadastre estes **Secrets** no repositório (Settings › Secrets and variables › Actions):

- `TMDB_API_KEY`
- `KEYSTORE_BASE64`: a chave de assinatura em base64 (`base64 -w0 release.jks`)
- `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`

Para criar a chave **uma única vez** e guardar bem:

```bash
keytool -genkeypair -v -keystore release.jks -alias lumio -keyalg RSA -keysize 2048 -validity 10000
```

**Importante:** o Android só instala uma atualização se o APK for assinado com a **mesma chave** do que já está na TV. Por isso, instale na TV um APK gerado pelo GitHub (ou assinado com essa mesma chave) e não o de depuração do Android Studio.

Na primeira atualização, o Android vai pedir permissão para o Lumio "instalar apps desconhecidos". O app abre essa tela sozinho.

## 4. Onde ajustar

- `data/Tmdb.kt` › `PROVIDER_PACKAGES`: liga cada serviço do TMDB ao app de TV. Confira os pacotes dos serviços que você usa. Quando um serviço não está na lista, o app tenta encontrá-lo pelo nome entre os apps instalados.
- `data/Football.kt`: endereços da ESPN e listas de competições.
  - `SEARCH_LEAGUES`: ligas cujos times aparecem na busca.
  - `COMPETITIONS_BY_HOME`: campeonatos, copas e estaduais consultados para cada time.
  - `classify()`: regra que separa Campeonato, Copa e Amistoso.
  - Os amistosos de clubes (`club.friendly`) e de seleções (`fifa.friendly`) são buscados pela agenda dos próximos 60 dias.
- `ui/theme/Theme.kt`: cores e componentes.

## Créditos

Este produto usa a API do TMDB, mas não é endossado nem certificado pelo TMDB. Os dados de onde assistir vêm da JustWatch, via TMDB. Os jogos vêm da ESPN.

## Observação

As chaves ficam dentro do APK. Para uso pessoal isso funciona, mas não distribua o APK publicamente com as suas chaves.
