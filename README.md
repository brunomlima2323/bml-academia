# BML Academias — Sistema de Gestão de Academia

Aplicação web para a academia montar os treinos dos alunos e para o aluno executá-los pelo celular.

- **Administrador:** cadastra alunos, exercícios (com GIF demonstrativo) e modelos de treino; entrega
  cópias dos modelos para cada aluno e personaliza a cópia; acompanha os indicadores no painel.
- **Aluno:** vê o treino do dia, marca os exercícios feitos, finaliza o treino e acompanha o histórico
  e o progresso.

---

## Sumário

1. [Tecnologias](#tecnologias)
2. [Como executar](#como-executar)
3. [Perfis de execução e variáveis de ambiente](#perfis-de-execução-e-variáveis-de-ambiente)
4. [Funcionalidades](#funcionalidades)
5. [Regras de negócio](#regras-de-negócio)
6. [Arquitetura](#arquitetura)
7. [Modelo de dados](#modelo-de-dados)
8. [Rotas](#rotas)
9. [Testes](#testes)
10. [Segurança](#segurança)
11. [Solução de problemas](#solução-de-problemas)
12. [Limitações conhecidas](#limitações-conhecidas)

---

## Tecnologias

| Camada         | Tecnologia                                             |
|----------------|--------------------------------------------------------|
| Linguagem      | Java 21                                                |
| Framework      | Spring Boot 3.5 (Web, Data JPA, Security, Validation)  |
| Telas          | Thymeleaf (renderização no servidor) + Bootstrap 5 e Bootstrap Icons (WebJars) |
| Banco de dados | H2 em modo arquivo (`./data/bml-academia.mv.db`)       |
| Build          | Maven                                                  |
| Testes         | JUnit 5, Mockito, Spring Boot Test, Spring Security Test |

Não há SPA, Docker, banco externo, Lombok, MapStruct nem Flyway. O JavaScript é mínimo: só o do Bootstrap
e um script pequeno nas telas do administrador.

---

## Como executar

**Pré-requisitos:** JDK 21 e Maven 3.6.3 ou mais novo. Confira com `java -version` e `mvn -version`
(o Maven precisa estar usando o Java 21).

Na pasta do projeto:

```bash
mvn spring-boot:run
```

Acesse **http://localhost:8080**. Sem nenhuma configuração, a aplicação sobe no perfil `dev`, com dados de
demonstração:

| Perfil    | Usuário     | Senha          |
|-----------|-------------|----------------|
| ADMIN     | `admin`     | `admin123`     |
| INSTRUTOR | `instrutor` | `instrutor123` |
| ALUNO     | `aluno`     | `aluno123`     |

> Essas senhas existem **somente** nos perfis `dev` e `test`. No perfil `prod` o sistema começa vazio e a
> senha do administrador é definida por você (veja abaixo).

Para gerar o pacote e executá-lo sem o Maven:

```bash
mvn clean package
java -jar target/bml-academia-0.0.1-SNAPSHOT.jar
```

O arquivo do banco é criado na pasta `data/`, relativa à pasta onde a aplicação foi iniciada. Para começar
do zero em desenvolvimento, pare a aplicação e apague a pasta `data/`.

---

## Perfis de execução e variáveis de ambiente

| Perfil | Quando usar | O que muda |
|--------|-------------|------------|
| `dev` (padrão) | Desenvolvimento local | Dados de demonstração, console do H2 em `/h2-console` (só ADMIN), SQL no log, templates sem cache, banco com `AUTO_SERVER=TRUE` |
| `test` | Automático nos testes | Banco em memória, recriado a cada execução |
| `prod` | Uso real na academia | Sem dados de demonstração, sem console do H2, templates em cache, senhas vindas de variáveis de ambiente |

Ative o perfil com a variável `SPRING_PROFILES_ACTIVE`:

```bash
SPRING_PROFILES_ACTIVE=prod BML_ADMIN_SENHA_INICIAL='uma-senha-forte' java -jar target/bml-academia-0.0.1-SNAPSHOT.jar
```

Variáveis do perfil `prod`:

| Variável | Obrigatória | Descrição |
|----------|-------------|-----------|
| `BML_ADMIN_SENHA_INICIAL` | Na primeira execução | Senha do usuário `admin` quando ele ainda não existe (mínimo de 8 caracteres). Sem ela, a aplicação não sobe. Depois que o admin existe, pode ser removida. |
| `BML_DB_ARQUIVO` | Não | Caminho do arquivo do banco, sem extensão. Padrão: `./data/bml-academia`. |
| `BML_DB_SENHA` | Recomendada | Senha do banco H2. Um banco novo é criado com ela, que depois precisa ser sempre a mesma. |
| `BML_COOKIE_SEGURO` | Não | `true` quando o sistema estiver atrás de HTTPS (o cookie de sessão passa a trafegar só por HTTPS). |

> **Atenção:** o Spring Boot dá prioridade às variáveis de ambiente sobre os arquivos `.properties`.
> Uma variável `SPRING_DATASOURCE_URL` esquecida no terminal (de outro projeto, por exemplo) faz a aplicação
> tentar outro banco. Veja [Solução de problemas](#solução-de-problemas).

---

## Funcionalidades

### Perfis

| Perfil | Área | O que faz |
|--------|------|-----------|
| **Administrador** | `/admin` | Tudo da área da equipe, inclusive a tela **Equipe** (cadastra outros administradores e instrutores). |
| **Instrutor** | `/admin` | Tudo da área da equipe, **exceto** a tela Equipe: cadastra alunos, exercícios, modelos e monta os treinos dos alunos. |
| **Aluno** | `/aluno` | Só a própria área: treino de hoje, progresso e a própria senha. |

### Área da equipe (`/admin`) — administrador e instrutor

- **Dashboard:** alunos ativos e inativos, exercícios (e quantos estão sem GIF próprio), modelos ativos,
  **treinos concluídos hoje** e nos últimos 7 dias, alunos sem treino, matrículas recentes e modelos mais usados.
- **Alunos:** cadastro (CPF opcional), edição, busca e filtro, ativação e desativação, redefinição de senha.
- **Alterar minha senha:** no menu do usuário (canto superior direito), pedindo a senha atual.
- **Exercícios:** catálogo com grupo muscular, tipo, instruções e GIF demonstrativo (caminho `/images/...`
  ou URL http/https). Sem GIF, é exibida uma imagem padrão.
- **Modelos de treino:** biblioteca da academia (A, B, C...) com os exercícios, séries, repetições, carga
  sugerida, descanso e observações, em ordem.
- **Treinos do aluno:** o admin entrega um modelo ao aluno; o sistema cria uma **cópia** só dele, que pode
  ser personalizada sem afetar o modelo nem os outros alunos. A ordem da sequência pode ser alterada.
- **Equipe (só administrador):** cadastro de administradores e instrutores (nome, usuário, perfil e senha),
  edição, ativação e desativação e redefinição de senha. Ninguém desativa a si mesmo nem muda o próprio
  perfil, o que garante que sempre reste um administrador ativo.

### Aluno (`/aluno`) — pensado para celular

- **Início:** saudação, card do **treino de hoje** (com progresso, se já começou), atalho para o progresso e
  a sequência de treinos.
- **Treino de hoje:** exercícios com GIF, séries × repetições, carga, descanso, observações do instrutor e
  "Como executar". Cada exercício é marcado (ou desmarcado) como feito. Ao final, **Finalizar treino**.
- **Ajustar minha carga:** em cada exercício, o aluno altera a própria carga (ou a deixa em branco). Muda só a
  cópia do treino dele, nunca o modelo nem os outros alunos. Se o exercício já foi marcado hoje, o registro do
  dia fica com a nova carga.
- **Consulta:** qualquer treino da sequência pode ser consultado; ali só a carga pode ser ajustada.
- **Progresso:** treinos no total, no mês, semanas seguidas com treino, gráfico de treinos por semana
  (últimas 8 semanas) e histórico paginado. Cada treino finalizado tem uma tela de detalhe.
- **Alterar minha senha:** ícone de chave no topo da tela, pedindo a senha atual. Se o aluno esquecer a senha,
  o administrador a redefine.

---

## Regras de negócio

### Rodízio de treinos

O treino do dia **não depende do dia da semana**: segue a sequência do aluno (A → B → C → A...).

1. Um treino **em andamento** (algum exercício marcado e ainda não finalizado) continua sendo o treino de hoje.
2. Senão, o treino de hoje é o **seguinte ao último finalizado**, voltando ao primeiro depois do último.
3. Sem histórico (ou se o último finalizado foi removido do aluno), é o **primeiro** da sequência.
4. Treinos **inativos** são pulados. Sem nenhum treino ativo, aparece "Nenhum treino programado".

### Execução

- Marcar o primeiro exercício **inicia** a sessão; desmarcar o último a **descarta** (não fica sessão vazia).
- **Finalizar** exige pelo menos um exercício marcado. A finalização é o que avança o rodízio.
- Cada exercício marcado guarda uma **foto da prescrição** (séries, repetições e carga daquele dia):
  editar o treino depois não altera o histórico.

### Preservação do histórico

- Remover um exercício de um treino, ou um treino do aluno, **não apaga** o histórico: os registros perdem
  apenas o vínculo e continuam com os nomes e a prescrição guardados.
- Um exercício que aparece no histórico de algum aluno **não pode ser excluído** do catálogo.

### Modelos e cópias

- O nome do treino é único entre os modelos e, separadamente, entre os treinos de cada aluno.
- Um modelo pode ser excluído; as cópias dos alunos continuam existindo (só perdem a referência à origem).
- A cópia de um aluno é removida pela tela de treinos do aluno, não pela biblioteca de modelos.

---

## Arquitetura

Aplicação monolítica em camadas, com telas renderizadas no servidor e o padrão Post/Redirect/Get nos formulários.

```
Navegador ──► Controller ──► Service ──► Repository ──► H2
              (telas, PRG)   (regras,      (Spring Data JPA)
                              transações)
                 ▲               │
                 └── DTO/Form ◄──┘  (entidades não saem dos services)
```

```
src/main/java/com/bml/academia
├── config        Ajuste de esquema do banco, administrador inicial (todos os perfis) e dados de demonstração (dev/test)
├── controller    Controllers MVC
│   ├── admin     Telas da equipe (administrador e instrutor)
│   └── aluno     Telas do aluno
├── dto           DTOs de leitura (records) e formulários (Form)
├── entity        Entidades JPA
├── enums         Perfil, Status, GrupoMuscular, TipoExercicio
├── exception     Exceções de negócio e tratamento global (404)
├── mapper        Conversão entidade ⇄ DTO (manual)
├── repository    Repositórios Spring Data
├── security      Spring Security: regras de acesso, login, redirecionamento por perfil
└── service       Regras de negócio

src/main/resources
├── templates
│   ├── admin     Telas do administrador
│   ├── aluno     Telas do aluno (mobile first)
│   ├── error     Páginas 403, 404 e 500
│   └── fragments Layouts e fragmentos reutilizáveis (layout, paginação, mensagens, imagem do exercício...)
├── static        CSS, JS e imagens (GIFs dos exercícios e imagem padrão)
└── application*.properties   Configuração base e por perfil

scripts/          Script SQL de migração usado na adoção dos treinos personalizados (histórico)
```

Decisões principais:

- **Services transacionais** e `spring.jpa.open-in-view=false`: toda leitura de dados acontece dentro dos
  services; os controllers só recebem DTOs.
- **Injeção por construtor** em todas as classes.
- **Aluno identificado pela sessão:** nas telas do aluno o id nunca vem da requisição, sempre do usuário logado.

---

## Modelo de dados

```
Usuario 1──1 Aluno 1──N ProgramacaoTreino N──1 Treino (cópia do aluno) N──1 Treino (modelo, "origem")
                │                                  │
                │                                  1──N Serie N──1 Exercicio
                │
                1──N ExecucaoTreino 1──N ExecucaoExercicio N──1 Exercicio
                         │ N──1 Treino (pode ficar nulo)     │ N──1 Serie (pode ficar nulo)
```

| Entidade | Responsabilidade |
|----------|------------------|
| `Usuario` | Login (usuário, senha com BCrypt, perfil ADMIN/INSTRUTOR/ALUNO, ativo) e nome dos membros da equipe. |
| `Aluno` | Dados pessoais e matrícula. Desativar o aluno desativa o usuário. |
| `Exercicio` | Catálogo: nome, grupo muscular, tipo, instruções e GIF. |
| `Treino` | Modelo (`aluno` nulo) ou cópia de um aluno (`aluno` preenchido, `origem` aponta o modelo). |
| `Serie` | Exercício dentro de um treino: ordem, séries, repetições, carga, descanso, observações. |
| `ProgramacaoTreino` | Posição de um treino (cópia) na sequência do aluno. |
| `ExecucaoTreino` | Uma sessão de treino: início, conclusão (nula enquanto em andamento), total de exercícios e o identificador e nome do treino guardados. |
| `ExecucaoExercicio` | Exercício feito na sessão, com a foto da prescrição. |

As tabelas são criadas e atualizadas automaticamente pelo Hibernate (`ddl-auto=update`). O que o Hibernate
não faz sozinho fica no `AjusteEsquemaBanco`, que roda a cada inicialização e só age quando precisa: em bancos
criados antes do perfil INSTRUTOR, converte a coluna `USUARIO.PERFIL` de ENUM para VARCHAR, sem perder dados.

---

## Rotas

| Rota | Acesso | Descrição |
|------|--------|-----------|
| `/login`, `/logout` | Público | Entrada e saída |
| `/` | Logado | Redireciona para o painel do perfil |
| `/admin` | ADMIN, INSTRUTOR | Dashboard |
| `/admin/alunos/**` | ADMIN, INSTRUTOR | Alunos, senha e treinos do aluno (`/admin/alunos/{id}/treinos`) |
| `/admin/exercicios/**` | ADMIN, INSTRUTOR | Catálogo de exercícios |
| `/admin/treinos/**` | ADMIN, INSTRUTOR | Modelos e cópias, com os exercícios (`/admin/treinos/{id}/series`) |
| `/admin/minha-senha` | ADMIN, INSTRUTOR | Alterar a própria senha |
| `/admin/equipe/**` | ADMIN | Administradores e instrutores |
| `/h2-console` | ADMIN, só no perfil `dev` | Console do banco |
| `/aluno` | ALUNO | Início |
| `/aluno/treino` | ALUNO | Treino de hoje, marcação e finalização |
| `/aluno/treinos/{id}` | ALUNO | Consulta de um treino da sequência |
| `/aluno/progresso` | ALUNO | Progresso e histórico; `/aluno/progresso/{id}` mostra um treino finalizado |
| `/aluno/minha-senha` | ALUNO | Alterar a própria senha |

---

## Testes

```bash
mvn test
```

São 184 testes, rodando num banco H2 em memória (perfil `test`) e sem afetar a pasta `data/`:

- **Unitários (Mockito):** regras dos services (alunos, equipe, exercícios, treinos, séries, entrega de modelos,
  rodízio de treinos, cálculo de progresso, criação do administrador, troca de senha).
- **Integração (MockMvc + banco em memória):** telas do admin, do instrutor e do aluno, tela Equipe,
  autorização por perfil, encerramento de sessão, conversão da coluna de perfil, marcação e finalização de
  treinos, histórico e preservação dos registros.

---

## Segurança

- **Autenticação** por formulário, senhas com **BCrypt**; usuários inativos não entram.
- **Senhas:** cada usuário troca a própria senha informando a senha atual; administrador e instrutor redefinem
  a senha dos alunos, e só o administrador redefine a da equipe. Um aluno nunca altera a senha de outra
  pessoa (as rotas dele não recebem id de usuário).
- **Autorização por perfil:** `/admin/**` para ADMIN e INSTRUTOR, exceto `/admin/equipe/**` (só ADMIN);
  `/aluno/**` só ALUNO. O menu "Equipe" nem aparece para o instrutor.
- **Sessões encerradas na hora:** desativar alguém, mudar seu perfil ou login ou redefinir sua senha derruba
  as sessões abertas dessa pessoa; no próximo clique ela volta ao login com um aviso.
- **CSRF ativo** em todos os formulários; o logout é por POST.
- **Isolamento entre alunos:** o aluno é sempre o usuário logado; treino, exercício ou histórico de outro
  aluno resultam em 404.
- **Aluno desativado** perde o acesso na hora, mesmo com a sessão aberta (403).
- **Sem senha padrão em produção:** o perfil `prod` não cria usuários de demonstração e exige
  `BML_ADMIN_SENHA_INICIAL` para criar o administrador.
- **Console do H2** só no perfil `dev` e só para ADMIN.
- **Proteção contra XSS:** todo conteúdo é exibido com escape (`th:text`); URLs de imagem aceitam apenas
  `/images/...` ou http/https.
- **Páginas de erro** próprias, sem detalhes técnicos.

---

## Solução de problemas

**`Unable to determine Dialect without JDBC metadata`**

O Hibernate não conseguiu se conectar ao banco. A causa real aparece antes, num `Caused by` do log.

**`Driver org.h2.Driver claims to not accept jdbcUrl, jdbc:postgresql://...`**

Há uma variável de ambiente apontando para outro banco. Confira e remova:

```bash
env | grep -i -E "spring|datasource|jdbc"
unset SPRING_DATASOURCE_URL SPRING_DATASOURCE_USERNAME SPRING_DATASOURCE_PASSWORD
```

Apague também a linha `export ...` correspondente do `~/.bashrc` (ou equivalente).

**Linux no Termux (proot): erro de trava de arquivo ou `AUTO_SERVER`**

Rode sem o `AUTO_SERVER` e com a trava em modo arquivo:

```bash
SPRING_DATASOURCE_URL="jdbc:h2:file:./data/bml-academia;FILE_LOCK=FS" mvn spring-boot:run
```

**`Database may be already in use`**

Outra instância da aplicação está usando o arquivo. Pare-a. Se nenhuma estiver rodando, apague
`data/*.lock.db`.

**Perfil `prod` não sobe: "Não existe usuário administrador"**

Defina `BML_ADMIN_SENHA_INICIAL` (mínimo de 8 caracteres) na primeira execução.

---

## Limitações conhecidas

- **Sem limite de tentativas de login:** para uso exposto à internet, recomenda-se um proxy reverso com
  HTTPS e limitação de requisições.
- **Um único administrador** (`admin`).
- **Sessão em andamento esquecida:** se o aluno começar um treino e nunca finalizar, ele continua sendo o
  treino de hoje até ser finalizado (é o comportamento definido pela regra 1 do rodízio).
- **H2 em arquivo** atende a uma academia com um servidor só; para vários servidores ou muito volume,
  o caminho natural é migrar para um banco como PostgreSQL.
