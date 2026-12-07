export function ErrorMessage({ text }) {
  if (!text) return null
  return (
    <p role="alert" className="notice-error mb-3 rounded-lg px-3 py-2.5 text-sm font-medium">
      {text}
    </p>
  )
}

export function SuccessMessage({ text }) {
  if (!text) return null
  return (
    <p role="status" className="notice-success mb-3 rounded-lg px-3 py-2.5 text-sm font-medium">
      {text}
    </p>
  )
}
