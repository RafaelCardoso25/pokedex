package br.pucminas.pokedex;

import br.pucminas.pokedex.seed.DatabaseSeeder;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Testes de integração da API com um MongoDB real.
 *
 * <p>Rodam somente quando a variável de ambiente {@code MONGODB_URI} está definida (como no
 * GitHub Actions). Usam o banco {@code pokedex_test}, que é apagado e recarregado a partir do
 * Script_Pokedex.sql antes de cada teste.</p>
 */
@SpringBootTest(properties = {
        "spring.data.mongodb.database=pokedex_test",
        "pokedex.seed.reset=true"
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "MONGODB_URI", matches = ".+")
class PokedexApiIntegrationTest {

    private static final String NOVO_POKEMON = """
            {"name":"Testemon","hp":50,"attack":60,"defense":70,
             "specialAttack":80,"specialDefense":90,"speed":100,"types":["fire","Flying"]}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private DatabaseSeeder seeder;

    @BeforeEach
    void recarregarDados() throws Exception {
        seeder.run();
    }

    // ---------- GET ----------

    @Test
    void listaOsPokemonDoScriptSql() throws Exception {
        mvc.perform(get("/api/pokemons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(151)))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Bulbasaur"))
                .andExpect(jsonPath("$[0].specialAttack").value(65))
                .andExpect(jsonPath("$[0].types[0]").value("Grass"))
                .andExpect(jsonPath("$[0].types[1]").value("Poison"))
                .andExpect(jsonPath("$[150].name").value("Mew"));
    }

    @Test
    void buscaPokemonPorId() throws Exception {
        mvc.perform(get("/api/pokemons/25"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Pikachu"))
                .andExpect(jsonPath("$.hp").value(35))
                .andExpect(jsonPath("$.speed").value(90))
                .andExpect(jsonPath("$.types[0]").value("Electric"));

        mvc.perform(get("/api/pokemons/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Pokémon 999 não encontrado"));

        mvc.perform(get("/api/pokemons/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void buscaPorNomeETipo() throws Exception {
        mvc.perform(get("/api/pokemons").param("name", "CHAR"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)))
                .andExpect(jsonPath("$[*].name", hasItem("Charizard")));

        mvc.perform(get("/api/pokemons").param("type", "electric"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", hasItem("Pikachu")))
                .andExpect(jsonPath("$[*].types", everyItem(hasItem("Electric"))));

        mvc.perform(get("/api/pokemons").param("name", "saur").param("type", "Poison"))
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(get("/api/pokemons").param("type", "TipoQueNaoExiste"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Caracteres especiais no nome não quebram a busca (não viram regex)
        mvc.perform(get("/api/pokemons").param("name", "Mr. Mime"))
                .andExpect(jsonPath("$", hasSize(1)));
        mvc.perform(get("/api/pokemons").param("name", ".*"))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void listaTiposETreinadores() throws Exception {
        mvc.perform(get("/api/types"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(18)))
                .andExpect(jsonPath("$[5].name").value("Electric"));

        mvc.perform(get("/api/trainers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(12)))
                .andExpect(jsonPath("$[0].name").value("Ash"))
                .andExpect(jsonPath("$[0].badges").value(9))
                .andExpect(jsonPath("$[0].pokemonIds", hasSize(6)));

        mvc.perform(get("/api/trainers/1/pokemons"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Pikachu"))
                .andExpect(jsonPath("$", hasSize(6)));

        // Koga tem o Venonat (48) repetido no script: a relação mantém as repetições
        mvc.perform(get("/api/trainers/6/pokemons"))
                .andExpect(jsonPath("$", hasSize(4)));

        mvc.perform(get("/api/trainers/99"))
                .andExpect(status().isNotFound());
    }

    // ---------- POST ----------

    @Test
    void cadastraPokemonComProximoId() throws Exception {
        mvc.perform(post("/api/pokemons").contentType(MediaType.APPLICATION_JSON).content(NOVO_POKEMON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/pokemons/152")))
                .andExpect(jsonPath("$.id").value(152))
                .andExpect(jsonPath("$.name").value("Testemon"))
                .andExpect(jsonPath("$.types[0]").value("Fire"))
                .andExpect(jsonPath("$.types[1]").value("Flying"));

        mvc.perform(get("/api/pokemons/152"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.speed").value(100));
        mvc.perform(get("/api/pokemons"))
                .andExpect(jsonPath("$", hasSize(152)));
    }

    @Test
    void cadastraPokemonComIdInformado() throws Exception {
        mvc.perform(post("/api/pokemons").contentType(MediaType.APPLICATION_JSON)
                        .content(NOVO_POKEMON.replace("{\"name\"", "{\"id\":200,\"name\"")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(200));
    }

    @Test
    void rejeitaCadastroInvalido() throws Exception {
        // nome repetido (sem diferenciar maiúsculas)
        mvc.perform(post("/api/pokemons").contentType(MediaType.APPLICATION_JSON)
                        .content(NOVO_POKEMON.replace("Testemon", "pikachu")))
                .andExpect(status().isConflict());

        // ID já existente
        mvc.perform(post("/api/pokemons").contentType(MediaType.APPLICATION_JSON)
                        .content(NOVO_POKEMON.replace("{\"name\"", "{\"id\":25,\"name\"")))
                .andExpect(status().isConflict());

        // atributo fora da faixa + tipos vazios
        mvc.perform(post("/api/pokemons").contentType(MediaType.APPLICATION_JSON)
                        .content(NOVO_POKEMON.replace("\"hp\":50", "\"hp\":300")
                                .replace("[\"fire\",\"Flying\"]", "[]")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.hp").value("HP deve ser entre 1 e 255"))
                .andExpect(jsonPath("$.fields.types").value("Informe pelo menos 1 tipo"));

        // tipo inexistente
        mvc.perform(post("/api/pokemons").contentType(MediaType.APPLICATION_JSON)
                        .content(NOVO_POKEMON.replace("\"fire\"", "\"Lava\"")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tipo inválido: Lava"));

        // JSON malformado
        mvc.perform(post("/api/pokemons").contentType(MediaType.APPLICATION_JSON).content("{\"name\":"))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/pokemons"))
                .andExpect(jsonPath("$", hasSize(151)));
    }

    // ---------- PUT ----------

    @Test
    void atualizaPokemon() throws Exception {
        String pikachuForte = """
                {"name":"Pikachu","hp":100,"attack":55,"defense":30,
                 "specialAttack":50,"specialDefense":40,"speed":90,"types":["Electric","Steel"]}
                """;
        mvc.perform(put("/api/pokemons/25").contentType(MediaType.APPLICATION_JSON).content(pikachuForte))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(25))
                .andExpect(jsonPath("$.hp").value(100))
                .andExpect(jsonPath("$.types[1]").value("Steel"));

        mvc.perform(get("/api/pokemons/25"))
                .andExpect(jsonPath("$.hp").value(100));

        // renomear para um nome que já existe
        mvc.perform(put("/api/pokemons/25").contentType(MediaType.APPLICATION_JSON)
                        .content(pikachuForte.replace("Pikachu", "Raichu")))
                .andExpect(status().isConflict());

        mvc.perform(put("/api/pokemons/999").contentType(MediaType.APPLICATION_JSON).content(pikachuForte))
                .andExpect(status().isNotFound());
    }

    // ---------- DELETE ----------

    @Test
    void excluiPokemonERemoveDosTreinadores() throws Exception {
        mvc.perform(delete("/api/pokemons/25"))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/pokemons/25"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/pokemons"))
                .andExpect(jsonPath("$", hasSize(150)));
        mvc.perform(get("/api/trainers/1"))
                .andExpect(jsonPath("$.pokemonIds", hasSize(5)))
                .andExpect(jsonPath("$.pokemonIds", not(hasItem(25))));

        mvc.perform(delete("/api/pokemons/25"))
                .andExpect(status().isNotFound());
    }

    // ---------- CORS ----------

    @Test
    void liberaCorsParaOFrontend() throws Exception {
        mvc.perform(options("/api/pokemons/25")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "PUT"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));

        mvc.perform(options("/api/pokemons")
                        .header("Origin", "http://site-desconhecido.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
