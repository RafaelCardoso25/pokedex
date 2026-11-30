import '../css/PokemonList.css'

// Mensagem de carregamento ou de erro ao buscar os dados da API
function StatusMessage({ loading = false, title, text, actionLabel, onAction }) {
  return (
    <div className="empty-state" role={loading ? 'status' : 'alert'}>
      <img
        src="/favicon.svg"
        alt=""
        className={`empty-state-icon ${loading ? 'is-loading' : ''}`}
      />
      <h2>{title}</h2>
      {text && <p>{text}</p>}
      {actionLabel && (
        <button type="button" className="empty-state-btn" onClick={onAction}>
          {actionLabel}
        </button>
      )}
    </div>
  )
}

export default StatusMessage
