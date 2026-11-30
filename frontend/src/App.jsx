import { useCallback, useEffect, useMemo, useState } from 'react'
import useTheme from './hooks/useTheme.js'
import {
  createPokemon,
  deletePokemon,
  getPokemons,
  getTrainers,
  getTypes,
  updatePokemon,
} from './services/api.js'
import Header from './components/Header.jsx'
import SearchBar from './components/SearchBar.jsx'
import TypeFilter from './components/TypeFilter.jsx'
import PokemonList from './components/PokemonList.jsx'
import PokemonDetails from './components/PokemonDetails.jsx'
import PokemonForm from './components/PokemonForm.jsx'
import TrainerList from './components/TrainerList.jsx'
import StatusMessage from './components/StatusMessage.jsx'
import Toast from './components/Toast.jsx'
import './css/App.css'

const byId = (a, b) => a.id - b.id

function App() {
  const { theme, toggleTheme } = useTheme()
  const [view, setView] = useState('pokedex')
  const [search, setSearch] = useState('')
  const [selectedType, setSelectedType] = useState('')
  const [selectedPokemon, setSelectedPokemon] = useState(null)

  // Dados vindos da API (Spring Boot + MongoDB)
  const [pokemon, setPokemon] = useState([])
  const [types, setTypes] = useState([])
  const [trainers, setTrainers] = useState([])
  const [status, setStatus] = useState('loading') // loading | error | ready
  const [loadError, setLoadError] = useState('')

  // null = formulário fechado; { pokemon: null } = cadastro; { pokemon } = edição
  const [form, setForm] = useState(null)
  const [toast, setToast] = useState('')

  const [reloadKey, setReloadKey] = useState(0)

  // Busca Pokémon, tipos e treinadores na API ao abrir a página (e ao clicar em "Tentar novamente")
  useEffect(() => {
    let ignore = false
    Promise.all([getPokemons(), getTypes(), getTrainers()])
      .then(([pokemonData, typeData, trainerData]) => {
        if (ignore) return
        setPokemon(pokemonData)
        setTypes(typeData)
        setTrainers(trainerData)
        setStatus('ready')
      })
      .catch((error) => {
        if (ignore) return
        setLoadError(error.message)
        setStatus('error')
      })
    return () => {
      ignore = true
    }
  }, [reloadKey])

  function retryLoad() {
    setStatus('loading')
    setReloadKey((key) => key + 1)
  }

  const availableTypes = useMemo(() => {
    const used = new Set(pokemon.flatMap((p) => p.types))
    return types.filter((t) => used.has(t.name))
  }, [pokemon, types])

  // Se o tipo filtrado deixar de existir (ex.: último Pokémon daquele tipo excluído), ignora o filtro
  const activeType = availableTypes.some((t) => t.name === selectedType) ? selectedType : ''

  const filteredPokemon = useMemo(() => {
    const term = search.trim().toLowerCase().replace(/^#/, '')
    return pokemon.filter((p) => {
      const matchesSearch =
        term === '' ||
        p.name.toLowerCase().includes(term) ||
        (/^\d+$/.test(term) && p.id === Number(term))
      const matchesType = activeType === '' || p.types.includes(activeType)
      return matchesSearch && matchesType
    })
  }, [pokemon, search, activeType])

  const clearToast = useCallback(() => setToast(''), [])

  function clearFilters() {
    setSearch('')
    setSelectedType('')
  }

  function openCreateForm() {
    setForm({ pokemon: null })
  }

  function openEditForm(target) {
    setSelectedPokemon(null)
    setForm({ pokemon: target })
  }

  async function handleSave(data) {
    const editing = form?.pokemon
    const saved = editing ? await updatePokemon(editing.id, data) : await createPokemon(data)

    setPokemon((current) =>
      editing
        ? current.map((p) => (p.id === saved.id ? saved : p))
        : [...current, saved].sort(byId),
    )
    setForm(null)
    setSelectedPokemon(saved)
    setToast(editing ? `${saved.name} atualizado!` : `${saved.name} cadastrado!`)
  }

  async function handleDelete(target) {
    await deletePokemon(target.id)
    setPokemon((current) => current.filter((p) => p.id !== target.id))
    // O backend também remove o Pokémon dos treinadores; espelha isso no estado local
    setTrainers((current) =>
      current.map((t) => ({ ...t, pokemonIds: t.pokemonIds.filter((id) => id !== target.id) })),
    )
    setSelectedPokemon(null)
    setToast(`${target.name} excluído.`)
  }

  function renderContent() {
    if (status === 'loading') {
      return <StatusMessage loading title="Carregando Pokédex..." text="Buscando os dados na API." />
    }

    if (status === 'error') {
      return (
        <StatusMessage
          title="Não foi possível carregar a Pokédex"
          text={loadError}
          actionLabel="Tentar novamente"
          onAction={retryLoad}
        />
      )
    }

    if (view === 'trainers') {
      return (
        <TrainerList trainers={trainers} pokemon={pokemon} onSelectPokemon={setSelectedPokemon} />
      )
    }

    return (
      <>
        <section className="controls">
          <div className="controls-top">
            <SearchBar value={search} onChange={setSearch} />
            <button type="button" className="new-pokemon-btn" onClick={openCreateForm}>
              <span aria-hidden="true">＋</span> Novo Pokémon
            </button>
          </div>
          <TypeFilter
            types={availableTypes}
            selectedType={activeType}
            onSelectType={setSelectedType}
          />
        </section>

        <p className="result-count">
          {filteredPokemon.length} de {pokemon.length} Pokémon
        </p>

        <PokemonList
          pokemon={filteredPokemon}
          onSelectPokemon={setSelectedPokemon}
          onClearFilters={clearFilters}
        />
      </>
    )
  }

  return (
    <div className="app">
      <Header view={view} onChangeView={setView} theme={theme} onToggleTheme={toggleTheme} />

      <main className="app-main">{renderContent()}</main>

      {selectedPokemon && (
        <PokemonDetails
          pokemon={selectedPokemon}
          onClose={() => setSelectedPokemon(null)}
          onEdit={openEditForm}
          onDelete={handleDelete}
        />
      )}

      {form && (
        <PokemonForm
          pokemon={form.pokemon}
          types={types}
          onSubmit={handleSave}
          onClose={() => setForm(null)}
        />
      )}

      <Toast message={toast} onDone={clearToast} />

      <footer className="app-footer">
        Pokédex React + Vite · Dados via API <code>Spring Boot</code> + <code>MongoDB</code>
      </footer>
    </div>
  )
}

export default App
