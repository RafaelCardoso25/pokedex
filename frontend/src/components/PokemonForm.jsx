import { useEffect, useState } from 'react'
import PokemonImage from './PokemonImage.jsx'
import { MAX_STAT, STATS, getTypeColor } from '../utils/pokemon.js'
import '../css/PokemonDetails.css'
import '../css/TypeFilter.css'
import '../css/PokemonForm.css'

const MAX_TYPES = 2

function toFormValues(pokemon) {
  const values = {
    id: pokemon?.id ?? '',
    name: pokemon?.name ?? '',
    types: pokemon?.types ?? [],
  }
  STATS.forEach((stat) => {
    values[stat.key] = pokemon?.[stat.key] ?? ''
  })
  return values
}

function validate(values, isEditing) {
  const errors = {}
  if (!isEditing && values.id !== '' && (!Number.isInteger(Number(values.id)) || Number(values.id) < 1)) {
    errors.id = 'Use um número inteiro maior que zero'
  }
  if (values.name.trim() === '') errors.name = 'O nome é obrigatório'
  STATS.forEach((stat) => {
    const value = Number(values[stat.key])
    if (values[stat.key] === '' || !Number.isInteger(value) || value < 1 || value > MAX_STAT) {
      errors[stat.key] = `Entre 1 e ${MAX_STAT}`
    }
  })
  if (values.types.length === 0) errors.types = 'Escolha pelo menos 1 tipo'
  return errors
}

function PokemonForm({ pokemon, types, onSubmit, onClose }) {
  const isEditing = Boolean(pokemon)
  const [values, setValues] = useState(() => toFormValues(pokemon))
  const [errors, setErrors] = useState({})
  const [serverError, setServerError] = useState('')
  const [saving, setSaving] = useState(false)

  useEffect(() => {
    function handleKeyDown(event) {
      if (event.key === 'Escape') onClose()
    }
    document.addEventListener('keydown', handleKeyDown)
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', handleKeyDown)
      document.body.style.overflow = ''
    }
  }, [onClose])

  function setField(field, value) {
    setValues((current) => ({ ...current, [field]: value }))
    setErrors((current) => ({ ...current, [field]: undefined }))
  }

  function toggleType(typeName) {
    const selected = values.types.includes(typeName)
    if (!selected && values.types.length >= MAX_TYPES) return
    setField(
      'types',
      selected ? values.types.filter((t) => t !== typeName) : [...values.types, typeName],
    )
  }

  async function handleSubmit(event) {
    event.preventDefault()
    const found = validate(values, isEditing)
    setErrors(found)
    if (Object.keys(found).length > 0) return

    const payload = { name: values.name.trim(), types: values.types }
    STATS.forEach((stat) => {
      payload[stat.key] = Number(values[stat.key])
    })
    if (!isEditing && values.id !== '') payload.id = Number(values.id)

    setSaving(true)
    setServerError('')
    try {
      await onSubmit(payload)
    } catch (error) {
      setServerError(error.message)
      setErrors(error.fields ?? {})
      setSaving(false)
    }
  }

  const total = STATS.reduce((sum, stat) => sum + (Number(values[stat.key]) || 0), 0)
  const previewId = isEditing ? pokemon.id : Number(values.id) || 0
  const mainColor = getTypeColor(values.types[0])

  return (
    <div className="details-overlay" onClick={onClose}>
      <form
        className="details-modal form-modal"
        style={{ '--card-color': mainColor }}
        onClick={(event) => event.stopPropagation()}
        onSubmit={handleSubmit}
        noValidate
        aria-label={isEditing ? `Editar ${pokemon.name}` : 'Cadastrar Pokémon'}
      >
        <button type="button" className="details-close" onClick={onClose} aria-label="Fechar">
          ✕
        </button>

        <header className="form-header">
          <PokemonImage
            key={previewId}
            id={previewId}
            name={values.name || 'Pokémon'}
            className="form-preview"
          />
          <div>
            <h2>{isEditing ? `Editar ${pokemon.name}` : 'Novo Pokémon'}</h2>
            <p>{isEditing ? 'Altere os dados e salve.' : 'Preencha os dados para cadastrar.'}</p>
          </div>
        </header>

        <div className="form-body">
          <div className="form-row">
            <label className="form-field form-field-id">
              <span>Nº</span>
              <input
                type="number"
                min="1"
                value={values.id}
                onChange={(e) => setField('id', e.target.value)}
                placeholder="Auto"
                disabled={isEditing}
                title={isEditing ? 'O número da Pokédex não pode ser alterado' : 'Deixe vazio para usar o próximo número'}
              />
              {errors.id && <small className="form-error">{errors.id}</small>}
            </label>

            <label className="form-field form-field-grow">
              <span>Nome</span>
              <input
                type="text"
                value={values.name}
                maxLength={30}
                onChange={(e) => setField('name', e.target.value)}
                placeholder="Ex.: Pikachu"
                autoFocus
              />
              {errors.name && <small className="form-error">{errors.name}</small>}
            </label>
          </div>

          <fieldset className="form-fieldset">
            <legend>
              Tipos <small>({values.types.length}/{MAX_TYPES})</small>
            </legend>
            <div className="type-filter">
              {types.map((type) => {
                const selected = values.types.includes(type.name)
                const blocked = !selected && values.types.length >= MAX_TYPES
                return (
                  <button
                    key={type.id}
                    type="button"
                    className={`type-filter-btn ${selected ? 'active' : ''}`}
                    style={{ '--type-color': getTypeColor(type.name) }}
                    onClick={() => toggleType(type.name)}
                    disabled={blocked}
                    aria-pressed={selected}
                  >
                    {type.name}
                  </button>
                )
              })}
            </div>
            {errors.types && <small className="form-error">{errors.types}</small>}
          </fieldset>

          <fieldset className="form-fieldset">
            <legend>
              Atributos <small>(total {total})</small>
            </legend>
            <div className="form-stats">
              {STATS.map((stat) => (
                <label key={stat.key} className="form-field">
                  <span>{stat.label}</span>
                  <input
                    type="number"
                    min="1"
                    max={MAX_STAT}
                    value={values[stat.key]}
                    onChange={(e) => setField(stat.key, e.target.value)}
                  />
                  {errors[stat.key] && <small className="form-error">{errors[stat.key]}</small>}
                </label>
              ))}
            </div>
          </fieldset>

          {serverError && <p className="details-error">{serverError}</p>}

          <div className="details-actions">
            <button
              type="button"
              className="action-btn action-btn-secondary"
              onClick={onClose}
              disabled={saving}
            >
              Cancelar
            </button>
            <button type="submit" className="action-btn action-btn-primary" disabled={saving}>
              {saving ? 'Salvando...' : isEditing ? 'Salvar alterações' : 'Cadastrar'}
            </button>
          </div>
        </div>
      </form>
    </div>
  )
}

export default PokemonForm
