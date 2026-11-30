package br.pucminas.pokedex.service;

import br.pucminas.pokedex.exception.ApiException;
import br.pucminas.pokedex.model.Pokemon;
import br.pucminas.pokedex.model.PokemonType;
import br.pucminas.pokedex.model.Trainer;
import br.pucminas.pokedex.repository.PokemonRepository;
import br.pucminas.pokedex.repository.TrainerRepository;
import br.pucminas.pokedex.repository.TypeRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class PokemonService {

    private final PokemonRepository pokemonRepository;
    private final TypeRepository typeRepository;
    private final TrainerRepository trainerRepository;

    public PokemonService(PokemonRepository pokemonRepository,
                          TypeRepository typeRepository,
                          TrainerRepository trainerRepository) {
        this.pokemonRepository = pokemonRepository;
        this.typeRepository = typeRepository;
        this.trainerRepository = trainerRepository;
    }

    /**
     * Lista os Pokémon ordenados pelo ID. Os filtros são opcionais e podem ser combinados:
     * {@code name} busca parte do nome e {@code type} filtra pelo nome do tipo.
     */
    public List<Pokemon> listar(String name, String type) {
        boolean hasName = name != null && !name.isBlank();
        boolean hasType = type != null && !type.isBlank();

        if (!hasName && !hasType) {
            return pokemonRepository.findAllByOrderByIdAsc();
        }

        String typeName = null;
        if (hasType) {
            // Normaliza o tipo ("electric" -> "Electric"); tipo inexistente = nenhum resultado
            typeName = typeRepository.findFirstByNameIgnoreCase(type.trim())
                    .map(PokemonType::getName)
                    .orElse(null);
            if (typeName == null) {
                return List.of();
            }
        }

        if (hasName && hasType) {
            return pokemonRepository.findByNameContainingIgnoreCaseAndTypesContainingOrderByIdAsc(name.trim(), typeName);
        }
        if (hasName) {
            return pokemonRepository.findByNameContainingIgnoreCaseOrderByIdAsc(name.trim());
        }
        return pokemonRepository.findByTypesContainingOrderByIdAsc(typeName);
    }

    public Pokemon buscarPorId(Integer id) {
        return pokemonRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Pokémon " + id + " não encontrado"));
    }

    public Pokemon cadastrar(Pokemon pokemon) {
        Integer id = pokemon.getId();
        if (id == null) {
            // Sem ID informado: usa o próximo número livre da Pokédex
            id = pokemonRepository.findTopByOrderByIdDesc().map(p -> p.getId() + 1).orElse(1);
        } else if (pokemonRepository.existsById(id)) {
            throw ApiException.conflict("Já existe um Pokémon com o ID " + id);
        }

        String name = pokemon.getName().trim();
        validarNomeUnico(name, null);

        pokemon.setId(id);
        pokemon.setName(name);
        pokemon.setTypes(normalizarTipos(pokemon.getTypes()));
        return pokemonRepository.save(pokemon);
    }

    public Pokemon atualizar(Integer id, Pokemon dados) {
        Pokemon existente = buscarPorId(id);

        String name = dados.getName().trim();
        validarNomeUnico(name, id);

        existente.setName(name);
        existente.setHp(dados.getHp());
        existente.setAttack(dados.getAttack());
        existente.setDefense(dados.getDefense());
        existente.setSpecialAttack(dados.getSpecialAttack());
        existente.setSpecialDefense(dados.getSpecialDefense());
        existente.setSpeed(dados.getSpeed());
        existente.setTypes(normalizarTipos(dados.getTypes()));
        return pokemonRepository.save(existente);
    }

    public void excluir(Integer id) {
        if (!pokemonRepository.existsById(id)) {
            throw ApiException.notFound("Pokémon " + id + " não encontrado");
        }
        pokemonRepository.deleteById(id);

        // Mantém a relação treinador -> Pokémon consistente: remove o ID excluído dos treinadores
        List<Trainer> treinadores = trainerRepository.findByPokemonIdsContaining(id);
        for (Trainer trainer : treinadores) {
            trainer.getPokemonIds().removeIf(id::equals);
        }
        trainerRepository.saveAll(treinadores);
    }

    private void validarNomeUnico(String name, Integer idAtual) {
        pokemonRepository.findFirstByNameIgnoreCase(name)
                .filter(outro -> !outro.getId().equals(idAtual))
                .ifPresent(outro -> {
                    throw ApiException.conflict("Já existe um Pokémon chamado " + outro.getName()
                            + " (ID " + outro.getId() + ")");
                });
    }

    /** Confere se cada tipo existe na coleção types e usa o nome oficial (ex.: "fire" -> "Fire"). */
    private List<String> normalizarTipos(List<String> tipos) {
        List<String> resultado = new ArrayList<>();
        for (String tipo : tipos) {
            if (tipo == null || tipo.isBlank()) {
                throw ApiException.badRequest("Tipo vazio não é permitido");
            }
            String nome = typeRepository.findFirstByNameIgnoreCase(tipo.trim())
                    .map(PokemonType::getName)
                    .orElseThrow(() -> ApiException.badRequest("Tipo inválido: " + tipo));
            if (!resultado.contains(nome)) {
                resultado.add(nome);
            }
        }
        return resultado;
    }
}
