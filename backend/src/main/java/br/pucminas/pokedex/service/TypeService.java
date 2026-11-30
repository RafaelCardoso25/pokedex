package br.pucminas.pokedex.service;

import br.pucminas.pokedex.model.PokemonType;
import br.pucminas.pokedex.repository.TypeRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TypeService {

    private final TypeRepository typeRepository;

    public TypeService(TypeRepository typeRepository) {
        this.typeRepository = typeRepository;
    }

    public List<PokemonType> listar() {
        return typeRepository.findAllByOrderByIdAsc();
    }
}
