# File to JSON API

API REST que processa arquivos de pedidos em formato fixed-width e retorna dados normalizados em JSON.

## Índice

- [Sobre o Projeto](#sobre-o-projeto)
- [Tecnologias](#tecnologias)
- [Pré-requisitos](#pre-requisitos)
- [Instalação](#instalacao)
- [Testes](#testes)
- [Banco de Dados H2](#banco-de-dados-h2)
- [Swagger](#swagger)
- [Arquitetura](#arquitetura)

## Sobre o Projeto
Esta aplicação processa arquivos de texto em formato fixed-width contendo informações de pedidos (usuarios, produtos, valores e datas) e oferece uma API para:
- **Upload e processamento** de arquivos
- **Consulta de pedidos** por ID
- **Busca de pedidos** por intervalo de datas
- **Armazenamento** em banco de dados H2
- **Normalização** e agregação automática dos dados

### Fluxo de Funcionamento

```
Arquivo Fixed-Width -> Parser -> Validação -> Banco de Dados -> Retorno da API
```

## Tecnologias

- **Java 17**
- **Spring Boot 3.4.12**
- **Spring Data JPA**
- **H2 Database**
- **Maven**
- **Docker**

## Pre-requisitos

- Java 17
- Maven 4.0.0
- Docker e Docker Compose

## Instalacao

A aplicação estará disponível em: `http://localhost:8080`

### Opção 1: Executar com Docker

#### Com Docker Compose:
```bash
docker compose up           # Sobe a aplicação
docker-compose logs -f      # Acompanha os logs
docker-compose down         # Para tudo
```

#### Com Make:
```bash
make docker-build           # Cria a imagem
make docker-run             # Roda o container
```

### Opção 2: Executar com Make

```bash
make build          # Compila o projeto sem rodar testes
make run            # Sobe a aplicação
make test           # Roda todos os testes
make clean          # Remove arquivos compilados
make jar            # Gera o JAR pra deploy
make run-jar        # Executa o JAR que você gerou
make install        # Instala as dependências
make coverage       # Gera relatório de coverage

```

## Testes

### Executar Todos os Testes

```bash
 ./mvnw clean test  
```

## Banco de Dados H2
Optei pelo H2 como banco de dados por motivos de praticidade, primeiro a simplicidade, não precisa instalar nada, não tem configuração complicada, o que é otimo para desenvolvimento e testes. Isso me permitiu focar mais na regra de negócio do que em setup de infra.
Outro ponto é a portabilidade como o H2 roda direto com Java, qualquer pessoa pode baixar o projeto e executar sem precisar configurar PostgreSQL, MySQL ou qualquer outro banco, isso facilita muito na hora de rodar o projeto.
Por fim, o console web integrado é bem útil. Da pra visualizar os dados direto pelo navegador sem precisar instalar um client externo como o DBeaver por exemplo.

A aplicação usa banco H2 em memória. Para acessar o console:

1. Acesse: `http://localhost:8080/h2-console`
2. Configure:
    - **JDBC URL**: `jdbc:h2:mem:filedb`
    - **User Name**: `user`
    - **Password**: `123`


## Swagger

Documentação via Swagger acesse:
- **Swagger UI**: http://localhost:8080/swagger-ui.html

O Swagger permite testar os endpoints diretamente no navegador.

## Arquitetura

Este projeto utiliza uma arquitetura em camadas por ser simples, organizada e ideal para o escopo da aplicação, a separação entre Controller, Service, Repository e Parser deixa claro a função de cada parte do sistema.
o Controller trata requisições HTTP, o Service concentra a regra de negócio, o Repository acessa os dados e o Parser converte arquivos fixed-width.
Essa estrutura facilita testes, manutenção e futuras evoluções, evitando complexidade desnecessária em um domínio relativamente simples.

#### Estrutura 
```
com.charlles.file_to_json
 controller/        # Endpoints REST
 service/           # Regra de negócio
 repository/        # Acesso a dados (JPA)
 parser/            # Processamento de arquivos
 dto/               # Objetos de transferência
 entity/            # Entidade JPA
 exception/         # Tratamento de erros
```

## Coverage
Foi utilizada a biblioteca JaCoCo

### Gerar Relatório Coverage

Execute os testes com coverage:
```bash
./mvnw clean test
```

### Visualizar Relatório

Abra o arquivo HTML gerado em `target/site/jacoco/index.html`

Ou pelo terminal:

**Windows:**
```bash
start target/site/jacoco/index.html
```

**Mac/Linux:**
```bash
open target/site/jacoco/index.html
```
