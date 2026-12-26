# Compilar, testar e gerar os instaladores

## Requisitos

- JDK 21 ou mais novo e Maven 3.9 ou mais novo. O build recusa versões anteriores.
- Para o `.deb`: `dpkg-deb` e `fakeroot`, no Linux.
- Para o `.msi`: Windows com o WiX Toolset.

## Rodar

```bash
mvn javafx:run                               # abre o aplicativo
mvn javafx:run -Dapp.debug.mode=true         # com o modo debug
```

## Testar

```bash
mvn -B test                                  # a suíte inteira
mvn -q test -Dtest=AssinaturaServiceTest     # uma classe de teste
mvn -q test -Dtest=SpecsCheckTest            # a checagem das specs
```

Os testes de tela se pulam quando não há tela (`DISPLAY`), e alguns testes de token se pulam conforme haja
ou não biblioteca PKCS#11 instalada: pulado não é falha.

### Módulos

A suíte roda no classpath. Para conferir que o `module-info.java` resolve no caminho de módulos, sem abrir
a janela:

```bash
mvn -q -B compile
mvn -q -B dependency:build-classpath -Dmdep.includeScope=runtime -Dmdep.outputFile=<arquivo temporário>
java --module-path "target/classes:$(cat <arquivo temporário>)" --dry-run \
     -m br.leg.go.jatai.assinalegis/br.leg.go.jatai.assinalegis.Launcher
```

O resultado esperado é o código de saída 0, sem nada escrito. Os separadores de caminho são os do Linux.

## Empacotar

**Os três comandos abaixo gravam em `dist/`** e sobrescrevem o que houver lá com o mesmo nome. `dist/`
guarda os instaladores publicados: para um build de conferência, copie o projeto para uma pasta fora do
repositório e rode nela.

```bash
mvn -B clean package                         # JARs em target/ e o uber-JAR em dist/
mvn -B clean package -Pdeb                   # instalador .deb (Linux)
mvn -B clean package -Pwindows               # instalador .msi (Windows)
```

| Comando | Arquivo em `dist/` |
| --- | --- |
| `package` | `assinalegis-<versão>.jar` |
| `-Pdeb` | `assinalegis_<versão>_amd64.deb` |
| `-Pwindows` | `AssinaLegis-<versão>.msi` |

O instalador é sempre gerado com `clean`. Os perfis `deb` e `windows` copiam o uber-JAR para
`target/instalador/`, pasta refeita a cada geração, e o `jpackage` leva só o que está nela.

Build de conferência do `.deb`, fora do repositório (apague a pasta no fim):

```bash
rsync -a --exclude target --exclude dist --exclude .git ./ <pasta temporária>/
mvn -B -f <pasta temporária>/pom.xml clean package -Pdeb
```

Para conferir uma mudança no `pom.xml`, veja o pom que vale com `mvn help:effective-pom -Pdeb`.

O instalador embute a runtime do JDK que o gerou: a versão do Java entregue ao usuário é a da máquina de
build. O `.msi` não se gera nem se confere no Linux.

## Dependências

Dependência nova pede `requires` em `src/main/java/module-info.java`.

## Versão e publicação

Quando a versão muda, e como, está em [`docs/specs/infra/versionamento.md`](../specs/infra/versionamento.md).
Gerar um instalador não é publicá-lo: a publicação é do responsável, depois da validação manual com
certificado A1 e com token A3.

### Antes de gerar: o JDK

Em cada máquina que vai gerar instalador (Linux e Windows), veja o JDK que o Maven usa:

```bash
mvn -version
```

A linha `Java version` traz a versão e o fornecedor (`vendor`). Os dois têm de ser iguais nas duas máquinas, e a
versão é a correção mais recente do JDK 21 desse fornecedor.

### Depois de gerar: a soma SHA-256

No Linux:

```bash
sha256sum dist/assinalegis_<versão>_amd64.deb
```

No Windows, no PowerShell:

```powershell
Get-FileHash dist\AssinaLegis-<versão>.msi -Algorithm SHA256
```

Maiúsculas e minúsculas não fazem diferença na soma.

### O texto da versão

Copie para o texto da versão, no GitHub:

- o nome de cada instalador e o SHA-256 dele;
- o fornecedor e a versão do JDK que gerou os instaladores;
- a orientação: baixe o instalador só da
  [página de versões do GitHub](https://github.com/cmjatai/AssinaLegis/releases).

O GitHub também calcula a soma de cada arquivo da versão: depois de enviar os instaladores, confira que ela é
igual à do texto.
