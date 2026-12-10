# VetCare — Sistema de Internação Veterinária

Projeto Java 17+, console, JDBC e PostgreSQL. O esquema das quatro tabelas segue o enunciado. Não exige Maven, Gradle, frameworks ou IDE específica.

## Início rápido com Docker (opcional)

Com Docker e Compose v2 instalados e em execução, na pasta do projeto:

- Linux/macOS: `cp .env.example .env`; Windows PowerShell: `Copy-Item .env.example .env`.
- Edite a senha em `.env` (não compartilhe esse arquivo).
- `docker compose up -d --wait db` cria o PostgreSQL e importa a carga inicial se o volume estiver vazio.
- `docker compose run --rm --build app` compila e executa o console Java, baixando o driver durante o primeiro build.
- `docker compose down` encerra o ambiente sem apagar os registros.

Para editar e executar Java pela IDE, pode subir apenas o banco: configure `banco.properties` com URL `jdbc:postgresql://localhost:5433/vetcare`, usuário `postgres` e a senha de `.env`. Nesse modo, ainda precisa do JDK e do driver local.

## Início rápido sem Docker

1. Extraia o ZIP inteiro em uma pasta. Instale o JDK 17 ou superior e o PostgreSQL. O pgAdmin é opcional.
2. Crie um banco vazio chamado `vetcare`. Conecte-se a ele e execute `script_banco.sql` inteiro, uma única vez.
3. Baixe o driver JDBC em <https://jdbc.postgresql.org/download/> e coloque o arquivo `postgresql-42.x.x.jar` na pasta `lib` (substitua `42.x.x` pela versão real). O driver não está incluído no pacote.
4. Edite `banco.properties`: URL, usuário e senha reais do PostgreSQL. Execute a partir da pasta do projeto.
5. Windows: `executar.bat`. Linux/macOS: `sh executar.sh`. O `VetCare.jar` já vem compilado.
6. Depois de alterar qualquer `.java`, execute `compilar.bat` ou `sh compilar.sh` e então execute novamente o programa.


## Testes

- `testes/TesteModelo.java`: 20 verificações de domínio e de entrada, executadas com sucesso.
- `testes/TesteBanco.java`: roteiro automatizado de integração real com PostgreSQL, inclusive rollback induzido. Foi compilado, mas não executado neste ambiente. Use um banco descartável recém-criado com a carga inicial; altera dados e cria temporariamente uma restrição de teste.

## Organização

`src/vetcare/modelo` (entidades, enums e interface); `src/vetcare/dao` (JDBC e SQL); `src/vetcare/console` (menus e validação); `src/vetcare/Main.java` (entrada do programa); `script_banco.sql` (DDL e carga); `banco.properties` (conexão).

