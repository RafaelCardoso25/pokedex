package br.pucminas.pokedex.seed;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Converte as tabelas relacionais do Script_Pokedex.sql para o modelo de documentos do MongoDB.
 *
 * <ul>
 *   <li>{@code Pokemon} + {@code Rel_Pokemon_Type} + {@code Types} viram documentos de {@code pokemons}
 *       com os tipos embutidos pelo nome (ex.: {@code "types": ["Grass", "Poison"]}).</li>
 *   <li>{@code Types} vira a coleção {@code types}.</li>
 *   <li>{@code Trainers} + {@code Rel_Trainer_Pokemon} viram documentos de {@code trainers}
 *       com a lista de IDs dos Pokémon ({@code pokemonIds}), referenciando a coleção {@code pokemons}.</li>
 * </ul>
 */
public record PokedexSeedData(List<PokemonSeed> pokemons, List<TypeSeed> types, List<TrainerSeed> trainers) {

    public record PokemonSeed(int id, String name, int hp, int attack, int defense,
                              int specialAttack, int specialDefense, int speed, List<String> types) {
    }

    public record TypeSeed(int id, String name) {
    }

    public record TrainerSeed(int id, String name, int badges, List<Integer> pokemonIds) {
    }

    public static PokedexSeedData fromSql(String sql) {
        Map<String, List<Map<String, Object>>> tables = SqlScriptParser.parse(sql);

        // Types: ID_Type -> Type
        Map<Integer, String> typeNames = new LinkedHashMap<>();
        List<TypeSeed> types = new ArrayList<>();
        for (Map<String, Object> row : table(tables, "Types")) {
            int id = intValue(row, "ID_Type");
            String name = stringValue(row, "Type");
            typeNames.put(id, name);
            types.add(new TypeSeed(id, name));
        }
        types.sort(Comparator.comparingInt(TypeSeed::id));

        // Rel_Pokemon_Type: ID_Pokemon -> [nomes dos tipos], mantendo a ordem do script
        Map<Integer, List<String>> typesByPokemon = new LinkedHashMap<>();
        for (Map<String, Object> row : table(tables, "Rel_Pokemon_Type")) {
            int pokemonId = intValue(row, "ID_Pokemon");
            int typeId = intValue(row, "ID_Type");
            String typeName = typeNames.get(typeId);
            if (typeName == null) {
                throw new IllegalArgumentException("Rel_Pokemon_Type referencia tipo inexistente: " + typeId);
            }
            List<String> list = typesByPokemon.computeIfAbsent(pokemonId, id -> new ArrayList<>());
            if (!list.contains(typeName)) {
                list.add(typeName);
            }
        }

        List<PokemonSeed> pokemons = new ArrayList<>();
        for (Map<String, Object> row : table(tables, "Pokemon")) {
            int id = intValue(row, "ID_Pokemon");
            pokemons.add(new PokemonSeed(
                    id,
                    stringValue(row, "Pokemon"),
                    intValue(row, "HP"),
                    intValue(row, "Attack"),
                    intValue(row, "Defense"),
                    intValue(row, "Special_Attack"),
                    intValue(row, "Special_Defense"),
                    intValue(row, "Speed"),
                    List.copyOf(typesByPokemon.getOrDefault(id, List.of()))));
        }
        pokemons.sort(Comparator.comparingInt(PokemonSeed::id));

        // Rel_Trainer_Pokemon: ID_Trainer -> [IDs dos Pokémon] (um treinador pode ter Pokémon repetidos)
        Map<Integer, List<Integer>> pokemonsByTrainer = new LinkedHashMap<>();
        for (Map<String, Object> row : table(tables, "Rel_Trainer_Pokemon")) {
            pokemonsByTrainer
                    .computeIfAbsent(intValue(row, "ID_Trainer"), id -> new ArrayList<>())
                    .add(intValue(row, "ID_Pokemon"));
        }

        List<TrainerSeed> trainers = new ArrayList<>();
        for (Map<String, Object> row : table(tables, "Trainers")) {
            int id = intValue(row, "ID_Trainer");
            trainers.add(new TrainerSeed(
                    id,
                    stringValue(row, "Trainer"),
                    intValue(row, "Badges"),
                    List.copyOf(pokemonsByTrainer.getOrDefault(id, List.of()))));
        }
        trainers.sort(Comparator.comparingInt(TrainerSeed::id));

        return new PokedexSeedData(List.copyOf(pokemons), List.copyOf(types), List.copyOf(trainers));
    }

    private static List<Map<String, Object>> table(Map<String, List<Map<String, Object>>> tables, String name) {
        return tables.entrySet().stream()
                .filter(e -> e.getKey().equalsIgnoreCase(name))
                .map(Map.Entry::getValue)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Tabela " + name + " não encontrada no script SQL"));
    }

    private static int intValue(Map<String, Object> row, String column) {
        Object value = row.get(column);
        if (!(value instanceof Integer number)) {
            throw new IllegalArgumentException("Coluna " + column + " deveria ser um número: " + value);
        }
        return number;
    }

    private static String stringValue(Map<String, Object> row, String column) {
        Object value = row.get(column);
        if (!(value instanceof String text)) {
            throw new IllegalArgumentException("Coluna " + column + " deveria ser um texto: " + value);
        }
        return text;
    }
}
