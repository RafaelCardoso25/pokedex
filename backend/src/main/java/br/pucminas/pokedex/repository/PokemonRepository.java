package br.pucminas.pokedex.repository;

import br.pucminas.pokedex.model.Pokemon;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PokemonRepository extends MongoRepository<Pokemon, Integer> {
    // findAll, findById, save, existsById e deleteById já vêm do MongoRepository

    List<Pokemon> findAllByOrderByIdAsc();

    // Busca por nome (parcial, sem diferenciar maiúsculas/minúsculas)
    List<Pokemon> findByNameContainingIgnoreCaseOrderByIdAsc(String name);

    // Em campos do tipo lista, "Containing" vira { types: { $in: [type] } }
    List<Pokemon> findByTypesContainingOrderByIdAsc(String type);

    List<Pokemon> findByNameContainingIgnoreCaseAndTypesContainingOrderByIdAsc(String name, String type);

    Optional<Pokemon> findFirstByNameIgnoreCase(String name);

    // Maior ID cadastrado, usado para gerar o próximo número da Pokédex
    Optional<Pokemon> findTopByOrderByIdDesc();
}
