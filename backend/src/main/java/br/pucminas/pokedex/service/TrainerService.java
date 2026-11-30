package br.pucminas.pokedex.service;

import br.pucminas.pokedex.exception.ApiException;
import br.pucminas.pokedex.model.Pokemon;
import br.pucminas.pokedex.model.Trainer;
import br.pucminas.pokedex.repository.PokemonRepository;
import br.pucminas.pokedex.repository.TrainerRepository;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TrainerService {

    private final TrainerRepository trainerRepository;
    private final PokemonRepository pokemonRepository;

    public TrainerService(TrainerRepository trainerRepository, PokemonRepository pokemonRepository) {
        this.trainerRepository = trainerRepository;
        this.pokemonRepository = pokemonRepository;
    }

    public List<Trainer> listar() {
        return trainerRepository.findAllByOrderByIdAsc();
    }

    public Trainer buscarPorId(Integer id) {
        return trainerRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Treinador " + id + " não encontrado"));
    }

    /** Resolve a relação treinador -> Pokémon, na ordem (e com as repetições) do treinador. */
    public List<Pokemon> listarPokemonsDoTreinador(Integer id) {
        Trainer trainer = buscarPorId(id);
        Map<Integer, Pokemon> porId = pokemonRepository.findAllById(new HashSet<>(trainer.getPokemonIds()))
                .stream()
                .collect(Collectors.toMap(Pokemon::getId, Function.identity()));
        return trainer.getPokemonIds().stream()
                .map(porId::get)
                .filter(Objects::nonNull)
                .toList();
    }
}
