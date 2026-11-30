package br.pucminas.pokedex.repository;

import br.pucminas.pokedex.model.Trainer;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrainerRepository extends MongoRepository<Trainer, Integer> {

    List<Trainer> findAllByOrderByIdAsc();

    // Treinadores que possuem um determinado Pokémon: { pokemonIds: { $in: [id] } }
    List<Trainer> findByPokemonIdsContaining(Integer pokemonId);
}
