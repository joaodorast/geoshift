# GeoShift 1.0.5

[Baixar para Android](https://geoshift-android.vercel.app/) · [Código da página React](site/main.jsx) · [Publicações](https://github.com/joaodorast/geoshift/releases)

O app abre diretamente no mapa e funciona sem o site. Busque municípios brasileiros offline, insira coordenadas ou selecione um ponto no mapa. A busca por rua e número e o carregamento de novos mapas podem precisar de internet. O site é opcional. Ele oferece configuração guiada ao ativar o GPS e atualizações dentro do app. A 1.0.3 inaugura a chave fixa. Quem tem a 1.0.2 ou anterior deve exportar os favoritos e guardar os perfis VPN antes de remover a instalação antiga. As próximas versões oficiais devem usar a mesma chave e um versionCode superior.

Aplicativo nativo para Android 10 ou posterior. Oferece localização simulada pelas APIs de teste do Android e um túnel WireGuard opcional e independente. Sem cadastro, anúncios ou cobrança pelo GPS.

## Instalação

Já tem a 1.0.3 ou a 1.0.4? Abra o GeoShift com internet e toque em **Atualização disponível**. Confirme em **Atualizar**, mantenha o app aberto e autorize o instalador do Android. Se for a primeira vez, permita instalações dessa fonte e volte ao GeoShift. Não desinstale o app. Se o aviso não aparecer, use **Ajustes → Verificar atualização**.

1. Baixe [GeoShift-v1.0.5.apk](https://github.com/joaodorast/geoshift/releases/tag/v1.0.5) e SHA256SUMS da mesma publicação. Confira o hash com `Get-FileHash .\GeoShift-v1.0.5.apk` no PowerShell.
2. Abra o APK no telefone. Se solicitado, permita a instalação por essa fonte e revogue a permissão depois. A versão oficial tem assinatura de distribuição. Compilações locais e de testes têm outra chave.
3. Escolha um ponto e toque em Ativar GPS virtual. Se faltar a autorização, o botão abre diretamente a tela do Android correspondente à etapa atual. O Android exige autorização para simular a localização. No Galaxy A17 4G, abra Sobre o telefone → Informações do software → Número de compilação. Toque repetidamente até a confirmação e volte ao GeoShift. Ao voltar, o GeoShift confere se o menu foi habilitado e tenta abrir Opções do desenvolvedor automaticamente. Em Localização, toque em Selecionar app de localização simulada e escolha GeoShift. Volte ao mapa para concluir a ativação. Com o app autorizado e a localização precisa liberada, um toque basta nas próximas vezes. Os nomes podem variar conforme o fabricante. A depuração USB é desnecessária. Consulte o [guia da Samsung](https://www.samsung.com/br/support/mobile-devices/como-ativar-e-para-que-serve-o-menu-opcoes-do-desenvolvedor-no-meu-galaxy/).
4. Ligue a localização do Android. Conceda localização precisa durante o uso ao ativar. Em Android 13 ou superior, habilite notificações em Ajustes para ver o botão Parar na cortina. Não é preciso root.

## Do site para o celular

Em [Escolher local](https://geoshift-android.vercel.app/#locais), procure uma cidade ou coordenadas. No Chrome para Android, use Abrir no GeoShift e confirme antes de ativar. Se estiver no computador, use Mostrar QR e leia com o celular. Se o navegador bloquear a abertura, cole as coordenadas na pesquisa do app.

A busca usa referências municipais, não endereços exatos. Cada pacote em site/favoritos oferece o município escolhido e as cinco referências mais próximas em linha reta. Selecione os locais desejados, baixe o JSON e abra Favoritos → Importar. O compilador do site reúne os pacotes num índice sem duplicação. O QR e o link compartilhável incluem as coordenadas escolhidas.

## Mapa e GPS

Toque no mapa ou arraste e aguarde o marcador central. Use dois dedos para zoom. Na busca, informe rua, número, município e país ou duas coordenadas em graus decimais com ponto, como `-22.9711, -43.1822`. Pressione Pesquisar. A projeção do mapa termina perto de 85° de latitude. Coordenadas até os polos podem ser informadas manualmente. Endereços são aproximações e podem faltar.

A busca online usa o geocodificador do sistema. O índice offline oferece 5.571 municípios, incluindo todo o estado do Rio de Janeiro e as capitais brasileiras. Os pontos representam referências municipais, sem precisão de rua. Fonte [Municípios Brasileiros](https://github.com/kelvins/municipios-brasileiros) sob licença MIT em LICENSE-municipios.txt. Os atalhos de bairros são aproximados. Mapas © [colaboradores do OpenStreetMap](https://www.openstreetmap.org/copyright). O cache de mapas não garante cobertura offline.

Use + e − para ajustar o zoom e toque nas coordenadas para copiar o local. Toque em Ativar GPS virtual. Com o GPS ativo, pesquise outro endereço, toque no mapa ou arraste-o até centralizar o ponto. A posição muda automaticamente nos provedores compatíveis. Não é preciso confirmar de novo. Para voltar à posição real, toque em Parar GPS virtual. Para simular um percurso, abra Trajeto, defina a velocidade e a precisão e toque em Escolher destino antes de marcar o ponto final. Pausar mantém a posição. As setas movem 10 m. Não há cálculo de vias ou trânsito. Em Favoritos, salve, renomeie, remova e exporte favoritos. Importar combina listas pela coordenada. No painel rápido do Android, edite os blocos e adicione GeoShift. O bloco abre o mapa quando inativo e para o GPS quando ativo. A opção de parar ao remover dos recentes encontra-se em Ajustes. A velocidade e a precisão são salvas ao tocar em Aplicar parâmetros. O histórico mantém as últimas 30 escolhas de busca ou pedidos de ativação.

Parar GPS encerra o serviço e remove os provedores de teste criados pelo app. A nova posição real pode demorar a chegar. Se a localização ficar desatualizada, confirme que o serviço parou, desmarque o simulador, desligue e religue a localização e aguarde sinal em área aberta. Alguns apps usam outros provedores, o IP ou rejeitam posições de teste. O GeoShift não oculta a simulação.

## Atualizações

A versão instalada aparece no cabeçalho e nos Ajustes. Ao abrir o app, ele consulta a última Release estável do GitHub, e repete a consulta a cada 15 minutos enquanto a tela está ativa. Após falha de conexão, tenta novamente em cerca de um minuto. Toque nas coordenadas para copiá-las e abra Ajustes → Novidades desta versão para consultar as mudanças. Se houver APK mais recente, toque no aviso para baixar o arquivo no app. Ele compara tamanho, SHA-256, nome do pacote, versão e certificado antes de entregar ao instalador do Android. Permita instalações dessa fonte se solicitado e confirme. Mantenha a tela do GeoShift aberta durante o download. Para repetir a consulta, entre em Ajustes → Verificar atualização. A consulta transmite seu IP ao GitHub, sem enviar suas coordenadas. O Android ainda pede confirmação para instalar.

## VPN

Importe um arquivo WireGuard .conf fornecido por um administrador de confiança. Use um nome único que identifique a região, por exemplo Lisboa • trabalho. A região é informada por você. Selecione Conectar e aceite a janela de VPN do Android. Desconecte antes de trocar de perfil. O GPS pode estar ligado ou desligado.

A VPN precisa de servidor real, que pode ter custo. A rota AllowedIPs determina qual tráfego passa pelo túnel. Um túnel ativo não prova que houve resposta do servidor nem que todo o tráfego está protegido. Verifique Tráfego e compare IP público antes e depois. Se não houver resposta, confira a internet, o endpoint, as rotas IPv4 e IPv6, o DNS, as chaves e o servidor. O Android pode substituir outra VPN ativa. Nenhum servidor ou segredo acompanha o APK.

## Privacidade e diagnóstico

As preferências e os locais permanecem no armazenamento privado do app. Os perfis são cifrados com AES-GCM e chave do Android Keystore. O arquivo original e o JSON de favoritos exportado continuam sob sua responsabilidade. A desinstalação remove os dados internos. Para limpar recentes, entre em Ajustes. Restaurar preferências preserva favoritos e perfis.

O provedor de geocodificação do aparelho pode receber buscas e coordenadas selecionadas. O OpenStreetMap recebe pedidos de imagens da área visível e o IP. O teste manual de IP acessa api64.ipify.org. O operador VPN processa o tráfego roteado. Não há servidor próprio de telemetria. Evite buscas de endereços sensíveis se não quiser enviá-los ao geocodificador.

Em Ajustes, confira autorização de simulação, último GPS e ponto enviado. Se o fabricante interromper o serviço, verifique a permissão de bateria do GeoShift em Informações do app. Em Motorola, Samsung e Xiaomi as opções podem ter nomes diferentes. Inicie o serviço com o app aberto. Não há reinício automático após encerramento forçado ou reinicialização.

## Desenvolvimento

Use JDK 17, Gradle 8.11.1 instalado no PATH, SDK 35 e Build Tools 35.0.0 com ANDROID_HOME configurado. Na raiz do projeto execute:

```sh
gradle clean test assembleDebug assembleRelease lint
```

O APK fica em app/build/outputs/apk/release/app-release.apk. O projeto usa Kotlin, Android Views, LocationManager, osmdroid, Geocoder do Android, SharedPreferences e o backend Go do WireGuard. A interface fica em Main, o serviço em Simulation, os perfis em Vault, os locais em Places e a geometria em Point, em app/src/main/java/br/geoshift. Os registros em assets/br usam código IBGE no nome e latitude|longitude|nome no conteúdo. A tarefa packCities valida as linhas e as reúne em br.txt para o APK. O módulo probe é um leitor de localização independente para testes. Apenas o APK de app é publicado.

Os testes unitários ficam em app/src/test. Os testes de armazenamento em app/src/androidTest verificam o catálogo, favoritos e perfis WireGuard válidos e inválidos. O teste gera material criptográfico descartável no emulador. A automação Android compila main e publica a etiqueta v1.0.5 após verificar a assinatura. Para o teste de interface use Actions → Teste em dispositivo → Run workflow. O script tests/device.py usa ADB em emulador descartável, muda permissões de teste e salva capturas. Para reproduzir a leitura externa, use um emulador Android 15 descartável, ADB e Python 3. Execute `gradle assembleDebug assembleDebugAndroidTest`, `gradle :app:connectedDebugAndroidTest` e `python tests/device.py`. O leitor usa pacote e processo separados e recebe atualizações do LocationManager. Ele envia uma URI geo por ACTION_SEND para um receptor de teste local. Não há envio para contatos. A restauração é medida em relação ao GPS do emulador, sem localização simulada pelo GeoShift.

Consulte os [resultados das execuções](https://github.com/joaodorast/geoshift/actions) para identificar os testes efetivamente concluídos.

## Página de download

O aplicativo Android usa Kotlin. O diretório site contém a página pública feita em JavaScript com React, Framer Motion e Three.js, com imagens WebP e Manrope hospedadas no mesmo domínio. A foto ilustrativa da orla e a arte do escudo foram geradas para a página. As telas do Android são capturas de emulador.

Com Node 24, execute `npm ci`, `npm run build` e `node check.cjs` dentro de site. O último comando requer internet para comparar o tamanho e o SHA-256 com a publicação oficial. A saída estática fica em site/dist. A página é publicada na Vercel. Alterar a branch por si só não atualiza a implantação manual.

O visitante pode escolher um APK para conferir a integridade. O navegador calcula o SHA-256 localmente. Essa conferência identifica uma cópia da versão publicada e não equivale a uma análise de segurança do software.
