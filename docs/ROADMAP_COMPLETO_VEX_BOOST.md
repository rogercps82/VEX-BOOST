# VEX BOOST — Escopo completo de desenvolvimento

Dispositivo-alvo inicial: Motorola Moto E20, Android 11 (API 30), sem root.
Execução privilegiada disponível: Shizuku (UID shell), condicionada à autorização do usuário.

## Princípios obrigatórios
- Nenhuma otimização é declarada aplicada sem retorno de sucesso e leitura de confirmação quando tecnicamente possível.
- Toda alteração persistente deve registrar valor anterior, valor novo, horário, pacote/escopo e resultado.
- Restaurar deve reverter somente alterações feitas pelo VEX BOOST; nunca substituir silenciosamente uma configuração anterior do usuário.
- Ações em lote exigem revisão; ações de alto risco ficam bloqueadas.
- Nunca encerrar ou restringir launcher, System UI, telefonia, SMS padrão, teclado ativo, acessibilidade ativa, gerenciador de permissões ou serviços essenciais.
- Não prometer controle de frequência/voltagem de CPU, limites térmicos, limpeza de RAM por “task killer”, nem acesso a dados privados sem root.
- Mostrar “não suportado” quando o fabricante/Android não expuser uma API segura.

## Modos e níveis
Cada modo (Performance, Bateria e Híbrido) oferece Equilíbrio, Moderado e Extremo.
Os níveis definem a intensidade das ações elegíveis, não comandos arbitrários:
- Equilíbrio: nenhuma restrição automática; diagnóstico e recomendações reversíveis.
- Moderado: aplicar somente ações selecionadas e compatíveis, com confirmação.
- Extremo: aplicar o conjunto máximo de ações compatíveis, ainda respeitando lista de proteção, revisão e reversibilidade.
Os modos são políticas de seleção; não podem alegar overclock, underclock ou alteração térmica não suportada.

## Módulos funcionais
1. Central de protocolos: resumo do modo, nível, ações elegíveis, ações aplicadas, falhas e botão de restauração por ação.
2. Diagnóstico: CPU quando legível, RAM do sistema, armazenamento compartilhado e privado com escopos separados, bateria, temperatura e disponibilidade de cada sensor. Atualização periódica moderada e leitura sob demanda.
3. Gerenciador de segundo plano: inventário de apps, leitura do estado AppOps original, restrição apenas para apps de usuário selecionados, confirmação pós-aplicação e restauração exata do estado anterior. Alertar sobre atrasos em notificações, alarmes e sincronização.
4. Bloatware Hunter: classificar apps de usuário, sistema, sistema atualizado e protegidos. Remoção de app de sistema somente por desinstalação para usuário 0 (não apaga o APK da partição); restauração via install-existing quando o pacote ainda existir. Revisão individual e em lote.
5. Limpeza segura: primeiro analisar e mostrar tamanho/local; remover apenas cache e temporários acessíveis por APIs/escopos permitidos. Nunca apagar dados privados, pastas desconhecidas ou conteúdo do usuário automaticamente.
6. Bateria: diagnóstico de consumo e recomendações; usar apenas controles públicos e reversíveis. Não forçar modos ocultos nem prometer ganho de autonomia.
7. Memória: apresentar memória disponível/pressão e identificar apps; não usar limpeza agressiva de RAM nem matar processos indiscriminadamente.
8. Animações Android: manter como ferramenta opcional separada, com backup e verificação de leitura posterior.
9. Auditoria e restauração: histórico persistente por operação, estado anterior/posterior, falha parcial e restauração individual/total segura.
10. Interface HYBRID PERFORMANCE: preto, aço escovado, carbono e laranja; animações mecânicas Transformer sem esconder estados reais ou bloquear controles.

## Sequência de implementação
- Fase A — segurança e auditoria: modelo de operação, persistência de estados originais, AppOps read/write/verify, restauração exata, testes.
- Fase B — diagnóstico: corrigir escopo de armazenamento, validar CPU/RAM/bateria/temperatura, disponibilidade e atualização.
- Fase C — protocolos: motor de políticas para os três modos e níveis, plano de execução prévio, aplicação seletiva e relatório real.
- Fase D — Bloatware Hunter: revisão individual/lote, salvaguardas e restauração.
- Fase E — limpeza segura e bateria: somente APIs e diretórios suportados, simulação/estimativa antes da ação.
- Fase F — interface e validação no Moto E20: acessibilidade, layout 360dp, testes de instalação, autorização Shizuku, aplicação e reversão.

## Critérios de aceite
- Nenhuma ação é aplicada automaticamente apenas por selecionar um modo.
- Cada ação mostra suporte, risco, efeito esperado e se é reversível.
- Falha parcial não é exibida como sucesso.
- O estado anterior é preservado e restaurável.
- Logs não contêm dados pessoais desnecessários.
- APK só é distribuído depois de CI verde; comportamento no aparelho só é declarado confirmado após teste real no Moto E20.
