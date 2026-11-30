# 💾 Pokédex Full Stack — React + Spring Boot + MongoDB

Atividade 04 da disciplina **Desenvolvimento e Integração de Aplicações Web** (PUC Minas).

A Pokédex da [Atividade 03](frontend/README.md) deixou de ler o arquivo `pokedex-data.json` e passou a consumir uma **API REST em Spring Boot**, que guarda os dados no **MongoDB**. Os dados vêm do [`Script_Pokedex.sql`](Script_Pokedex.sql), convertidos para o modelo de documentos.

```text
Script_Pokedex.sql ──► MongoDB ──► Spring Boot REST API ──► React + Vite
```

## 👥 Integrantes

- Rafael Abi-Saber Cardoso
- _Nome do(a) colega de dupla_

## 🛠️ Tecnologias

| Camada | Tecnologias |
| --- | --- |
| Frontend | React 19, Vite |
| Backend | Java 17, Spring Boot 3.5, Spring Web, Spring Data MongoDB, Bean Validation |
| Banco | MongoDB (Atlas ou local) |

## 📁 Estrutura

```text
pokedex/
├── frontend/                 # Pokédex React + Vite (Atividade 03 integrada à API)
│   ├── src/
│   │   ├── services/api.js   # Chamadas à API REST (fetch)
│   │   ├── components/       # Componentes (inclui PokemonForm para cadastro/edição)
│   │   ├── e2e/              # Teste ponta a ponta com a API real
│   │   └── ...
│   ├── .env.example
│   └── package.json
├── backend/                  # API REST Spring Boot
│   ├── src/main/java/br/pucminas/pokedex/
│   │   ├── controller/       # PokemonController, TypeController, TrainerController
│   │   ├── service/          # Regras de negócio
│   │   ├── repository/       # Interfaces MongoRepository
│   │   ├── model/            # Documentos: Pokemon, PokemonType, Trainer
│   │   ├── seed/             # Leitura do Script_Pokedex.sql e carga inicial do MongoDB
│   │   ├── config/           # CORS
│   │   └── exception/        # Tratamento de erros (JSON padronizado)
│   ├── src/main/resources/application.properties
│   ├── .env.example
│   └── pom.xml
├── .github/workflows/ci.yml  # CI: MongoDB + testes do backend + teste ponta a ponta
├── Script_Pokedex.sql        # Fonte dos dados
└── README.md
```

## 🗄️ Modelagem no MongoDB

O script SQL tem 5 tabelas (`Pokemon`, `Types`, `Rel_Pokemon_Type`, `Trainers`, `Rel_Trainer_Pokemon`). No MongoDB elas viraram **3 coleções**:

**`pokemons`**: os tipos ficam **embutidos** no documento (pelo nome), porque sempre são lidos junto com o Pokémon. Assim a tabela `Rel_Pokemon_Type` deixa de ser necessária. O número da Pokédex é o `_id`.

```json
{
  "_id": 25,
  "name": "Pikachu",
  "hp": 35,
  "attack": 55,
  "defense": 30,
  "specialAttack": 50,
  "specialDefense": 40,
  "speed": 90,
  "types": ["Electric"]
}
```

**`types`**: lista de tipos válidos, usada no filtro do frontend e para validar cadastros/edições.

```json
{ "_id": 5, "name": "Electric" }
```

**`trainers`**: a relação com os Pokémon é feita **por referência** (`pokemonIds` guarda os `_id` da coleção `pokemons`), já que o mesmo Pokémon pode aparecer em vários treinadores e pode ser editado/excluído. Os Pokémon repetidos de um treinador no script são mantidos.

```json
{ "_id": 1, "name": "Ash", "badges": 9, "pokemonIds": [25, 3, 6, 9, 131, 143] }
```

### Carga dos dados (Script_Pokedex.sql → MongoDB)

Não é preciso importar nada na mão. Ao iniciar, o backend (`seed/DatabaseSeeder.java`):

1. lê o `Script_Pokedex.sql` (o Maven copia o arquivo da raiz do repositório para o classpath);
2. interpreta os comandos `INSERT INTO` (`seed/SqlScriptParser.java`);
3. junta as tabelas de relacionamento e monta os documentos (`seed/PokedexSeedData.java`);
4. grava as coleções `pokemons` (151), `types` (18) e `trainers` (12).

A carga só acontece se a coleção estiver **vazia**, para que os cadastros, edições e exclusões feitos pela aplicação não se percam ao reiniciar. Para voltar aos dados originais do script, inicie o backend com `SEED_RESET=true`.

## ✅ Pré-requisitos

- **JDK 17** ou superior (`java -version`). Maven não é necessário: o projeto usa o Maven Wrapper (`mvnw`).
- **Node.js 20.19+** ou **22.12+** (`node -v`).
- Um banco **MongoDB**: Atlas (recomendado) ou local na porta 27017.

## 🔐 Configuração do MongoDB

As credenciais **não ficam no código**. O backend lê a connection string da variável de ambiente `MONGODB_URI`, ou do arquivo `backend/.env`, que está no `.gitignore`.

### Opção 1: MongoDB Atlas (recomendado)

1. Crie uma conta em <https://www.mongodb.com/cloud/atlas> e um cluster gratuito (**M0**).
2. Em **Database Access**, crie um usuário de banco com senha.
3. Em **Network Access**, adicione o seu IP (ou `0.0.0.0/0` só para testes).
4. Em **Database → Connect → Drivers**, copie a connection string (`mongodb+srv://...`).
5. Crie o arquivo `backend/.env` a partir do exemplo:

   ```bash
   cd backend
   cp .env.example .env        # Windows (PowerShell): copy .env.example .env
   ```

6. Edite o `.env` com a sua connection string:

   ```properties
   MONGODB_URI=mongodb+srv://USUARIO:SENHA@SEU-CLUSTER.mongodb.net/?retryWrites=true&w=majority
   MONGODB_DATABASE=pokedex
   ```

   > Se a senha tiver caracteres especiais (`@`, `:`, `/`, `#`...), use a versão codificada para URL (ex.: `@` → `%40`).

O banco `pokedex` e as coleções são criados automaticamente na primeira execução.

### Opção 2: MongoDB local

Com o MongoDB instalado e rodando em `localhost:27017`, não é preciso configurar nada. Esse é o valor padrão quando `MONGODB_URI` não é definido.

### Variáveis disponíveis

| Variável | Padrão | Descrição |
| --- | --- | --- |
| `MONGODB_URI` | `mongodb://localhost:27017/pokedex` | Connection string do MongoDB |
| `MONGODB_DATABASE` | `pokedex` | Nome do banco |
| `SEED_RESET` | `false` | `true` apaga as coleções e recarrega o `Script_Pokedex.sql` |
| `PORT` | `8080` | Porta da API |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,...` | Origens liberadas para o frontend |

## ▶️ Como executar

Abra **dois terminais**, um para o backend e outro para o frontend.

### 1. Backend (Spring Boot)

```bash
cd backend
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

Na primeira execução, o log mostra a carga dos dados:

```text
Coleção types populada com 18 tipos
Coleção pokemons populada com 151 Pokémon
Coleção trainers populada com 12 treinadores
```

A API fica em <http://localhost:8080/api/pokemons>.

> Também dá para rodar pela IDE (IntelliJ / VS Code), executando a classe `PokedexApiApplication`. Nesse caso, defina `MONGODB_URI` nas variáveis de ambiente da configuração de execução ou mantenha o `backend/.env` e use `backend/` como diretório de trabalho.

### 2. Frontend (React + Vite)

```bash
cd frontend
npm install
npm run dev
```

Abra <http://localhost:5173>. Por padrão o frontend chama `http://localhost:8080/api`. Para mudar, crie `frontend/.env` a partir do `frontend/.env.example` e ajuste `VITE_API_URL`.

## 🧪 Testes

| Teste | O que cobre | Como rodar |
| --- | --- | --- |
| `PokedexSeedDataTest` | Conversão do `Script_Pokedex.sql` para documentos (151 Pokémon, 18 tipos, 12 treinadores, relações, `Farfetch'd`). Não precisa de banco. | `cd backend && ./mvnw test` |
| `PokedexApiIntegrationTest` | Todos os endpoints com MongoDB real: listagem, busca por ID/nome/tipo, cadastro, edição, exclusão, erros 400/404/409 e CORS. Usa o banco `pokedex_test`. | Roda junto com `./mvnw test` quando a variável `MONGODB_URI` está definida |
| `frontend/src/e2e` | A interface React usando a API real: pesquisa, filtro, detalhes, treinadores, cadastro, edição e exclusão pela tela. | Com o backend rodando: `cd frontend && npm run test:e2e` |

O **GitHub Actions** (`.github/workflows/ci.yml`) roda tudo a cada push: sobe um MongoDB, executa os testes do backend, inicia a API (carregando o `Script_Pokedex.sql`), testa os endpoints com `curl`, faz lint e build do frontend e roda o teste ponta a ponta.

## 🌐 API REST

Base: `http://localhost:8080/api`

### Pokémon

| Método | Endpoint | Descrição | Respostas |
| --- | --- | --- | --- |
| GET | `/pokemons` | Lista todos os Pokémon (ordenados pelo ID) | 200 |
| GET | `/pokemons?name=char` | 🏆 Busca por nome (parcial, ignora maiúsculas) | 200 |
| GET | `/pokemons?type=Fire` | 🏆 Consulta por tipo | 200 |
| GET | `/pokemons?name=char&type=Fire` | Filtros combinados | 200 |
| GET | `/pokemons/{id}` | Busca um Pokémon pelo ID | 200, 404 |
| POST | `/pokemons` | Cadastra um Pokémon | 201, 400, 409 |
| PUT | `/pokemons/{id}` | Atualiza um Pokémon | 200, 400, 404, 409 |
| DELETE | `/pokemons/{id}` | Remove o Pokémon (e o retira dos treinadores) | 204, 404 |

### Tipos e treinadores

| Método | Endpoint | Descrição |
| --- | --- | --- |
| GET | `/types` | Lista os tipos |
| GET | `/trainers` | 🏆 Lista os treinadores (persistidos no MongoDB) |
| GET | `/trainers/{id}` | Busca um treinador |
| GET | `/trainers/{id}/pokemons` | 🏆 Pokémon do treinador (resolve a relação) |

### Exemplo de cadastro

`POST /api/pokemons`

```json
{
  "name": "Testemon",
  "hp": 50,
  "attack": 60,
  "defense": 70,
  "specialAttack": 80,
  "specialDefense": 90,
  "speed": 100,
  "types": ["Fire", "Flying"]
}
```

- `id` é opcional. Sem ele, a API usa o próximo número livre da Pokédex (152, 153...).
- Atributos entre **1 e 255**, de **1 a 2 tipos** existentes na coleção `types` (maiúsculas/minúsculas são normalizadas: `"fire"` vira `"Fire"`).
- Nome obrigatório e único. ID ou nome repetido retorna **409**.

### Formato dos erros

```json
{
  "timestamp": "2026-11-30T13:00:00Z",
  "status": 400,
  "error": "Bad Request",
  "message": "Dados inválidos",
  "fields": { "hp": "HP deve ser entre 1 e 255" }
}
```

### Testando com Postman / Insomnia / Thunder Client / curl

```bash
curl http://localhost:8080/api/pokemons/25
curl "http://localhost:8080/api/pokemons?type=Electric"
curl -X POST http://localhost:8080/api/pokemons -H "Content-Type: application/json" \
  -d '{"name":"Testemon","hp":50,"attack":60,"defense":70,"specialAttack":80,"specialDefense":90,"speed":100,"types":["Fire"]}'
curl -X PUT http://localhost:8080/api/pokemons/152 -H "Content-Type: application/json" \
  -d '{"name":"Testemon","hp":99,"attack":60,"defense":70,"specialAttack":80,"specialDefense":90,"speed":100,"types":["Fire","Flying"]}'
curl -X DELETE http://localhost:8080/api/pokemons/152
```

## ⚛️ Frontend: o que mudou em relação à Atividade 03

- `src/data/pokedex-data.json` foi **removido**. Pokémon, tipos e treinadores vêm da API (`src/services/api.js`).
- Continuam funcionando: 🔎 pesquisa por nome/ID, 🧬 filtro por tipo, 📄 modal de detalhes, 📊 barras de atributos, 🧑‍🚀 aba de treinadores, 🌙 dark mode e o layout responsivo.
- ➕ **Cadastrar**: botão **Novo Pokémon** abre um formulário com nº (opcional), nome, tipos (até 2) e os 6 atributos.
- ✏️ **Editar**: botão **Editar** no modal de detalhes abre o mesmo formulário preenchido.
- 🗑️ **Excluir**: botão **Excluir** no modal de detalhes, com confirmação.
- Validação no formulário e exibição dos erros devolvidos pela API (ex.: nome repetido).
- Tela de carregamento e mensagem de erro com **Tentar novamente** quando o backend está fora do ar.

## 🏆 Desafios opcionais implementados

- [x] Consultas de Pokémon por tipo (`GET /api/pokemons?type=`)
- [x] Persistência dos treinadores no MongoDB (coleção `trainers`)
- [x] Relação entre treinadores e Pokémon (`pokemonIds` + `GET /api/trainers/{id}/pokemons`; a exclusão de um Pokémon o retira dos treinadores)
- [x] Busca por nome através da API (`GET /api/pokemons?name=`)
