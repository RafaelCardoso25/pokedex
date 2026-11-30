package br.pucminas.pokedex.seed;

import br.pucminas.pokedex.model.Pokemon;
import br.pucminas.pokedex.model.PokemonType;
import br.pucminas.pokedex.model.Trainer;
import br.pucminas.pokedex.repository.PokemonRepository;
import br.pucminas.pokedex.repository.TrainerRepository;
import br.pucminas.pokedex.repository.TypeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Popula o MongoDB a partir do Script_Pokedex.sql ao iniciar a aplicação.
 *
 * <p>Cada coleção só é populada se estiver vazia, então os cadastros/edições/exclusões
 * feitos pela API continuam salvos entre reinícios. Para voltar aos dados originais do
 * script, inicie com {@code SEED_RESET=true}.</p>
 */
@Component
public class DatabaseSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseSeeder.class);

    // Locais alternativos, caso o script não tenha sido copiado para o classpath (ex.: execução pela IDE)
    private static final List<String> FALLBACK_LOCATIONS = List.of(
            "file:../Script_Pokedex.sql",
            "file:Script_Pokedex.sql");

    private final PokemonRepository pokemonRepository;
    private final TypeRepository typeRepository;
    private final TrainerRepository trainerRepository;
    private final ResourceLoader resourceLoader;
    private final boolean enabled;
    private final boolean reset;
    private final String scriptLocation;

    public DatabaseSeeder(PokemonRepository pokemonRepository,
                          TypeRepository typeRepository,
                          TrainerRepository trainerRepository,
                          ResourceLoader resourceLoader,
                          @Value("${pokedex.seed.enabled:true}") boolean enabled,
                          @Value("${pokedex.seed.reset:false}") boolean reset,
                          @Value("${pokedex.seed.script:classpath:Script_Pokedex.sql}") String scriptLocation) {
        this.pokemonRepository = pokemonRepository;
        this.typeRepository = typeRepository;
        this.trainerRepository = trainerRepository;
        this.resourceLoader = resourceLoader;
        this.enabled = enabled;
        this.reset = reset;
        this.scriptLocation = scriptLocation;
    }

    @Override
    public void run(String... args) throws IOException {
        if (!enabled) {
            log.info("Carga inicial desativada (pokedex.seed.enabled=false)");
            return;
        }

        if (reset) {
            log.warn("SEED_RESET=true: apagando as coleções pokemons, types e trainers");
            pokemonRepository.deleteAll();
            typeRepository.deleteAll();
            trainerRepository.deleteAll();
        }

        boolean precisaTipos = typeRepository.count() == 0;
        boolean precisaPokemons = pokemonRepository.count() == 0;
        boolean precisaTreinadores = trainerRepository.count() == 0;

        if (!precisaTipos && !precisaPokemons && !precisaTreinadores) {
            log.info("MongoDB já possui dados; carga inicial ignorada");
            return;
        }

        PokedexSeedData data = PokedexSeedData.fromSql(lerScript());

        if (precisaTipos) {
            typeRepository.saveAll(data.types().stream()
                    .map(t -> new PokemonType(t.id(), t.name()))
                    .toList());
            log.info("Coleção types populada com {} tipos", data.types().size());
        }

        if (precisaPokemons) {
            pokemonRepository.saveAll(data.pokemons().stream()
                    .map(p -> new Pokemon(p.id(), p.name(), p.hp(), p.attack(), p.defense(),
                            p.specialAttack(), p.specialDefense(), p.speed(), new ArrayList<>(p.types())))
                    .toList());
            log.info("Coleção pokemons populada com {} Pokémon", data.pokemons().size());
        }

        if (precisaTreinadores) {
            trainerRepository.saveAll(data.trainers().stream()
                    .map(t -> new Trainer(t.id(), t.name(), t.badges(), new ArrayList<>(t.pokemonIds())))
                    .toList());
            log.info("Coleção trainers populada com {} treinadores", data.trainers().size());
        }
    }

    private String lerScript() throws IOException {
        List<String> locations = new ArrayList<>();
        locations.add(scriptLocation);
        locations.addAll(FALLBACK_LOCATIONS);

        for (String location : locations) {
            Resource resource = resourceLoader.getResource(location);
            if (resource.exists()) {
                log.info("Lendo dados de {}", location);
                try (InputStream in = resource.getInputStream()) {
                    return new String(in.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        throw new IllegalStateException("Script_Pokedex.sql não encontrado. Locais verificados: " + locations);
    }
}
