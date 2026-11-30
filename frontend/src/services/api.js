// Cliente da API REST (Spring Boot). A URL base pode ser trocada com VITE_API_URL no arquivo .env
export const API_URL = (import.meta.env.VITE_API_URL ?? 'http://localhost:8080/api').replace(/\/$/, '')

export class ApiError extends Error {
  constructor(message, status = 0, fields = {}) {
    super(message)
    this.name = 'ApiError'
    this.status = status
    this.fields = fields
  }
}

async function request(path, options = {}) {
  let response
  try {
    response = await fetch(`${API_URL}${path}`, {
      ...options,
      headers: { 'Content-Type': 'application/json', ...options.headers },
    })
  } catch {
    throw new ApiError(
      `Não foi possível conectar à API em ${API_URL}. Verifique se o backend está rodando.`,
    )
  }

  if (response.status === 204) return null

  const body = await response.json().catch(() => null)

  if (!response.ok) {
    throw new ApiError(body?.message ?? `Erro ${response.status} na API`, response.status, body?.fields ?? {})
  }
  return body
}

// ---------- Pokémon ----------
export function getPokemons() {
  return request('/pokemons')
}

export function getPokemon(id) {
  return request(`/pokemons/${id}`)
}

export function createPokemon(pokemon) {
  return request('/pokemons', { method: 'POST', body: JSON.stringify(pokemon) })
}

export function updatePokemon(id, pokemon) {
  return request(`/pokemons/${id}`, { method: 'PUT', body: JSON.stringify(pokemon) })
}

export function deletePokemon(id) {
  return request(`/pokemons/${id}`, { method: 'DELETE' })
}

// ---------- Tipos e treinadores ----------
export function getTypes() {
  return request('/types')
}

export function getTrainers() {
  return request('/trainers')
}
