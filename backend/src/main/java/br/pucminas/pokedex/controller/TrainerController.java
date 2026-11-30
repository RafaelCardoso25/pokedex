package br.pucminas.pokedex.controller;

import br.pucminas.pokedex.model.Pokemon;
import br.pucminas.pokedex.model.Trainer;
import br.pucminas.pokedex.service.TrainerService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trainers")
public class TrainerController {

    private final TrainerService trainerService;

    public TrainerController(TrainerService trainerService) {
        this.trainerService = trainerService;
    }

    // GET /api/trainers
    @GetMapping
    public List<Trainer> listar() {
        return trainerService.listar();
    }

    // GET /api/trainers/1
    @GetMapping("/{id}")
    public Trainer buscarPorId(@PathVariable Integer id) {
        return trainerService.buscarPorId(id);
    }

    // GET /api/trainers/1/pokemons  (relação treinador -> Pokémon)
    @GetMapping("/{id}/pokemons")
    public List<Pokemon> listarPokemons(@PathVariable Integer id) {
        return trainerService.listarPokemonsDoTreinador(id);
    }
}
