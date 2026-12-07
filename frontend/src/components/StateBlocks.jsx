import { generateId } from '../lib/id'

export function ListSkeleton({ rows = 3 }) {
  const skeletonKeys = Array.from({ length: rows }, () => generateId())

  return (
    <div className="mt-4 grid gap-3">
      {skeletonKeys.map((key) => (
        <div key={key} className="item-card overflow-hidden">
          <div className="skeleton h-4 w-2/5 rounded-full" />
          <div className="skeleton mt-3 h-3 w-4/5 rounded-full" />
          <div className="skeleton mt-2 h-3 w-3/5 rounded-full" />
        </div>
      ))}
    </div>
  )
}

export function EmptyState({ title, message }) {
  return (
    <div className="empty-state">
      <p className="font-semibold text-slate-900">{title}</p>
      <p className="mx-auto mt-1 max-w-sm text-sm">{message}</p>
    </div>
  )
}
