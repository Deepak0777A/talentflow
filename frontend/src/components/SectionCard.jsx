export default function SectionCard({ id, title, subtitle, children, right, page = false }) {
  const Heading = page ? 'h1' : 'h2'

  return (
    <section id={id} className="card scroll-mt-24 p-5 md:p-6">
      <div className="mb-5 flex flex-wrap items-start justify-between gap-3">
        <div>
          <Heading className={page ? 'page-title' : 'section-title'}>{title}</Heading>
          {subtitle ? <p className="mt-1 text-sm leading-relaxed text-slate-600">{subtitle}</p> : null}
        </div>
        {right ? <div className="flex flex-wrap items-center gap-2">{right}</div> : null}
      </div>
      {children}
    </section>
  )
}
