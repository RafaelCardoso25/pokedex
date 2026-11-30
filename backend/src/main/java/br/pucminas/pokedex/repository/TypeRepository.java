package br.pucminas.pokedex.repository;

import br.pucminas.pokedex.model.PokemonType;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TypeRepository extends MongoRepository<PokemonType, Integer> {

    List<PokemonType> findAllByOrderByIdAsc();

    Optional<PokemonType> findFirstByNameIgnoreCase(String name);
}
