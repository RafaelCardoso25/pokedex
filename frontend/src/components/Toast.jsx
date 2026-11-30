import { useEffect } from 'react'
import '../css/Toast.css'

// Aviso rápido de sucesso após cadastrar, editar ou excluir
function Toast({ message, onDone }) {
  useEffect(() => {
    if (!message) return undefined
    const timer = setTimeout(onDone, 3000)
    return () => clearTimeout(timer)
  }, [message, onDone])

  if (!message) return null

  return (
    <div className="toast" role="status">
      {message}
    </div>
  )
}

export default Toast
