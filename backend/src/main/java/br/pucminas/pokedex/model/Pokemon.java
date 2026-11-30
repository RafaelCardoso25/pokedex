package br.pucminas.pokedex.model;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.ArrayList;
import java.util.List;

/**
 * Documento da coleção {@code pokemons}.
 *
 * <pre>
 * {
 *   "_id": 25,
 *   "name": "Pikachu",
 *   "hp": 35, "attack": 55, "defense": 40,
 *   "specialAttack": 50, "specialDefense": 50, "speed": 90,
 *   "types": ["Electric"]
 * }
 * </pre>
 *
 * O número da Pokédex é usado como {@code _id}. Os tipos ficam embutidos no próprio
 * documento (pelo nome), pois são sempre lidos junto com o Pokémon.
 */
@Document(collection = "pokemons")
public class Pokemon {

    @Id
    @Min(value = 1, message = "O ID deve ser maior que zero")
    private Integer id;

    @NotBlank(message = "O nome é obrigatório")
    @Size(max = 30, message = "O nome deve ter no máximo 30 caracteres")
    private String name;

    @NotNull(message = "HP é obrigatório")
    @Min(value = 1, message = "HP deve ser entre 1 e 255")
    @Max(value = 255, message = "HP deve ser entre 1 e 255")
    private Integer hp;

    @NotNull(message = "Ataque é obrigatório")
    @Min(value = 1, message = "Ataque deve ser entre 1 e 255")
    @Max(value = 255, message = "Ataque deve ser entre 1 e 255")
    private Integer attack;

    @NotNull(message = "Defesa é obrigatória")
    @Min(value = 1, message = "Defesa deve ser entre 1 e 255")
    @Max(value = 255, message = "Defesa deve ser entre 1 e 255")
    private Integer defense;

    @NotNull(message = "Ataque especial é obrigatório")
    @Min(value = 1, message = "Ataque especial deve ser entre 1 e 255")
    @Max(value = 255, message = "Ataque especial deve ser entre 1 e 255")
    private Integer specialAttack;

    @NotNull(message = "Defesa especial é obrigatória")
    @Min(value = 1, message = "Defesa especial deve ser entre 1 e 255")
    @Max(value = 255, message = "Defesa especial deve ser entre 1 e 255")
    private Integer specialDefense;

    @NotNull(message = "Velocidade é obrigatória")
    @Min(value = 1, message = "Velocidade deve ser entre 1 e 255")
    @Max(value = 255, message = "Velocidade deve ser entre 1 e 255")
    private Integer speed;

    @NotEmpty(message = "Informe pelo menos 1 tipo")
    @Size(max = 2, message = "Um Pokémon pode ter no máximo 2 tipos")
    private List<String> types = new ArrayList<>();

    public Pokemon() {
    }

    public Pokemon(Integer id, String name, Integer hp, Integer attack, Integer defense,
                   Integer specialAttack, Integer specialDefense, Integer speed, List<String> types) {
        this.id = id;
        this.name = name;
        this.hp = hp;
        this.attack = attack;
        this.defense = defense;
        this.specialAttack = specialAttack;
        this.specialDefense = specialDefense;
        this.speed = speed;
        this.types = types;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getHp() {
        return hp;
    }

    public void setHp(Integer hp) {
        this.hp = hp;
    }

    public Integer getAttack() {
        return attack;
    }

    public void setAttack(Integer attack) {
        this.attack = attack;
    }

    public Integer getDefense() {
        return defense;
    }

    public void setDefense(Integer defense) {
        this.defense = defense;
    }

    public Integer getSpecialAttack() {
        return specialAttack;
    }

    public void setSpecialAttack(Integer specialAttack) {
        this.specialAttack = specialAttack;
    }

    public Integer getSpecialDefense() {
        return specialDefense;
    }

    public void setSpecialDefense(Integer specialDefense) {
        this.specialDefense = specialDefense;
    }

    public Integer getSpeed() {
        return speed;
    }

    public void setSpeed(Integer speed) {
        this.speed = speed;
    }

    public List<String> getTypes() {
        return types;
    }

    public void setTypes(List<String> types) {
        this.types = types;
    }
}
