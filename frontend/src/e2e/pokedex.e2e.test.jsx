// @vitest-environment jsdom
//
// Teste ponta a ponta: renderiza a Pokédex React e usa a API Spring Boot real (com MongoDB).
// Pré-requisito: backend rodando em VITE_API_URL (padrão http://localhost:8080/api).
// Executar com: npm run test:e2e
import { afterEach, beforeAll, describe, expect, it } from 'vitest'
import { cleanup, render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import App from '../App.jsx'
import { API_URL } from '../services/api.js'

const STAT_LABELS = ['HP', 'Ataque', 'Defesa', 'Ataque Esp.', 'Defesa Esp.', 'Velocidade']
const statInput = (container, label) =>
  within(container).getByLabelText(new RegExp(`^${label.replace('.', '\\.')}(?! Esp)`))

let total

beforeAll(async () => {
  window.matchMedia = () => ({ matches: false })
  const response = await fetch(`${API_URL}/pokemons`)
  if (!response.ok) throw new Error(`Backend indisponível em ${API_URL}`)
  total = (await response.json()).length
})

afterEach(cleanup)

async function renderApp() {
  const user = userEvent.setup()
  render(<App />)
  await screen.findByText(`${total} de ${total} Pokémon`, {}, { timeout: 10000 })
  return user
}

describe('Pokédex React + API Spring Boot + MongoDB', () => {
  it('carrega os Pokémon da API com pesquisa, filtro e detalhes', async () => {
    const user = await renderApp()

    await user.type(screen.getByLabelText('Pesquisar Pokémon'), 'pikachu')
    expect(screen.getByText(`1 de ${total} Pokémon`)).toBeTruthy()
    await user.click(screen.getByRole('button', { name: /Pikachu/ }))
    const dialog = screen.getByRole('dialog', { name: 'Detalhes de Pikachu' })
    expect(within(dialog).getByText('#025')).toBeTruthy()
    expect(within(dialog).getByText('Electric')).toBeTruthy()
    await user.click(within(dialog).getByRole('button', { name: 'Fechar' }))
    await user.clear(screen.getByLabelText('Pesquisar Pokémon'))

    const electric = await (await fetch(`${API_URL}/pokemons?type=Electric`)).json()
    const filter = screen.getByRole('group', { name: 'Filtrar por tipo' })
    await user.click(within(filter).getByRole('button', { name: 'Electric' }))
    expect(screen.getByText(`${electric.length} de ${total} Pokémon`)).toBeTruthy()

    await user.click(screen.getByRole('button', { name: 'Treinadores' }))
    expect(screen.getByText('Ash')).toBeTruthy()
  })

  it('cadastra, edita e exclui um Pokémon persistindo no MongoDB', async () => {
    const user = await renderApp()
    const name = `E2E${Date.now().toString().slice(-8)}`

    // Cadastro
    await user.click(screen.getByRole('button', { name: /Novo Pokémon/ }))
    const createForm = screen.getByRole('form', { name: 'Cadastrar Pokémon' })
    await user.type(within(createForm).getByLabelText(/^Nome/), name)
    for (const [i, label] of STAT_LABELS.entries()) {
      await user.type(statInput(createForm, label), String(40 + i * 10))
    }
    await user.click(within(createForm).getByRole('button', { name: 'Fire' }))
    await user.click(within(createForm).getByRole('button', { name: 'Cadastrar' }))
    await screen.findByText(`${name} cadastrado!`)
    expect(screen.getByText(`${total + 1} de ${total + 1} Pokémon`)).toBeTruthy()

    const [created] = await (await fetch(`${API_URL}/pokemons?name=${name}`)).json()
    expect(created).toMatchObject({ name, hp: 40, speed: 90, types: ['Fire'] })

    // Edição (a partir do modal de detalhes aberto após o cadastro)
    await user.click(screen.getByRole('button', { name: /Editar/ }))
    const editForm = screen.getByRole('form', { name: `Editar ${name}` })
    await user.clear(statInput(editForm, 'HP'))
    await user.type(statInput(editForm, 'HP'), '123')
    await user.click(within(editForm).getByRole('button', { name: 'Water' }))
    await user.click(within(editForm).getByRole('button', { name: 'Salvar alterações' }))
    await screen.findByText(`${name} atualizado!`)

    const updated = await (await fetch(`${API_URL}/pokemons/${created.id}`)).json()
    expect(updated).toMatchObject({ id: created.id, hp: 123, types: ['Fire', 'Water'] })

    // Exclusão
    await user.click(screen.getByRole('button', { name: /Excluir/ }))
    await user.click(screen.getByRole('button', { name: 'Sim, excluir' }))
    await screen.findByText(`${name} excluído.`)
    expect(screen.getByText(`${total} de ${total} Pokémon`)).toBeTruthy()
    expect((await fetch(`${API_URL}/pokemons/${created.id}`)).status).toBe(404)
  })

  it('exibe o erro da API ao cadastrar nome repetido', async () => {
    const user = await renderApp()
    await user.click(screen.getByRole('button', { name: /Novo Pokémon/ }))
    const form = screen.getByRole('form', { name: 'Cadastrar Pokémon' })
    await user.type(within(form).getByLabelText(/^Nome/), 'pikachu')
    for (const label of STAT_LABELS) {
      await user.type(statInput(form, label), '10')
    }
    await user.click(within(form).getByRole('button', { name: 'Electric' }))
    await user.click(within(form).getByRole('button', { name: 'Cadastrar' }))
    await screen.findByText(/Já existe um Pokémon chamado Pikachu/)
  })
})
