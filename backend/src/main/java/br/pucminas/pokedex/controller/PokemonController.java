package br.pucminas.pokedex.controller;

import br.pucminas.pokedex.model.Pokemon;
import br.pucminas.pokedex.service.PokemonService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/pokemons")
public class PokemonController {

    private final PokemonService pokemonService;

    public PokemonController(PokemonService pokemonService) {
        this.pokemonService = pokemonService;
    }

    // GET /api/pokemons
    // GET /api/pokemons?name=char          (busca por nome)
    // GET /api/pokemons?type=Fire          (consulta por tipo)
    // GET /api/pokemons?name=char&type=Fire
    @GetMapping
    public List<Pokemon> listar(@RequestParam(required = false) String name,
                                @RequestParam(required = false) String type) {
        return pokemonService.listar(name, type);
    }

    // GET /api/pokemons/25
    @GetMapping("/{id}")
    public Pokemon buscarPorId(@PathVariable Integer id) {
        return pokemonService.buscarPorId(id);
    }

    // POST /api/pokemons  -> 201 Created (o "id" é opcional; sem ele, usa o próximo número livre)
    @PostMapping
    public ResponseEntity<Pokemon> cadastrar(@Valid @RequestBody Pokemon pokemon) {
        Pokemon criado = pokemonService.cadastrar(pokemon);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(criado.getId())
                .toUri();
        return ResponseEntity.created(location).body(criado);
    }

    // PUT /api/pokemons/25
    @PutMapping("/{id}")
    public Pokemon atualizar(@PathVariable Integer id, @Valid @RequestBody Pokemon pokemon) {
        return pokemonService.atualizar(id, pokemon);
    }

    // DELETE /api/pokemons/25 -> 204 No Content
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable Integer id) {
        pokemonService.excluir(id);
        return ResponseEntity.noContent().build();
    }
}
