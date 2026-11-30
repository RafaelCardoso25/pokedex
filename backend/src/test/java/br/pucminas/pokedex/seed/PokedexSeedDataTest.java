package br.pucminas.pokedex.seed;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Testa a conversão do Script_Pokedex.sql para os documentos do MongoDB (sem precisar do banco). */
class PokedexSeedDataTest {

    private static PokedexSeedData data;

    @BeforeAll
    static void carregarScript() throws IOException {
        data = PokedexSeedData.fromSql(Files.readString(Path.of("../Script_Pokedex.sql")));
    }

    @Test
    void carregaTodasAsLinhasDoScript() {
        assertEquals(151, data.pokemons().size());
        assertEquals(18, data.types().size());
        assertEquals(12, data.trainers().size());
    }

    @Test
    void montaPokemonComAtributosETipos() {
        PokedexSeedData.PokemonSeed pikachu = data.pokemons().get(24);
        assertEquals(new PokedexSeedData.PokemonSeed(25, "Pikachu", 35, 55, 30, 50, 40, 90, List.of("Electric")), pikachu);

        PokedexSeedData.PokemonSeed bulbasaur = data.pokemons().get(0);
        assertEquals(List.of("Grass", "Poison"), bulbasaur.types());
    }

    @Test
    void trataAspasEscapadasNoNome() {
        assertEquals("Farfetch'd", data.pokemons().get(82).name());
        assertEquals("Mr. Mime", data.pokemons().get(121).name());
    }

    @Test
    void montaRelacaoTreinadorPokemon() {
        PokedexSeedData.TrainerSeed ash = data.trainers().get(0);
        assertEquals("Ash", ash.name());
        assertEquals(9, ash.badges());
        assertEquals(List.of(25, 3, 6, 9, 131, 143), ash.pokemonIds());
    }

    @Test
    void parserLeStringsNumerosENull() {
        Map<String, List<Map<String, Object>>> tables = SqlScriptParser.parse(
                "INSERT INTO T (`a`, `b`, `c`) VALUES (1, 'It''s, ok', NULL), (2, 'x', 3);");
        List<Map<String, Object>> rows = tables.get("T");
        assertEquals(2, rows.size());
        assertEquals(1, rows.get(0).get("a"));
        assertEquals("It's, ok", rows.get(0).get("b"));
        assertEquals(null, rows.get(0).get("c"));
        assertEquals(3, rows.get(1).get("c"));
    }

    @Test
    void parserRejeitaQuantidadeErradaDeValores() {
        assertThrows(IllegalArgumentException.class,
                () -> SqlScriptParser.parse("INSERT INTO T (a, b) VALUES (1);"));
    }
}
