# Modelos de itens 26.3 — itemfix1 — 25/10/2026

Mewtwonite X e Soul Dew tinham textura PNG e modelo legado, mas faltava a definição
moderna `assets/mega_showdown/items/<id>.json`. A falha atingia outras famílias.
O gerador `tools/generate_item_definitions_26_3.py` cria 306 referências aos modelos
existentes e preserva as 37 definições customizadas. É dependência de
`:common:processResources`, de modo que uma build limpa inclui os dados. Nada é
gerado sobre a pasta de recursos editados manualmente; nenhuma textura foi recriada.

O novo foco de cliente `-PmegaClientFocus=items` verifica todos os 306 itens
registrados no ModelManager real, recusando o fallback ausente. Mewtwonite X,
Soul Dew, Mewtwonite Y e Abomasite foram renderizados na mão, hotbar e inventário;
as duas capturas foram inspecionadas. A primeira tentativa revelou um defeito do
teste: criar ItemStack na tela inicial antecede o vínculo dos componentes dos
registries na 26.3. A verificação agora ocorre após abrir o mundo.

A rodada final concluiu `BUILD SUCCESSFUL`, incluindo `verifyFabricJarMixins`
e o cliente. Por um filtro incompleto do teste real já existente, ela também rodou
os cinco cenários de batalha; o filtro foi ajustado para que futuras rodadas de
itens não os executem desnecessariamente. A rodada usa o launcher de teste já
configurado sem o javaagent Architectury, e encerrou normalmente. Isso não
constitui revalidação do harness separado de Raid Dens.

Com JDK 25.0.4.1:

```powershell
.\gradlew.bat '-Dorg.gradle.jvmargs=-Xmx2G' -PmegaClientFocus=items :fabric:jar :fabric:verifyFabricJarMixins :fabric:runClientGameTest --console=plain
```

Artefato: `fabric/build/libs/mega_showdown-fabric-1.3.1+1.8.2+26.3-private-itemfix1.jar`.
SHA-256: `4f6ff54a10c4411819ba90580c8ab123b3750150c951659370da34c80d897c78`.
Log: `build/itemfix1-validation-final.log`. Capturas em
`fabric/build/run/clientGameTest/screenshots/*mega-itemfix1*.png`.

Comparação com o JAR da base integrada de 18/10: zero classes de produção
alteradas, adicionadas ou removidas. O delta distribuído é de recursos e metadados.
O inventário r6 de Aventura fixa esse artefato; o JAR antigo não foi sobrescrito.
Não houve instalação na instância do usuário, commit ou push nesta rodada.
