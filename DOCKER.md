# 13. Docker — instalação, banco e execução

**VetCare | Complemento ao manual técnico**

O Docker é opcional. O código-fonte, o esquema SQL, os DAOs e os menus continuam compatíveis com a execução tradicional das seções 2 a 12. Existem dois modos de utilização:

| Modo | PostgreSQL | Java | Quando utilizar |
|---|---|---|---|
| A — recomendado para a defesa | Docker | IDE ou terminal local | Alterar e depurar rapidamente |
| B — tudo em Docker | Docker | Docker | Executar sem JDK ou driver instalados localmente |

## 13.1. Preparação e primeira execução

Instale Docker Desktop (Windows/macOS/Linux) ou Docker Engine com o plugin Compose v2 (Linux). Inicie o Docker e abra um terminal **na pasta VetCare**, onde estão `compose.yaml`, `Dockerfile` e `script_banco.sql`. Verifique:

```sh
docker version
docker compose version
docker info
```

Crie o arquivo de configuração (uma única vez). Em Linux/macOS:

```sh
cp .env.example .env
```

No Windows PowerShell:

```powershell
Copy-Item .env.example .env
```

Abra `.env` com o editor e altere a senha de exemplo. Use uma senha local de teste; se usar caracteres especiais, consulte a sintaxe de `.env` do Compose (aspas simples preservam valores literais). Não compartilhe esse arquivo. O conteúdo inicial é:

```dotenv
VETCARE_DB_PASSWORD=vetcare_dev_123
VETCARE_DB_PORT=5433
```

Suba o banco e aguarde a confirmação de saúde:

```sh
docker compose up -d --wait db
docker compose ps
```

Na primeira execução, o Docker baixa a imagem `postgres:17`, cria o volume `vetcare_dados` e executa `script_banco.sql` automaticamente, em um banco vazio. A porta 5433 do computador aponta para a porta 5432 interna do PostgreSQL. A publicação está restrita a `127.0.0.1` para acesso local. Não é necessário criar o banco manualmente nem repetir o script pelo pgAdmin.

Aguarde `healthy`. Se ocorrer um erro, consulte `docker compose logs db`. O primeiro download requer internet; nas próximas execuções, as imagens já armazenadas podem ser reutilizadas.

## 13.2. Executar os dois modos

### Modo A — PostgreSQL no Docker, Java na IDE

É o modo mais adequado para modificar o programa durante a defesa. Com o banco iniciado, mantenha o JDK 17+ e o driver JDBC na pasta `lib`, como explicado na seção 2. Configure `banco.properties` assim:

```properties
url=jdbc:postgresql://localhost:5433/vetcare
usuario=postgres
senha=vetcare_dev_123
```

Substitua a senha pelo valor real de `.env` e a porta pela configurada nele. O Compose não modifica `banco.properties` automaticamente. Execute `sh executar.sh` (Linux/macOS) ou `executar.bat` (Windows). Na IDE, selecione `vetcare.Main`, Java 17+, driver no classpath e a raiz VetCare como diretório de trabalho. Para alterações no código, recompile normalmente.

### Modo B — Java e PostgreSQL em Docker

Não exige JDK ou driver JDBC instalados no computador. Execute em um terminal interativo:

```sh
docker compose run --rm --build app
```

O comando constrói a imagem `vetcare-app:local`, baixa a versão fixada do driver, compila o fonte e os testes e executa as verificações de modelo. O Compose aguarda o banco saudável antes de iniciar o console. Ao escolher a opção 4, o contêiner da aplicação é removido (`--rm`), mas o banco continua ativo.

Se não modificou o código, reutilize a imagem:

```sh
docker compose run --rm app
```

Após modificar um `.java`, use `--build` novamente para incorporar a alteração. O programa é de console, não um servidor web: não há porta HTTP ou navegador para abrir. Não use `up -d app` para interagir com o menu; execute com `run` no terminal.

### Por que a URL muda?

| Origem do Java | Host | Porta |
|---|---|---|
| Computador / IDE | localhost | 5433 (ou porta de `.env`) |
| Contêiner app | db | 5432 |

Dentro do contêiner, `localhost` significa o próprio contêiner Java, não o PostgreSQL. O Compose resolve `db` pelo nome do serviço em sua rede privada. Não altere a URL interna ao trocar a porta externa.

## 13.3. Como acessar o banco e praticar SQL

### Terminal PostgreSQL (sem instalar psql localmente)

```sh
docker compose exec db psql -U postgres -d vetcare
```

Dentro do psql:

```sql
\dt
\d animal
\d internacao
SELECT * FROM animal ORDER BY codigo;
SELECT * FROM baia ORDER BY codigo;
SELECT * FROM internacao ORDER BY codigo;
SELECT * FROM procedimento_realizado ORDER BY codigo;
\q
```

Em um volume recém-criado, são esperadas 4, 4, 2 e 2 linhas, respectivamente. Os comandos iniciados por barra invertida são comandos do psql; os SELECT são SQL.

Também é possível executar uma consulta diretamente no terminal:

```sh
docker compose exec db psql -U postgres -d vetcare -c "SELECT * FROM animal;"
```

### pgAdmin ou DBeaver instalado no computador

Adicione uma conexão PostgreSQL com os seguintes dados:

| Campo | Valor padrão |
|---|---|
| Host / endereço | localhost ou 127.0.0.1 |
| Porta | 5433 (ou `VETCARE_DB_PORT`) |
| Banco / Maintenance database | vetcare |
| Usuário | postgres |
| Senha | valor de `VETCARE_DB_PASSWORD` em `.env` |

O pgAdmin não precisa estar em um contêiner. Abra o Query Tool e execute consultas, ALTER TABLE, etc. O banco acessado pela IDE, pgAdmin e aplicação em Docker é o mesmo, desde que todos apontem para este ambiente.

### Cuidados durante a defesa

Evite alterar diretamente `ocupada`, `status` e as chaves estrangeiras por SQL sem compreender as regras dos DAOs. Os comandos manuais podem contornar validações do Java e deixar a base inconsistente. Use uma cópia descartável para experimentar.

## 13.4. Alterações de código e banco (OS evolutiva)

O Docker não muda o roteiro de desenvolvimento da seção 8. Continue modificando banco, modelo, DAO e menu. Por exemplo, para a OS de adicionar peso ao animal:

1. Crie na raiz `migracao_peso.sql` com o SQL abaixo.
2. Aplique a migração ao banco existente.
3. Atualize `Animal.java`, `AnimalDAO.java`, `InternacaoDAO.java` e `MenuAnimais.java`, conforme a OS 1 do manual.
4. Atualize também `script_banco.sql` para que instalações novas já contenham a coluna. Não execute o script integral novamente em uma base existente.
5. Recompile e teste: na IDE use `compilar.sh`/`.bat`; em Docker use `docker compose run --rm --build app`.

```sql
ALTER TABLE animal ADD COLUMN peso_kg NUMERIC(6,2);
```

Aplique a migração (o arquivo não deve conter BEGIN/COMMIT, pois `-1` já controla a transação):

```sh
docker compose cp migracao_peso.sql db:/tmp/migracao_peso.sql
docker compose exec db psql -U postgres -d vetcare -v ON_ERROR_STOP=1 -1 -f /tmp/migracao_peso.sql
```

Confira a estrutura:

```sh
docker compose exec db psql -U postgres -d vetcare -c '\d animal'
```

**Ponto central:** o script montado em `/docker-entrypoint-initdb.d/` só é executado na inicialização de um volume vazio. Editar `script_banco.sql`, reiniciar ou reconstruir a imagem Java não altera tabelas existentes. Para isso, use uma migração `ALTER TABLE`, etc. Faça backup antes de alterar uma base que deseja conservar.

Para estudar uma alteração, use um projeto de teste separado (seção 13.6) e preserve o projeto original exigido pelo professor. A migração de peso é um exemplo, não foi aplicada ao esquema oficial entregue.

## 13.5. Persistência, backup e manutenção

| Comando | Efeito |
|---|---|
| `docker compose ps` | Lista os serviços e estado de saúde |
| `docker compose logs -f db` | Acompanha o log do PostgreSQL; Ctrl+C sai do log |
| `docker compose stop` | Para contêineres, mantendo-os e os dados |
| `docker compose up -d --wait db` | Inicia/recria o banco usando o volume existente |
| `docker compose down` | Remove contêineres e rede, mantém volume |
| `docker compose down -v` | Remove o volume e apaga todos os registros desse ambiente |

**Não use `down -v` como comando de rotina.** Ele é útil apenas para reiniciar uma base descartável a partir do script inicial. As tabelas e dados ficam no volume nomeado `vetcare_dados`, com prefixo do nome do projeto Compose. O contêiner Java pode ser removido sem afetar esse volume.

### Fazer backup do PostgreSQL

```sh
docker compose exec db pg_dump -U postgres -d vetcare -Fc -f /tmp/vetcare.dump
docker compose cp db:/tmp/vetcare.dump ./vetcare.dump
```

Esse backup fica no computador, fora do contêiner, e pode ser conservado após `down`. Não compartilhe backups contendo informações reais. Para restaurar em uma base de testes, com o app fechado:

```sh
docker compose cp vetcare.dump db:/tmp/vetcare.dump
docker compose exec db pg_restore -U postgres -d vetcare --clean --if-exists --single-transaction /tmp/vetcare.dump
```

O restore substitui os objetos que constam no backup; tabelas extras não presentes nele não são removidas. Para uma restauração limpa, use uma base descartável. Faça backup do destino antes e não execute em uma base importante sem verificar o arquivo.

### Alterar senha depois da primeira execução

Editar `.env` não altera a senha já armazenada no PostgreSQL. Entre no psql, execute `\password postgres` e digite a nova senha duas vezes. Saia com `\q`, atualize `.env` e, se usar o modo A, `banco.properties`. Recrie o serviço com `docker compose up -d --wait db`. Se o banco for descartável, pode reinicializar o volume, mas isso apaga os dados.

## 13.6. Testes, laboratório e diagnóstico

O build da imagem executa `TesteModelo` automaticamente. Para rodar `TesteBanco`, que modifica registros e exige a carga inicial, use um ambiente separado. Primeiro encerre o ambiente principal (sem `-v`) para liberar a porta 5433. O prefixo `vetcare-teste` deve ser novo ou ter um volume vazio.

```sh
docker compose down
docker compose -p vetcare-teste up -d --wait db
docker compose -p vetcare-teste run --rm --build app java -Duser.timezone=America/Sao_Paulo -cp 'VetCare.jar:lib/*:build/testes' TesteBanco
```

O teste deve imprimir `Testes de integração concluídos.`. Depois, se não precisar dos dados de teste, remova **somente** o projeto descartável e reinicie o principal:

```sh
docker compose -p vetcare-teste down -v
docker compose up -d --wait db
```

### Preparar uma máquina sem internet

Em uma máquina conectada, baixe as imagens e construa o Java:

```sh
docker compose pull db
docker compose build app
docker image save -o vetcare-imagens.tar postgres:17 vetcare-app:local
```

Na máquina de destino, com Docker instalado, copie o projeto e o TAR, confirme que a arquitetura é compatível e execute `docker image load -i vetcare-imagens.tar`. Configure `.env`, suba o banco e use `docker compose run --rm app` sem `--build`. O arquivo TAR não inclui os dados do banco. Para alterar e reconstruir o código offline, prefira o modo A com JDK e driver já instalados; o build pode precisar baixar dependências. Confirme se Docker será permitido no laboratório.

### Problemas comuns

| Erro | O que verificar |
|---|---|
| Docker daemon indisponível | Inicie Docker Desktop/Engine e confira `docker info` |
| `port is already allocated` | Mude `VETCARE_DB_PORT` em `.env` e a porta local no properties |
| `password authentication failed` | Confira senha; editar `.env` não muda uma base já criada |
| `relation ... does not exist` | Confira logs de inicialização e migrações; não repita CREATE às cegas |
| `No suitable driver` no modo A | Driver na pasta lib e classpath da IDE |
| Falha ao baixar imagem ou JDBC | Confira internet, proxy e acesso ao Maven Central |

## 13.7. Arquivos novos e mudanças no Java

| Arquivo | Função |
|---|---|
| `compose.yaml` | Define db, app, rede, volume, portas e healthcheck |
| `Dockerfile` | Compila fontes e testes e prepara a imagem Java |
| `.env.example` | Modelo para configurar a senha e a porta |
| `.dockerignore` | Exclui arquivos locais, credenciais e artefatos do contexto de build |
| `.gitignore` | Evita versionar senha, builds e backups |
| `DOCKER.md` | Este roteiro, em texto editável |

Escolhi PostgreSQL 17 para manter o caminho de dados `/var/lib/postgresql/data`, Java 17 para compatibilidade com o projeto e JDBC 42.7.15, fixado no Dockerfile. A imagem Java contém JDK para possibilitar compilação e testes no contêiner. Não há Maven/Gradle no projeto. O perfil `app` evita que o console seja iniciado em segundo plano no `up` padrão. Ao chamar `docker compose run app`, o perfil é ativado automaticamente.

Em `src/vetcare/dao/Conexao.java`, as variáveis de ambiente têm prioridade sobre o arquivo local:

```java
String url = System.getenv("VETCARE_DB_URL");
String usuario = System.getenv("VETCARE_DB_USER");
String senha = System.getenv("VETCARE_DB_PASSWORD");
```

Se qualquer variável estiver ausente, a classe lê `banco.properties` para preencher os campos faltantes. Se todas estiverem presentes, o arquivo é dispensável. O Compose fornece as três ao serviço `app`, sem copiar senhas para a imagem. O método continua retornando `DriverManager.getConnection(url, usuario, senha)` e os DAOs continuam fechando os recursos com try-with-resources. `Main.java` recebeu apenas uma atualização da mensagem de diagnóstico. Não houve mudança nas tabelas nem nas regras de negócio.

**Validação:** compilação Java 17 e 20 verificações de modelo aprovadas nesta revisão. O YAML foi analisado estruturalmente, mas Docker/Compose e PostgreSQL não estavam disponíveis no ambiente de preparação. Portanto, a construção real da imagem, o download do driver e os testes de integração devem ser validados na sua máquina.

### Referências

- Docker Compose: https://docs.docker.com/compose/
- Docker com PostgreSQL: https://docs.docker.com/guides/postgresql/immediate-setup-and-data-persistence/
- pgJDBC: https://jdbc.postgresql.org/
