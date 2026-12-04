# Historical development plan

This document records the original private development stage. Its checklist is historical, not the current test status. See the audit resolution and README for evidence and limits.

# Mega Showdown — port privado para Minecraft 26.3

Este documento acompanha o port local de Mega Showdown 1.3.1 para Cobblemon 1.8.2 / Minecraft 26.3 / Fabric. O primeiro alvo é uma build privada para testes locais. NeoForge e publicação ficam fora deste marco.

## Critérios para considerar o port pronto para teste

- A compilação Fabric usa Java 25 e as versões de Minecraft/Fabric/Cobblemon 26.3 do ambiente de destino.
- O cliente e um servidor dedicado iniciam com os mods declarados, sem mixins obrigatórios ausentes, erros de registro ou erros de recursos.
- Os dados e recursos do Mega Showdown são integrados por mesclagem consciente com Cobblemon 26.3. Não substituir em massa diretórios `data/cobblemon` ou `assets/cobblemon`.
- As GameTests usam registries e estado de batalha reais quando possível; testes de helpers isolados não contam como ponta a ponta.
- Fluxos multiplayer são exercitados com cliente e servidor separados. Um teste no servidor integrado pode verificar atualização do cliente, mas não substitui uma conexão com servidor dedicado nem demonstra todos os codecs e limites do transporte externo.
- Cada cenário reporta pré-condições, ações, assertivas e evidência (log/GameTest/screenshot). Cenários não cobertos ficam explicitamente pendentes.
- Esta cópia permanece privada e não comercial até as permissões de redistribuição exigidas pela licença serem obtidas.

## Matriz de ponta a ponta

| Área | Cenários positivos | Negativos/regressão | Evidência requerida |
| --- | --- | --- | --- |
| Mega Evolution | Mega Stone compatível + Key Stone/bracelet em batalha; Rayquaza com Dragon Ascent; forma, modelo e stats ativos no turno correto | pedra errada, item ausente, movimento ausente, Pokémon não elegível, tentativa duplicada no mesmo lado/batalha | GameTest battle real e confirmação cliente/servidor |
| Encerramento da batalha | mega evolui e batalha termina por vitória, derrota, fuga/forfeit, troca, nocaute e desconexão | forma temporária/efeito não pode vazar para party, PC ou batalha seguinte | entidade persistida antes/depois e reconexão |
| Mega fora de batalha | alternar forma permitida, salvar, fechar e recarregar mundo | espécie sem forma/item ou transição inválida; nunca corromper dados Pokemon | teste com save/reload em mundo descartável |
| Z-Moves | crystal e Z-Ring compatíveis, movimento convertido, execução e sincronização | crystal/tipo/movimento incompatível; segunda ativação no mesmo combate | batalha cliente-servidor, efeito e contador de gimmick |
| Dynamax/Gigantamax | orb, forma/tamanho, duração, movimento especial, término e restauração; forma G-Max compatível | sem item, espécie/forma inelegível, timer esgotado, segunda ativação | batalha em servidor dedicado e estado após finalização |
| Terastallization | orb e tipo Tera aplicam forma/visual/efeitos e revertem corretamente | ausência de orb/tipo ou tentativa repetida | batalha cliente-servidor, tipo e sincronização visual |
| Ultra Burst e fusões | requisitos, forma composta, visual, batalha e reversão | peça/forma/requisito ausente; fusão incompleta ou troca de mundo | save/reload e inspeção de ambos os Pokémon envolvidos |
| Itens e blocos | registros, receitas, loot, interação, menus, inventário e sincronização dos itens/estações | receita com ingrediente ausente; uso inválido; item desaparecido após relog | GameTests de registro/receita + cenário de interação de mundo |
| Recursos e renderização | modelos/texturas para formas representativas (X/Y, Mewtwo, Rayquaza, G-Max, Tera e fusões); party, resumo e combate | recurso ausente, fallback incorreto, modelo invisível, classe de textura desalinhada | validação de referências + screenshot em cliente real |
| Compatibilidade opcional | Jade e Accessories quando instalados, integração ausente quando opcionais não estão instalados | cliente/servidor sem opcional não pode falhar em mixin, entrypoint ou registry | dois perfis: mínimo e com opcionais |

## Marcos de execução

1. **Build e boot:** compilar fontes, iniciar cliente e servidor dedicados; catalogar erros de API, mixins e registros.
2. **Mega Evolution vertical:** portar um fluxo completo — pedra, requisitos, batalha, forma/visual, rede e reversão — antes de generalizar.
3. **Cobertura dos outros gimmicks:** portar e testar Z-Moves, Dynamax/G-Max, Tera, Ultra Burst e fusões separadamente.
4. **Integração de dados e conteúdo:** reconciliar species/forms, itens, receitas, texturas, modelos e sons contra Cobblemon 26.3; executar validação referencial.
5. **Regressão multiplayer e pacote privado:** matriz mínima/optional, servidor dedicado, reconnect, save/reload e relatório das lacunas restantes.

## Estado

- A comparação local da fonte Mega Showdown 1.3.1 com Cobblemon 26.3 encontrou 56 definições de espécie sobrepostas (todas divergentes), 3 arquivos de features/assignments e 3 entradas de dex divergentes; também há 124 recursos compartilhados divergentes (35 texturas, 34 sons, 47 arquivos Bedrock, 7 idiomas e `sounds.json`). Esses arquivos estão em auditoria; não devem ser copiados por diretório.
- Entre 56 espécies sobrepostas, há 72 formas já existentes com diferenças nos dados antigos e 54 formas adicionais nas `species_additions`. A base 26.3 já possui 48 formas marcadas como Mega; a integração precisa detectar IDs/aspects existentes para não adicionar duplicatas.
- A base 26.3 também usa o contêiner `riding.behaviours`; não renomear para `riding.behaviour`. A diferença relevante está nos campos internos e nos contratos de cada comportamento. Formas montáveis precisam de comparação por espécie/comportamento e validação pelo carregamento real; a definição antiga de Rayquaza não deve substituir os dados atuais.
- [ ] Ferramentas de build e dependências 26.3 confirmadas.
- [ ] JAR de desenvolvimento compila.
- [ ] Cliente e servidor dedicado iniciam.
- [ ] Mega Evolution E2E passa.
- [ ] Outros gimmicks E2E passam.
- [ ] Merge de dados/recursos auditado.
- [ ] Teste multiplayer e save/reload passam.
- [ ] Limitações de cobertura e licença registradas para a build privada.
