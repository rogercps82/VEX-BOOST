# VEX BOOST

Aplicativo Android de diagnóstico e otimização responsável para o Motorola Moto E20 (Android 11).

## Princípios
- Kotlin e Jetpack Compose.
- Integração com Shizuku mediante autorização explícita do usuário.
- Diagnóstico real, sem métricas fictícias.
- Otimizações reversíveis e auditáveis.
- Proteção de componentes essenciais do Android.

## Escopo inicial
Fundação do projeto, painel HYBRID PERFORMANCE, monitoramento, inventário de aplicativos, análise de bloatware e gerenciamento seguro de aplicativos.

Nenhuma remoção ou alteração de sistema será executada sem confirmação explícita.

## Gerenciamento de aplicativos com Shizuku

- AIDL dedicado e UserService Shizuku (API 13.1.5), sem depender de `Shizuku.newProcess`.
- Serviço não daemon, com encerramento junto ao processo do VEX BOOST.
- Inspeção de pacote e comandos delimitados para desinstalar para o usuário Android 0 e restaurar com `install-existing`, quando o pacote ainda existir na imagem do aparelho.
- Proteção no inventário para launcher padrão, discador padrão, teclado ativo e serviços de acessibilidade habilitados, além da lista de componentes críticos.
- Histórico local limitado às 100 últimas tentativas de operação.

### Limites importantes

- `pm uninstall --user 0` remove o app apenas do usuário principal; não apaga o APK da partição do sistema.
- `install-existing` só funciona se o pacote continuar disponível na imagem/firmware.
- Isso não é backup dos dados privados do aplicativo. A cópia de dados privados de outros apps não é garantida sem root ou mecanismos específicos do próprio app.
- A camada remota está preparada, mas as ações ainda não estão expostas na interface. Nenhuma remoção é executada automaticamente.
- Apps comuns do usuário devem seguir o fluxo de desinstalação confirmado pelo Android; o executor Shizuku é restrito a pacotes de sistema.


## Controles reais de execução em segundo plano (0.3.0)

- Permite restringir ou restaurar, por seleção explícita, o AppOp `RUN_IN_BACKGROUND` de aplicativos instalados pelo usuário.
- A operação usa Shizuku e `cmd appops`; o serviço bloqueia pacotes de sistema, launcher, discador padrão, teclado padrão, SMS padrão e serviços de acessibilidade ativos.
- A restrição pode atrasar notificações, sincronizações e tarefas em segundo plano. Use apenas em apps que podem funcionar sem atividade contínua.
- “Restaurar execução” redefine o AppOp para `default`; isso não recupera uma configuração personalizada anterior do AppOps. O histórico registra a tentativa e o resultado.
- Esta operação não mata processos, não aumenta frequência da CPU e não altera limites térmicos. O modo de animações permanece separado.
- Ainda não há otimização universal de CPU/RAM por Shizuku sem root: o Android não oferece uma API pública segura para isso. Nenhuma alteração é aplicada em lote sem seleção e confirmação.
